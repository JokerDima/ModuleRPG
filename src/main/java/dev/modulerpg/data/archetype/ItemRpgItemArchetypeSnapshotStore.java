package dev.modulerpg.data.archetype;

import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import dev.modulerpg.data.profile.RevisionedSnapshotStore;

/** Holds immutable item-archetype snapshots independently for each active server. */
public final class ItemRpgItemArchetypeSnapshotStore {
    private static final RevisionedSnapshotStore<MinecraftServer, ItemRpgItemArchetypeSnapshot> ACTIVE =
            new RevisionedSnapshotStore<>(ItemRpgItemArchetypeSnapshot::revision);

    private ItemRpgItemArchetypeSnapshotStore() {}

    public static Optional<ItemRpgItemArchetypeSnapshot> get(MinecraftServer server) {
        return ACTIVE.get(server);
    }

    public static ItemRpgItemArchetypeSnapshot publishNext(
            MinecraftServer server,
            Map<Identifier, ItemRpgItemArchetype> archetypes
    ) {
        return ACTIVE.publishNext(server,
                revision -> new ItemRpgItemArchetypeSnapshot(revision, archetypes));
    }

    public static void clear(MinecraftServer server) {
        ACTIVE.clear(server);
    }
}
