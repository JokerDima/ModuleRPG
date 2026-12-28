package dev.modulerpg.data.instance;

/**
 * Outcome of applying a controlled Item Instance State change to a container.
 */
public sealed interface ItemRpgInstanceStateInventoryTransactionResult
        permits ItemRpgInstanceStateInventoryTransactionResult.Applied,
                ItemRpgInstanceStateInventoryTransactionResult.Rejected {

    /**
     * The changed item was committed to the container.
     *
     * <p>For a single-item source, destinationSlot equals sourceSlot. For a
     * multi-item source, sourceSlot contains the old-state remainder and
     * destinationSlot contains or was merged with the changed item.</p>
     */
    record Applied(
            int sourceSlot,
            int destinationSlot,
            ItemRpgInstanceState previousState,
            ItemRpgInstanceState newState
    ) implements ItemRpgInstanceStateInventoryTransactionResult {}

    /** A rejected transaction. No successful mutation is reported. */
    record Rejected(Reason reason) implements ItemRpgInstanceStateInventoryTransactionResult {}

    enum Reason {
        INVALID_CONTAINER,
        INVALID_SOURCE_SLOT,
        EMPTY_SOURCE,
        MISSING_STATE,
        ZERO_DELTA,
        LEVEL_BELOW_MINIMUM,
        LEVEL_OVERFLOW,
        NO_CAPACITY,
        SOURCE_SLOT_REJECTED,
        COMMIT_FAILED_ROLLED_BACK,
        ROLLBACK_FAILED
    }
}
