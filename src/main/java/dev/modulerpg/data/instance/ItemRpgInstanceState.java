package dev.modulerpg.data.instance;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.math.BigDecimal;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Persistent RPG state attached to one individualized ItemStack.
 *
 * <p>Schema v2 adds ordinary rarity. Schema v1 is migrated in-memory to
 * Common, preserving already-saved prototype item levels. Encoding always
 * writes the current schema.</p>
 */
public record ItemRpgInstanceState(
        int schemaVersion,
        int itemLevel,
        ItemRpgOrdinaryRarity ordinaryRarity
) {
    public static final int LEGACY_SCHEMA_VERSION = 1;
    public static final int CURRENT_SCHEMA_VERSION = 2;

    private static final Codec<Integer> STRICT_INTEGER = new Codec<>() {
        @Override
        public <T> DataResult<Pair<Integer, T>> decode(DynamicOps<T> ops, T input) {
            return ops.getNumberValue(input).flatMap(number -> {
                try {
                    int value = new BigDecimal(number.toString()).intValueExact();
                    return DataResult.success(Pair.of(value, input));
                } catch (NumberFormatException | ArithmeticException exception) {
                    return DataResult.error(() -> "Expected an exact 32-bit integer, got: " + number);
                }
            });
        }

        @Override
        public <T> DataResult<T> encode(Integer input, DynamicOps<T> ops, T prefix) {
            return DataResult.success(ops.createInt(input));
        }
    };

    private record SerializedState(
            int schemaVersion,
            int itemLevel,
            Optional<ItemRpgOrdinaryRarity> ordinaryRarity
    ) {
        private static final Codec<SerializedState> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        STRICT_INTEGER.fieldOf("schema_version")
                                .forGetter(SerializedState::schemaVersion),
                        STRICT_INTEGER.flatXmap(
                                        level -> level >= 1
                                                ? DataResult.success(level)
                                                : DataResult.error(() -> "item_level must be positive"),
                                        level -> level >= 1
                                                ? DataResult.success(level)
                                                : DataResult.error(() -> "item_level must be positive")
                                )
                                .fieldOf("item_level")
                                .forGetter(SerializedState::itemLevel),
                        ItemRpgOrdinaryRarity.CODEC.optionalFieldOf("ordinary_rarity")
                                .forGetter(SerializedState::ordinaryRarity)
                ).apply(instance, SerializedState::new)
        );
    }

    public static final Codec<ItemRpgInstanceState> CODEC = SerializedState.CODEC.flatXmap(
            ItemRpgInstanceState::migrate,
            state -> DataResult.success(new SerializedState(
                    CURRENT_SCHEMA_VERSION,
                    state.itemLevel(),
                    Optional.of(state.ordinaryRarity())
            ))
    );

    /** Current wire format: item level followed by the stable rarity network ID. */
    public static final StreamCodec<ByteBuf, ItemRpgInstanceState> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    ItemRpgInstanceState::itemLevel,
                    ByteBufCodecs.VAR_INT,
                    state -> state.ordinaryRarity().networkId(),
                    ItemRpgInstanceState::fromNetwork
            );

    public ItemRpgInstanceState {
        if (schemaVersion != CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException(
                    "Unsupported item instance state schema version: " + schemaVersion
            );
        }
        if (itemLevel < 1) {
            throw new IllegalArgumentException("itemLevel must be positive");
        }
        if (ordinaryRarity == null) {
            throw new IllegalArgumentException("ordinaryRarity must not be null");
        }
    }

    /** Source-compatible constructor for callers that only specify a level. */
    public ItemRpgInstanceState(int schemaVersion, int itemLevel) {
        this(schemaVersion, itemLevel, ItemRpgOrdinaryRarity.COMMON);
    }

    public static ItemRpgInstanceState atLevel(int itemLevel) {
        return atLevel(itemLevel, ItemRpgOrdinaryRarity.COMMON);
    }

    public static ItemRpgInstanceState atLevel(int itemLevel, ItemRpgOrdinaryRarity rarity) {
        return new ItemRpgInstanceState(CURRENT_SCHEMA_VERSION, itemLevel, rarity);
    }

    /** Confirmed baseline for a newly crafted RPG gear item. */
    public static ItemRpgInstanceState craftedBaseline() {
        return atLevel(1, ItemRpgOrdinaryRarity.COMMON);
    }

    private static DataResult<ItemRpgInstanceState> migrate(SerializedState serialized) {
        if (serialized.schemaVersion() == LEGACY_SCHEMA_VERSION
                && serialized.ordinaryRarity().isEmpty()) {
            return DataResult.success(atLevel(serialized.itemLevel(), ItemRpgOrdinaryRarity.COMMON));
        }
        if (serialized.schemaVersion() == CURRENT_SCHEMA_VERSION
                && serialized.ordinaryRarity().isPresent()) {
            return DataResult.success(atLevel(
                    serialized.itemLevel(),
                    serialized.ordinaryRarity().orElseThrow()
            ));
        }
        return DataResult.error(() -> "Unsupported item instance state schema/fields: version="
                + serialized.schemaVersion() + ", ordinary_rarity=" + serialized.ordinaryRarity());
    }

    private static ItemRpgInstanceState fromNetwork(int itemLevel, int rarityId) {
        return atLevel(itemLevel, ItemRpgOrdinaryRarity.fromNetworkId(rarityId));
    }
}
