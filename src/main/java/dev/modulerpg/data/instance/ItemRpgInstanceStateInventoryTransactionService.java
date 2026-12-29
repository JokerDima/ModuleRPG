package dev.modulerpg.data.instance;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * Package-private inventory transaction primitive used by the server facade.
 *
 * <p>The transaction plans placement on copies before touching live slots.
 * It is intended for containers with synchronous, slot-based
 * {@link Container#setItem(int, ItemStack)} semantics and restorable slot
 * contents. PlayerInventory and the tested vanilla chest/container paths are
 * covered; arbitrary third-party Container implementations are not promised
 * to be fully atomic.</p>
 */
final class ItemRpgInstanceStateInventoryTransactionService {
    private ItemRpgInstanceStateInventoryTransactionService() {}

    static ItemRpgInstanceStateInventoryTransactionResult adjustItemLevel(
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
                ItemRpgInstanceStateMutationService.adjustItemLevel(liveSource, delta);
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
            try {
                if (!sameStack(container.getItem(entry.getKey()), entry.getValue())) {
                    restored = false;
                }
            } catch (RuntimeException rollbackReadFailure) {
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
