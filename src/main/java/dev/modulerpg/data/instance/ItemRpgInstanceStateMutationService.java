package dev.modulerpg.data.instance;

import net.minecraft.world.item.ItemStack;

/**
 * Low-level ItemStack mutation primitive.
 *
 * <p>Package-private by design: gameplay code must enter through
 * {@link ItemRpgInstanceStateServerService}, which enforces the server-thread
 * boundary and performs the inventory transaction.</p>
 */
final class ItemRpgInstanceStateMutationService {
    private ItemRpgInstanceStateMutationService() {}

    /**
     * Prepares a one-item state change without mutating the supplied source.
     *
     * <p>On success, both returned stacks are detached copies. The changed
     * stack contains exactly one item; the remainder is empty for a
     * single-item source and otherwise contains the untouched old-state
     * remainder. The caller must commit both stacks transactionally.</p>
     */
    static ItemRpgInstanceStateMutationResult adjustItemLevel(ItemStack source, int delta) {
        if (source == null || source.isEmpty()) {
            return new ItemRpgInstanceStateMutationResult.Rejected(
                    ItemRpgInstanceStateMutationResult.Reason.EMPTY_SOURCE
            );
        }
        if (delta == 0) {
            return new ItemRpgInstanceStateMutationResult.Rejected(
                    ItemRpgInstanceStateMutationResult.Reason.ZERO_DELTA
            );
        }

        var component = ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get();
        if (!source.has(component)) {
            return new ItemRpgInstanceStateMutationResult.Rejected(
                    ItemRpgInstanceStateMutationResult.Reason.MISSING_STATE
            );
        }

        ItemRpgInstanceState previousState = source.get(component);
        final int nextLevel;
        try {
            nextLevel = Math.addExact(previousState.itemLevel(), delta);
        } catch (ArithmeticException exception) {
            return new ItemRpgInstanceStateMutationResult.Rejected(
                    ItemRpgInstanceStateMutationResult.Reason.LEVEL_OVERFLOW
            );
        }
        if (nextLevel < 1) {
            return new ItemRpgInstanceStateMutationResult.Rejected(
                    ItemRpgInstanceStateMutationResult.Reason.LEVEL_BELOW_MINIMUM
            );
        }

        ItemRpgInstanceState newState = ItemRpgInstanceState.atLevel(nextLevel);
        ItemStack changedStack = source.copyWithCount(1);
        changedStack.set(component, newState);

        ItemStack remainder = ItemStack.EMPTY;
        if (source.getCount() > 1) {
            remainder = source.copy();
            remainder.shrink(1);
        }

        return new ItemRpgInstanceStateMutationResult.Applied(
                changedStack,
                remainder,
                previousState,
                newState
        );
    }
}
