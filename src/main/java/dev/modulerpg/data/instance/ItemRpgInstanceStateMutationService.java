package dev.modulerpg.data.instance;

import net.minecraft.world.item.ItemStack;

/**
 * Controlled operations for changing persistent RPG state on an ItemStack.
 *
 * <p>Callers are responsible for invoking this service only in an
 * authoritative server-side gameplay context. This service does not perform
 * inventory insertion or synchronization; on success the caller owns both
 * returned stacks and must place them safely.</p>
 */
public final class ItemRpgInstanceStateMutationService {
    private ItemRpgInstanceStateMutationService() {}

    /**
     * Adjusts the level on exactly one item.
     *
     * <p>All validation is completed before the source stack is split or
     * modified. On rejection, the source is unchanged. On success with a
     * source count greater than one, one item is split from the source and
     * receives the new state; the source object remains the unchanged-state
     * remainder. For a source count of one, that stack receives the new state
     * and the remainder is empty.</p>
     *
     * @param source source stack; must contain an existing ModuleRPG state
     * @param delta signed level adjustment; zero is rejected
     * @return applied result with the changed item and remainder, or a
     *         rejection reason without modifying the source
     */
    public static ItemRpgInstanceStateMutationResult adjustItemLevel(ItemStack source, int delta) {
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

        // Construct the new value before touching the source stack.
        ItemRpgInstanceState newState = ItemRpgInstanceState.atLevel(nextLevel);

        final ItemStack changedStack;
        final ItemStack remainder;
        if (source.getCount() > 1) {
            changedStack = source.split(1);
            remainder = source;
        } else {
            changedStack = source;
            remainder = ItemStack.EMPTY;
        }

        changedStack.set(component, newState);
        return new ItemRpgInstanceStateMutationResult.Applied(
                changedStack,
                remainder,
                previousState,
                newState
        );
    }
}
