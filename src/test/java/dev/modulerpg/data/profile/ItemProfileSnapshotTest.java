package dev.modulerpg.data.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class ItemProfileSnapshotTest {
    @Test
    void snapshotCopiesEntriesAndSortsByNamespacedIdentifier() {
        Map<Identifier, ItemRpgProfile> source = new HashMap<>();
        source.put(Identifier.fromNamespaceAndPath("z_mod", "item"), new ItemRpgProfile(2.0, 1.0));
        source.put(Identifier.fromNamespaceAndPath("minecraft", "iron_sword"), new ItemRpgProfile(6.0, 1.6));
        source.put(Identifier.fromNamespaceAndPath("minecraft", "diamond_sword"), new ItemRpgProfile(7.0, 1.6));

        ItemProfileSnapshot snapshot = new ItemProfileSnapshot(3L, source);
        source.clear();

        assertEquals(3L, snapshot.revision());
        assertEquals(
                List.of("minecraft:diamond_sword", "minecraft:iron_sword", "z_mod:item"),
                snapshot.itemProfiles().keySet().stream().map(Identifier::toString).toList()
        );
    }

    @Test
    void successfulEmptyCatalogIsRepresentedByAnEmptySnapshot() {
        ItemProfileSnapshot snapshot = new ItemProfileSnapshot(1L, Map.of());

        assertEquals(1L, snapshot.revision());
        assertTrue(snapshot.itemProfiles().isEmpty());
        assertThrows(
                UnsupportedOperationException.class,
                () -> snapshot.itemProfiles().put(
                        Identifier.fromNamespaceAndPath("minecraft", "diamond_sword"),
                        new ItemRpgProfile(7.0, 1.6)
                )
        );
    }

    @Test
    void snapshotEntriesCannotBeMutatedAfterPublication() {
        Map<Identifier, ItemRpgProfile> source = Map.of(
                Identifier.fromNamespaceAndPath("minecraft", "diamond_sword"),
                new ItemRpgProfile(7.0, 1.6)
        );
        ItemProfileSnapshot snapshot = new ItemProfileSnapshot(1L, source);

        assertThrows(
                UnsupportedOperationException.class,
                () -> snapshot.itemProfiles().clear()
        );
    }
}
