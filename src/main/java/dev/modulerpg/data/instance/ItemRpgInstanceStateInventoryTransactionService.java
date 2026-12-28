package dev.modulerpg.data.instance;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * Applies an Item Instance State level change to a container without exposing
 * a detached changed stack to the caller.
 *
 * <p>The operation plans placement on copies before touching live slots. For
 * a multi-item source, the changed one-item stack is placed into a compatible
 * destination stack or an empty slot; the source slot keeps the old-state
 * remainder. For a single-item source, the changed stack replaces its source
 * slot and no destination is required.</p>
 *
 * <p>Callers must invoke this service in the authoritative server context.
 * The container is expected to provide synchronous slot semantics through
 * {@link Container#setItem(int, ItemStack)}.</p>
 */
public final class ItemRpgInstanceStateInventoryTransactionService {
    private ItemRpgInstanceStateInventoryTransactionService() {}

    public static ItemRpgInstanceStateInventoryTransactionResult adjustItemLevel(
            Container container,
            int sourceSlot,
            int delta
    ) {
        if (container == null) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.INVALID_CONTAINER);
        }

        if (sourceSlot < 0 || sourceSlot >= container.getContainerSize()) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.INVALID_SOURCE_SLOT);
        }

        ItemStack liveSource = container.getItem(sourceSlot);
        if (liveSource == null || liveSource.isEmpty()) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.EMPTY_SOURCE);
        }

        if (delta == 0) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.ZERO_DELTA);
        }

        var component = ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get();
        if (!liveSource.has(component)) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.MISSING_STATE);
        }

        ItemRpgInstanceState previousState = liveSource.get(component);
        ItemRpgInstanceStateMutationResult mutation =
                ItemRpgInstanceStateMutationService.adjustItemLevel(liveSource.copy(), delta);
        if (mutation instanceof ItemRpgInstanceStateMutationResult.Rejected rejected) {
            return rejected(switch (rejected.reason()) {
                case EMPTY_SOURCE -> ItemRpgInstanceStateInventoryTransactionResult.Reason.EMPTY_SOURCE;
                case MISSING_STATE -> ItemRpgInstanceStateInventoryTransactionResult.Reason.MISSING_STATE;
                case ZERO_DELTA -> ItemRpgInstanceStateInventoryTransactionResult.Reason.ZERO_DELTA;
                case LEVEL_BELOW_MINIMUM -> ItemRpgInstanceStateInventoryTransactionResult.Reason.LEVEL_BELOW_MINIMUM;
                case LEVEL_OVERFLOW -> ItemRpgInstanceStateInventoryTransactionResult.Reason.LEVEL_OVERFLOW;
            });
        }

        ItemRpgInstanceStateMutationResult.Applied applied =
                (ItemRpgInstanceStateMutationResult.Applied) mutation;
        ItemStack changedStack = applied.changedStack();
        ItemStack remainder = applied.remainder();

        int destinationSlot = sourceSlot;
        ItemStack destinationAfter = changedStack.copy();

        if (!remainder.isEmpty()) {
            Placement placement = findPlacement(container, sourceSlot, changedStack);
            if (placement == null) {
                return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.NO_CAPACITY);
            }
            destinationSlot = placement.slot();
            destinationAfter = placement.stackAfter();
        } else if (!container.canPlaceItem(sourceSlot, changedStack)) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.SOURCE_SLOT_REJECTED);
        }

        Map<Integer, ItemStack> before = new LinkedHashMap<>();
        before.put(sourceSlot, liveSource.copy());
        if (destinationSlot != sourceSlot) {
            before.put(destinationSlot, container.getItem(destinationSlot).copy());
        }

        try {
            // Destination first: the live source remains untouched until the
            // changed item has a confirmed destination.
            if (destinationSlot != sourceSlot) {
                container.setItem(destinationSlot, destinationAfter.copy());
            }
            container.setItem(sourceSlot, remainder.isEmpty() ? changedStack.copy() : remainder.copy());
            container.setChanged();

            if (!sameStack(container.getItem(sourceSlot),
                    remainder.isEmpty() ? changedStack : remainder)) {
                throw new IllegalStateException("Source slot did not retain the planned stack");
            }
            if (destinationSlot != sourceSlot
                    && !sameStack(container.getItem(destinationSlot), destinationAfter)) {
                throw new IllegalStateException("Destination slot did not retain the planned stack");
            }

            return new ItemRpgInstanceStateInventoryTransactionResult.Applied(
                    sourceSlot,
                    destinationSlot,
                    previousState,
                    applied.newState()
            );
        } catch (RuntimeException commitFailure) {
            boolean rollbackSucceeded = restore(container, before);
            if (rollbackSucceeded) {
                return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.COMMIT_FAILED_ROLLED_BACK);
            }
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.ROLLBACK_FAILED);
        }
    }

    private static Placement findPlacement(Container container, int sourceSlot, ItemStack changedStack) {
        // Prefer merging into an existing stack with exactly matching item and components.
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            if (slot == sourceSlot || !container.canPlaceItem(slot, changedStack)) {
                continue;
            }

            ItemStack existing = container.getItem(slot);
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, changedStack)) {
                continue;
            }

            int limit = Math.min(container.getMaxStackSize(), Math.min(existing.getMaxStackSize(),
                    changedStack.getMaxStackSize()));
            if (existing.getCount() < limit) {
                ItemStack merged = existing.copy();
                merged.grow(1);
                return new Placement(slot, merged);
            }
        }

        // Otherwise use the first eligible empty slot.
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            if (slot == sourceSlot || !container.getItem(slot).isEmpty()
                    || !container.canPlaceItem(slot, changedStack)) {
                continue;
            }
            return new Placement(slot, changedStack.copy());
        }
        return null;
    }

    private static boolean restore(Container container, Map<Integer, ItemStack> before) {
        boolean restored = true;
        Integer[] slots = before.keySet().toArray(Integer[]::new);
        for (int index = slots.length - 1; index >= 0; index--) {
            int slot = slots[index];
            try {
                container.setItem(slot, before.get(slot).copy());
            } catch (RuntimeException rollbackFailure) {
                restored = false;
            }
        }
        try {
            container.setChanged();
        } catch (RuntimeException rollbackFailure) {
            restored = false;
        }
        for (Map.Entry<Integer, ItemStack> entry : before.entrySet()) {
            if (!sameStack(container.getItem(entry.getKey()), entry.getValue())) {
                restored = false;
            }
        }
        return restored;
    }

    private static boolean sameStack(ItemStack actual, ItemStack expected) {
        return actual != null
                && expected != null
                && actual.getCount() == expected.getCount()
                && ItemStack.isSameItemSameComponents(actual, expected);
    }

    private static ItemRpgInstanceStateInventoryTransactionResult.Rejected rejected(
            ItemRpgInstanceStateInventoryTransactionResult.Reason reason
    ) {
        return new ItemRpgInstanceStateInventoryTransactionResult.Rejected(reason);
    }

    private record Placement(int slot, ItemStack stackAfter) {}
}
