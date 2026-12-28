package dev.modulerpg.data.profile;

import dev.modulerpg.ModuleRPG;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Builds the first server-side profile snapshot after NeoForge has applied Data Maps.
 */
public final class ProfileSnapshotLifecycle {
    private static final Identifier DIAMOND_SWORD_ID = Identifier.fromNamespaceAndPath("minecraft", "diamond_sword");

    private ProfileSnapshotLifecycle() {}

    public static void onServerDataLoad(TagsUpdatedEvent.ServerDataLoad event) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            ModuleRPG.LOGGER.warn("[ModuleRPG] Skipping profile snapshot: no active server is available");
            return;
        }

        // NeoForge applies Data Maps in its TagsUpdatedEvent handler at NORMAL priority.
        // This listener is registered at LOWEST, so the Data Map values are available here.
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
