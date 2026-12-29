package dev.modulerpg.data.instance;

/** Outcome of applying a controlled Item Instance State change to a container. */
public sealed interface ItemRpgInstanceStateInventoryTransactionResult
        permits ItemRpgInstanceStateInventoryTransactionResult.Applied,
                ItemRpgInstanceStateInventoryTransactionResult.Rejected {

    record Applied(
            int sourceSlot,
            int destinationSlot,
            ItemRpgInstanceState previousState,
            ItemRpgInstanceState newState
    ) implements ItemRpgInstanceStateInventoryTransactionResult {}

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
        ROLLBACK_FAILED,
        INVALID_PLAYER,
        NOT_SERVER_THREAD,
        INVALID_MENU,
        INVALID_MENU_SLOT,
        PLAYER_INVENTORY_SLOT,
        STALE_STATE
    }
}
