package dev.modulerpg.data.instance;

import net.minecraft.world.item.ItemStack;

/**
 * Result of a controlled mutation of one ItemStack's RPG instance state.
 *
 * <p>Applied results transfer ownership of the changed one-item stack and
 * the optional remainder to the caller. The caller must place both stacks
 * back into its inventory/container context without dropping either one.</p>
 */
public sealed interface ItemRpgInstanceStateMutationResult
        permits ItemRpgInstanceStateMutationResult.Applied,
                ItemRpgInstanceStateMutationResult.Rejected {

    /**
     * A successful mutation. {@code changedStack} always contains exactly
     * one item. {@code remainder} is empty when the source originally held
     * one item; otherwise it is the original stack after one item was split.
     */
    record Applied(
            ItemStack changedStack,
            ItemStack remainder,
            ItemRpgInstanceState previousState,
            ItemRpgInstanceState newState
    ) implements ItemRpgInstanceStateMutationResult {}

    /** A rejected mutation that leaves the source ItemStack unchanged. */
    record Rejected(Reason reason) implements ItemRpgInstanceStateMutationResult {}

    enum Reason {
        EMPTY_SOURCE,
        MISSING_STATE,
        ZERO_DELTA,
        LEVEL_BELOW_MINIMUM,
        LEVEL_OVERFLOW
    }
}
