package dev.modulerpg.data.profile;

import dev.modulerpg.ModuleRPG;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Builds the server-side profile snapshot after NeoForge has applied Data Maps.
 */
public final class ProfileSnapshotLifecycle {
    private static final Identifier DIAMOND_SWORD_ID = Identifier.fromNamespaceAndPath("minecraft", "diamond_sword");

    private ProfileSnapshotLifecycle() {}

    /**
     * Initial world startup: ServerStartedEvent provides the server directly and
     * is fired after the server is available and ready to play.
     */
    public static void onServerStarted(ServerStartedEvent event) {
        publishSnapshot(event.getServer());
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
        ItemRpgProfile diamondSwordProfile = Items.DIAMOND_SWORD.builtInRegistryHolder()
                .getData(ItemRpgDataMaps.ITEM_PROFILE);

        if (diamondSwordProfile == null) {
            ModuleRPG.LOGGER.warn("[ModuleRPG] No RPG profile found for {}; keeping the previous snapshot", DIAMOND_SWORD_ID);
            return;
        }

        long revision = ProfileSnapshotStore.nextRevision(server);
        ItemProfileSnapshot snapshot = new ItemProfileSnapshot(
                revision,
                Map.of(DIAMOND_SWORD_ID, diamondSwordProfile)
        );

        ProfileSnapshotStore.publish(server, snapshot);

        ModuleRPG.LOGGER.info(
                "[ModuleRPG] Published M0 item-profile snapshot revision {}: {} base_damage={}, attack_speed={}",
                revision,
                DIAMOND_SWORD_ID,
                diamondSwordProfile.baseDamage(),
                diamondSwordProfile.attackSpeed()
        );
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        ProfileSnapshotStore.clear(event.getServer());
    }
}
