package dev.modulerpg.data.profile;

import dev.modulerpg.ModuleRPG;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Builds and atomically publishes each server's effective item-profile snapshot. */
public final class ProfileSnapshotLifecycle {
    private ProfileSnapshotLifecycle() {}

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

    static void onServerStarted(
            MinecraftServer server,
            Supplier<Map<Identifier, ItemRpgProfile>> profileCollector
    ) {
        publishSnapshot(server, profileCollector);
    }

    private static void publishSnapshot(MinecraftServer server) {
        publishSnapshot(server, ProfileSnapshotLifecycle::collectProfiles);
    }

    static void publishSnapshot(
            MinecraftServer server,
            Supplier<Map<Identifier, ItemRpgProfile>> profileCollector
    ) {
        final ItemProfileSnapshot snapshot;
        try {
            Map<Identifier, ItemRpgProfile> baseProfiles = profileCollector.get();
            Path overrideFile = server.getWorldPath(LevelResource.DATA)
                    .resolve(ItemProfileOverrideLoader.RELATIVE_PATH);
            ItemProfileOverrideLoadResult candidate =
                    ItemProfileOverrideLoader.load(overrideFile, baseProfiles);
            snapshot = ProfileSnapshotStore.publishNext(
                    server,
                    candidate.itemProfiles(),
                    candidate.diagnostics()
            );
        } catch (IOException | RuntimeException exception) {
            ModuleRPG.LOGGER.error(
                    "[ModuleRPG] Failed to build item-profile snapshot for server {}; "
                            + "retaining the last-known-good snapshot",
                    server,
                    exception
            );
            return;
        }

        ModuleRPG.LOGGER.info(
                "[ModuleRPG] Published M0 item-profile snapshot revision {} with {} item profiles and {} override diagnostics",
                snapshot.revision(),
                snapshot.itemProfiles().size(),
                snapshot.diagnostics().size()
        );
        snapshot.itemProfiles().forEach((itemId, profile) -> ModuleRPG.LOGGER.info(
                "[ModuleRPG] Effective item profile {} base_damage={}, attack_speed={}",
                itemId,
                profile.baseDamage(),
                profile.attackSpeed()
        ));
        snapshot.diagnostics().forEach(diagnostic -> ModuleRPG.LOGGER.warn(
                "[ModuleRPG] Item profile override diagnostic {} for item {} at '{}'",
                diagnostic.code(),
                diagnostic.itemId(),
                diagnostic.fieldPath()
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
