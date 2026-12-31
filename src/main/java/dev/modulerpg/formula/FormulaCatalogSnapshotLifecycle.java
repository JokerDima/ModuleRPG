package dev.modulerpg.formula;

import dev.modulerpg.ModuleRPG;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Publishes a fully prepared formula catalog after each server resource reload. */
public final class FormulaCatalogSnapshotLifecycle {
    private FormulaCatalogSnapshotLifecycle() {}

    public static void onServerStarted(ServerStartedEvent event) {
        publishSnapshot(event.getServer());
    }

    public static void onServerDataLoad(TagsUpdatedEvent.ServerDataLoad event) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        // Initial publication is handled by ServerStartedEvent; the global hook may not yet
        // be populated while the initial server resource generation is being prepared.
        if (server != null) {
            publishSnapshot(server);
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        FormulaCatalogSnapshotStore.clear(event.getServer());
    }

    private static void publishSnapshot(MinecraftServer server) {
        final FormulaCatalogSnapshot snapshot;
        try {
            FormulaCatalogLoadResult candidate =
                    FormulaCatalogReloadListener.getResult(server.getServerResources().managers());
            snapshot = FormulaCatalogSnapshotStore.publishNext(server, candidate);
        } catch (RuntimeException exception) {
            ModuleRPG.LOGGER.error(
                    "[ModuleRPG] Failed to build formula snapshot for server {}; retaining the last-known-good snapshot",
                    server,
                    exception
            );
            return;
        }

        ModuleRPG.LOGGER.info(
                "[ModuleRPG] Published formula snapshot revision {} with {} formulas and {} diagnostics",
                snapshot.revision(),
                snapshot.formulas().size(),
                snapshot.diagnostics().size()
        );
    }
}
