package dev.modulerpg.data.instance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.modulerpg.ModuleRPG;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * World-save-scoped ledger for RPG Item Instance UUIDv7 lifecycle state.
 *
 * <p>The registry is stored in the server's SavedDataStorage, which is scoped
 * to the current world save and shared by all dimensions. All access and
 * mutations are server-thread-only.</p>
 *
 * <p>This class deliberately does not infer physical ownership from ItemStack
 * copies and does not hook transfer events. Callers must register an identity
 * at the authoritative creation commit point and retire it only after
 * authoritative final removal.</p>
 */
public final class ItemRpgInstanceIdentityRegistry extends SavedData {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public static final SavedDataType<ItemRpgInstanceIdentityRegistry> TYPE =
            new SavedDataType<>(
                    Identifier.fromNamespaceAndPath(ModuleRPG.MODID, "item_instance_identity_registry"),
                    ItemRpgInstanceIdentityRegistry::new,
                    RecordCodecBuilder.create(instance -> instance.group(
                            Codec.intRange(CURRENT_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
                                    .fieldOf("schema_version")
                                    .forGetter(ItemRpgInstanceIdentityRegistry::schemaVersion),
                            ENTRIES_CODEC.fieldOf("entries")
                                    .forGetter(ItemRpgInstanceIdentityRegistry::entriesForCodec)
                    ).apply(instance, ItemRpgInstanceIdentityRegistry::new))
            );

    private static final Codec<Map<String, LifecycleState>> ENTRIES_CODEC =
            Codec.unboundedMap(Codec.STRING, LifecycleState.CODEC)
                    .flatXmap(
                            ItemRpgInstanceIdentityRegistry::validateEntries,
                            DataResult::success
                    );

    private final int schemaVersion;
    private final Map<String, LifecycleState> entries;

    private ItemRpgInstanceIdentityRegistry() {
        this(CURRENT_SCHEMA_VERSION, Map.of());
    }

    private ItemRpgInstanceIdentityRegistry(int schemaVersion, Map<String, LifecycleState> entries) {
        if (schemaVersion != CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported item identity registry schema: " + schemaVersion);
        }
        this.schemaVersion = schemaVersion;
        this.entries = new LinkedHashMap<>(Objects.requireNonNull(entries, "entries"));
    }

    /**
     * Gets the registry belonging to this world's server save.
     * Must be called on the authoritative server thread.
     */
    public static ItemRpgInstanceIdentityRegistry get(MinecraftServer server) {
        Objects.requireNonNull(server, "server");
        if (!server.isSameThread()) {
            throw new IllegalStateException("Item identity registry access must run on the server thread");
        }
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    /**
     * Registers a newly created physical RPG item.
     *
     * <p>Existing ACTIVE identities are reported as duplicate claims. RETIRED
     * identities are permanently unavailable and cannot be reactivated.</p>
     */
    public RegistrationResult registerNew(ItemRpgInstanceId id) {
        Objects.requireNonNull(id, "id");
        String key = id.toString();
        LifecycleState existing = this.entries.get(key);
        if (existing == LifecycleState.ACTIVE) {
            return RegistrationResult.ALREADY_ACTIVE;
        }
        if (existing == LifecycleState.RETIRED) {
            return RegistrationResult.RETIRED_ID;
        }

        this.entries.put(key, LifecycleState.ACTIVE);
        this.setDirty();
        return RegistrationResult.REGISTERED;
    }

    /**
     * Retires an identity after authoritative final removal.
     * Unload, movement, transfer and temporary ItemStack copies are not retirement.
     */
    public RetirementResult retire(ItemRpgInstanceId id) {
        Objects.requireNonNull(id, "id");
        String key = id.toString();
        LifecycleState existing = this.entries.get(key);
        if (existing == null) {
            return RetirementResult.UNKNOWN_ID;
        }
        if (existing == LifecycleState.RETIRED) {
            return RetirementResult.ALREADY_RETIRED;
        }

        this.entries.put(key, LifecycleState.RETIRED);
        this.setDirty();
        return RetirementResult.RETIRED;
    }

    public LifecycleState stateOf(ItemRpgInstanceId id) {
        Objects.requireNonNull(id, "id");
        return this.entries.get(id.toString());
    }

    public int size() {
        return this.entries.size();
    }

    private int schemaVersion() {
        return this.schemaVersion;
    }

    private Map<String, LifecycleState> entriesForCodec() {
        return Map.copyOf(this.entries);
    }

    private static DataResult<Map<String, LifecycleState>> validateEntries(
            Map<String, LifecycleState> entries
    ) {
        for (String key : entries.keySet()) {
            try {
                ItemRpgInstanceId parsed = ItemRpgInstanceId.parse(key);
                if (!parsed.toString().equals(key)) {
                    return DataResult.error(() -> "Non-canonical item identity registry key: " + key);
                }
            } catch (IllegalArgumentException | NullPointerException exception) {
                return DataResult.error(() -> "Invalid UUIDv7 in item identity registry: " + key);
            }
        }
        return DataResult.success(Map.copyOf(entries));
    }

    public enum LifecycleState {
        ACTIVE("active"),
        RETIRED("retired");

        private static final Codec<LifecycleState> CODEC =
                Codec.STRING.comapFlatMap(LifecycleState::decode, LifecycleState::serializedName);

        private final String serializedName;

        LifecycleState(String serializedName) {
            this.serializedName = serializedName;
        }

        private String serializedName() {
            return this.serializedName;
        }

        private static DataResult<LifecycleState> decode(String value) {
            for (LifecycleState state : values()) {
                if (state.serializedName.equals(value)) {
                    return DataResult.success(state);
                }
            }
            return DataResult.error(() -> "Unknown item identity lifecycle state: " + value);
        }
    }

    public enum RegistrationResult {
        REGISTERED,
        ALREADY_ACTIVE,
        RETIRED_ID
    }

    public enum RetirementResult {
        RETIRED,
        ALREADY_RETIRED,
        UNKNOWN_ID
    }
}
