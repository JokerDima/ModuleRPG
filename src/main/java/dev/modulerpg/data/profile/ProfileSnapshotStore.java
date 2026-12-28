package dev.modulerpg.data.profile;

import java.util.Optional;
import net.minecraft.server.MinecraftServer;

/**
 * Holds immutable snapshots per active server instance.
 *
 * <p>This is an in-memory runtime cache only. Persistent Overrides/Generated
 * storage is intentionally not part of this first vertical slice.</p>
 */
public final class ProfileSnapshotStore {
    private static final RevisionedSnapshotStore<MinecraftServer, ItemProfileSnapshot> ACTIVE =
            new RevisionedSnapshotStore<>(ItemProfileSnapshot::revision);

    private ProfileSnapshotStore() {}

    public static Optional<ItemProfileSnapshot> get(MinecraftServer server) {
        return ACTIVE.get(server);
    }

    public static ItemProfileSnapshot publishNext(
            MinecraftServer server,
            java.util.Map<net.minecraft.resources.Identifier, ItemRpgProfile> profiles
    ) {
        return ACTIVE.publishNext(server, revision -> new ItemProfileSnapshot(revision, profiles));
    }

    public static void clear(MinecraftServer server) {
        ACTIVE.clear(server);
    }
}
