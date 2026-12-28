package dev.modulerpg.data.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class RevisionedSnapshotStoreTest {
    private final RevisionedSnapshotStore<String, TestSnapshot> store =
            new RevisionedSnapshotStore<>(TestSnapshot::revision);

    @Test
    void firstPublicationStartsAtRevisionOne() {
        TestSnapshot published = store.publishNext("world-a", TestSnapshot::new);

        assertEquals(1L, published.revision());
        assertSame(published, store.get("world-a").orElseThrow());
    }

    @Test
    void revisionsAdvanceIndependentlyForEachOwner() {
        TestSnapshot worldA1 = store.publishNext("world-a", TestSnapshot::new);
        TestSnapshot worldA2 = store.publishNext("world-a", TestSnapshot::new);
        TestSnapshot worldB1 = store.publishNext("world-b", TestSnapshot::new);

        assertEquals(1L, worldA1.revision());
        assertEquals(2L, worldA2.revision());
        assertEquals(1L, worldB1.revision());
    }

    @Test
    void clearingOwnerRemovesSnapshotAndResetsItsNextRevision() {
        store.publishNext("world-a", TestSnapshot::new);
        store.clear("world-a");

        assertTrue(store.get("world-a").isEmpty());
        assertEquals(1L, store.publishNext("world-a", TestSnapshot::new).revision());
    }

    @Test
    void failedFactoryKeepsLastPublishedSnapshot() {
        TestSnapshot original = store.publishNext("world-a", TestSnapshot::new);

        assertThrows(IllegalStateException.class, () ->
                store.publishNext("world-a", revision -> {
                    throw new IllegalStateException("synthetic build failure");
                })
        );

        assertSame(original, store.get("world-a").orElseThrow());
    }

    @Test
    void successfulEmptyCatalogReplacesPreviousNonEmptySnapshot() {
        RevisionedSnapshotStore<String, CatalogSnapshot> catalogStore =
                new RevisionedSnapshotStore<>(CatalogSnapshot::revision);

        CatalogSnapshot populated = catalogStore.publishNext(
                "world-a",
                revision -> new CatalogSnapshot(revision, java.util.Map.of("minecraft:diamond_sword", "profile"))
        );
        CatalogSnapshot empty = catalogStore.publishNext(
                "world-a",
                revision -> new CatalogSnapshot(revision, java.util.Map.of())
        );

        assertEquals(1L, populated.revision());
        assertEquals(2L, empty.revision());
        assertTrue(empty.itemProfiles().isEmpty());
        assertSame(empty, catalogStore.get("world-a").orElseThrow());
    }

    @Test
    void failedInitialBuildDoesNotCreateSnapshot() {
        assertThrows(IllegalStateException.class, () ->
                store.publishNext("world-a", revision -> {
                    throw new IllegalStateException("synthetic initial build failure");
                })
        );

        assertTrue(store.get("world-a").isEmpty());
    }

    @Test
    void mismatchedFactoryRevisionIsRejectedWithoutReplacingSnapshot() {
        TestSnapshot original = store.publishNext("world-a", TestSnapshot::new);

        assertThrows(IllegalArgumentException.class, () ->
                store.publishNext("world-a", revision -> new TestSnapshot(revision + 1L))
        );

        assertSame(original, store.get("world-a").orElseThrow());
    }

    @Test
    void concurrentPublicationsDoNotDuplicateRevisionsForOneOwner() throws Exception {
        int publicationCount = 32;
        AtomicInteger highestRevision = new AtomicInteger();
        var executor = java.util.concurrent.Executors.newFixedThreadPool(8);
        try {
            var tasks = java.util.stream.IntStream.range(0, publicationCount)
                    .<java.util.concurrent.Callable<Void>>mapToObj(index -> () -> {
                        TestSnapshot snapshot = store.publishNext("world-a", TestSnapshot::new);
                        highestRevision.accumulateAndGet((int) snapshot.revision(), Math::max);
                        return null;
                    })
                    .toList();

            for (var future : executor.invokeAll(tasks)) {
                future.get();
            }
        } finally {
            executor.shutdownNow();
        }

        assertEquals(publicationCount, highestRevision.get());
        assertEquals(publicationCount, store.get("world-a").orElseThrow().revision());
    }

    @Test
    void missingOwnerHasNoSnapshot() {
        assertFalse(store.get("missing").isPresent());
    }

    private record TestSnapshot(long revision) {}

    private record CatalogSnapshot(long revision, java.util.Map<String, String> itemProfiles) {}
}
