package dev.modulerpg.data.profile;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.server.MinecraftServer;

/**
 * Holds immutable snapshots per active server instance.
 *
 * <p>This is an in-memory runtime cache only. Persistent Overrides/Generated
 * storage is intentionally not part of this first vertical slice.</p>
 */
public final class ProfileSnapshotStore {
    private static final ConcurrentMap<MinecraftServer, ItemProfileSnapshot> ACTIVE = new ConcurrentHashMap<>();

    private ProfileSnapshotStore() {}

    public static Optional<ItemProfileSnapshot> get(MinecraftServer server) {
        return Optional.ofNullable(ACTIVE.get(server));
    }

    public static long nextRevision(MinecraftServer server) {
        return get(server).map(snapshot -> snapshot.revision() + 1L).orElse(1L);
    }

    public static void publish(MinecraftServer server, ItemProfileSnapshot snapshot) {
        ACTIVE.put(server, snapshot);
    }

    public static void clear(MinecraftServer server) {
        ACTIVE.remove(server);
    }
}
