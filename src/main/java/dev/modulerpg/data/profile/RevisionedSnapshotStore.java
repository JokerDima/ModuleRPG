package dev.modulerpg.data.profile;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.LongFunction;
import java.util.function.ToLongFunction;

/**
 * Publishes immutable, revisioned snapshots independently for each owner key.
 *
 * <p>The revision is allocated and the replacement is published atomically for
 * a given key. If snapshot construction fails, the previously published value
 * remains active.</p>
 *
 * <p>This class deliberately has no Minecraft dependency so its publication
 * contract can be tested with ordinary JVM unit tests.</p>
 */
public final class RevisionedSnapshotStore<K, V> {
    private final ConcurrentMap<K, V> active = new ConcurrentHashMap<>();
    private final ToLongFunction<? super V> revisionOf;

    public RevisionedSnapshotStore(ToLongFunction<? super V> revisionOf) {
        this.revisionOf = Objects.requireNonNull(revisionOf, "revisionOf");
    }

    public Optional<V> get(K key) {
        return Optional.ofNullable(active.get(Objects.requireNonNull(key, "key")));
    }

    /**
     * Builds and publishes the next revision for {@code key}.
     *
     * <p>The factory runs inside the map's per-key atomic computation. It must
     * be short-running and must not recursively update this store for the same
     * key.</p>
     */
    public V publishNext(K key, LongFunction<? extends V> snapshotFactory) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(snapshotFactory, "snapshotFactory");

        return active.compute(key, (ignored, current) -> {
            long nextRevision = current == null
                    ? 1L
                    : Math.incrementExact(revisionOf.applyAsLong(current));

            V candidate = Objects.requireNonNull(
                    snapshotFactory.apply(nextRevision),
                    "snapshotFactory returned null"
            );
            long candidateRevision = revisionOf.applyAsLong(candidate);
            if (candidateRevision != nextRevision) {
                throw new IllegalArgumentException(
                        "Snapshot factory returned revision " + candidateRevision
                                + " but expected " + nextRevision
                );
            }
            return candidate;
        });
    }

    public void clear(K key) {
        active.remove(Objects.requireNonNull(key, "key"));
    }
}
