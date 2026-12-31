package dev.modulerpg.data.archetype;

import dev.modulerpg.ModuleRPG;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import dev.modulerpg.data.profile.ItemRpgDataMaps;

/** Builds and atomically publishes the item archetype registry snapshot per server. */
public final class ItemRpgItemArchetypeSnapshotLifecycle {
    private ItemRpgItemArchetypeSnapshotLifecycle() {}

    public static void onServerStarted(ServerStartedEvent event) {
        publishSnapshot(event.getServer());
    }

    public static void onServerDataLoad(TagsUpdatedEvent.ServerDataLoad event) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        // Initial publication is handled by ServerStartedEvent; the global hook
        // may not yet be populated during the initial resource load.
        if (server != null) {
            publishSnapshot(server);
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        ItemRpgItemArchetypeSnapshotStore.clear(event.getServer());
    }

    static void publishSnapshot(MinecraftServer server) {
        publishSnapshot(server, ItemRpgItemArchetypeSnapshotLifecycle::collectArchetypes);
    }

    static void publishSnapshot(
            MinecraftServer server,
            Supplier<Map<Identifier, ItemRpgItemArchetype>> archetypeCollector
    ) {
        final ItemRpgItemArchetypeSnapshot snapshot;
        try {
            snapshot = ItemRpgItemArchetypeSnapshotStore.publishNext(server, archetypeCollector.get());
        } catch (RuntimeException exception) {
            ModuleRPG.LOGGER.error(
                    "[ModuleRPG] Failed to build item-archetype snapshot for server {}; retaining the last-known-good snapshot",
                    server,
                    exception
            );
            return;
        }

        String roleCounts = java.util.Arrays.stream(ItemRpgItemRole.values())
                .map(role -> role.serializedName() + "=" + snapshot.count(role))
                .collect(Collectors.joining(", "));
        ModuleRPG.LOGGER.info(
                "[ModuleRPG] Published item-archetype snapshot revision {} with {} classified items ({})",
                snapshot.revision(),
                snapshot.archetypes().size(),
                roleCounts
        );
    }

    private static Map<Identifier, ItemRpgItemArchetype> collectArchetypes() {
        Map<Identifier, ItemRpgItemArchetype> archetypes =
                new TreeMap<>(Comparator.comparing(Identifier::toString));

        for (Item item : BuiltInRegistries.ITEM) {
            Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
            if (itemId == null) {
                continue;
            }

            ItemRpgItemArchetype archetype =
                    item.builtInRegistryHolder().getData(ItemRpgDataMaps.ITEM_ARCHETYPE);
            if (archetype != null) {
                archetypes.put(itemId, archetype);
            }
        }
        return archetypes;
    }
}
