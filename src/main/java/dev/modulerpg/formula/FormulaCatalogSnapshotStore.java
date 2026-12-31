package dev.modulerpg.formula;

import dev.modulerpg.data.profile.RevisionedSnapshotStore;
import java.util.Optional;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.server.MinecraftServer;

/** Holds immutable formula snapshots independently for each active Minecraft server. */
public final class FormulaCatalogSnapshotStore {
    private static final RevisionedSnapshotStore<MinecraftServer, FormulaCatalogSnapshot> ACTIVE =
            new RevisionedSnapshotStore<>(FormulaCatalogSnapshot::revision);

    private FormulaCatalogSnapshotStore() {}

    public static Optional<FormulaCatalogSnapshot> get(MinecraftServer server) {
        return ACTIVE.get(server);
    }

    public static FormulaCatalogSnapshot publishNext(
            MinecraftServer server,
            FormulaCatalogLoadResult candidate
    ) {
        Objects.requireNonNull(candidate, "candidate");
        return publishNext(server, () -> candidate);
    }

    /**
     * Builds and publishes one revision atomically. If candidate construction throws, the
     * previous snapshot and revision remain untouched.
     */
    public static FormulaCatalogSnapshot publishNext(
            MinecraftServer server,
            Supplier<FormulaCatalogLoadResult> candidateFactory
    ) {
        Objects.requireNonNull(candidateFactory, "candidateFactory");
        return ACTIVE.publishNext(server, revision -> {
            FormulaCatalogLoadResult candidate = Objects.requireNonNull(
                    candidateFactory.get(),
                    "candidateFactory returned null"
            );
            return new FormulaCatalogSnapshot(
                    revision,
                    candidate.formulas(),
                    candidate.diagnostics()
            );
        });
    }

    public static void clear(MinecraftServer server) {
        ACTIVE.clear(server);
    }
}
