package dev.modulerpg.data.profile;

import dev.modulerpg.ModuleRPG;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Builds the server-side profile snapshot after NeoForge has applied Data Maps.
 */
public final class ProfileSnapshotLifecycle {
    private ProfileSnapshotLifecycle() {}

    /**
     * Initial world startup: ServerStartedEvent provides the server directly and
     * is fired after the server is available and ready to play.
     */
    public static void onServerStarted(ServerStartedEvent event) {
        onServerStarted(event.getServer(), ProfileSnapshotLifecycle::collectProfiles);
    }

    /**
     * Shared initial-publication entry point. The package-private supplier
     * overload lets GameTests exercise the startup publication path with an
     * empty effective result without changing global Data Map resources.
     */
    static void onServerStarted(
            MinecraftServer server,
            Supplier<Map<Identifier, ItemRpgProfile>> profileCollector
    ) {
        publishSnapshot(server, profileCollector);
    }

    /**
     * Datapack reload: NeoForge applies Data Maps in its TagsUpdatedEvent handler
     * at NORMAL priority. This listener runs at LOWEST, after that application.
     */
    public static void onServerDataLoad(TagsUpdatedEvent.ServerDataLoad event) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        // During the initial load the global hook may not yet be populated.
        // Initial publication is handled by ServerStartedEvent instead.
        if (server == null) {
            return;
        }

        publishSnapshot(server);
    }

    private static void publishSnapshot(MinecraftServer server) {
        publishSnapshot(server, ProfileSnapshotLifecycle::collectProfiles);
    }

    /**
     * Shared publication boundary. The package-private supplier overload allows
     * deterministic failure injection from the profile GameTests without adding
     * mutable test hooks to production state.
     */
    static void publishSnapshot(
            MinecraftServer server,
            Supplier<Map<Identifier, ItemRpgProfile>> profileCollector
    ) {
        final ItemProfileSnapshot snapshot;
        try {
            Map<Identifier, ItemRpgProfile> profiles = profileCollector.get();
            // An empty map is a successful catalog result, not a build failure.
            // publishNext is called only after collection has completed successfully.
            snapshot = ProfileSnapshotStore.publishNext(server, profiles);
        } catch (RuntimeException exception) {
            ModuleRPG.LOGGER.error(
                    "[ModuleRPG] Failed to build item-profile snapshot for server " + server
                            + "; retaining the last-known-good snapshot",
                    exception
            );
            return;
        }

        ModuleRPG.LOGGER.info(
                "[ModuleRPG] Published M0 item-profile snapshot revision {} with {} item profiles",
                snapshot.revision(),
                snapshot.itemProfiles().size()
        );
        snapshot.itemProfiles().forEach((itemId, profile) -> ModuleRPG.LOGGER.info(
                "[ModuleRPG] Item profile {} base_damage={}, attack_speed={}",
                itemId,
                profile.baseDamage(),
                profile.attackSpeed()
        ));
    }

    private static Map<Identifier, ItemRpgProfile> collectProfiles() {
        Map<Identifier, ItemRpgProfile> profiles =
                new TreeMap<>(Comparator.comparing(Identifier::toString));

        for (Item item : BuiltInRegistries.ITEM) {
            Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
            if (itemId == null) {
                continue;
            }

            ItemRpgProfile profile = item.builtInRegistryHolder().getData(ItemRpgDataMaps.ITEM_PROFILE);
            if (profile != null) {
                profiles.put(itemId, profile);
            }
        }

        return profiles;
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        ProfileSnapshotStore.clear(event.getServer());
    }
}
