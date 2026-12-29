package dev.modulerpg.data.profile;

import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

/** Holds immutable snapshots per active server instance. */
public final class ProfileSnapshotStore {
    private static final RevisionedSnapshotStore<MinecraftServer, ItemProfileSnapshot> ACTIVE =
            new RevisionedSnapshotStore<>(ItemProfileSnapshot::revision);

    private ProfileSnapshotStore() {}

    public static Optional<ItemProfileSnapshot> get(MinecraftServer server) {
        return ACTIVE.get(server);
    }

    public static ItemProfileSnapshot publishNext(
            MinecraftServer server,
            java.util.Map<Identifier, ItemRpgProfile> profiles
    ) {
        return publishNext(server, profiles, List.of());
    }

    public static ItemProfileSnapshot publishNext(
            MinecraftServer server,
            java.util.Map<Identifier, ItemRpgProfile> profiles,
            List<ItemProfileOverrideDiagnostic> diagnostics
    ) {
        return ACTIVE.publishNext(server,
                revision -> new ItemProfileSnapshot(revision, profiles, diagnostics));
    }

    public static void clear(MinecraftServer server) {
        ACTIVE.clear(server);
    }
}
