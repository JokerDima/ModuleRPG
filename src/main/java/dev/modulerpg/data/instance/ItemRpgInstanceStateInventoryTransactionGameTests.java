package dev.modulerpg.data.instance;

import net.minecraft.core.BlockPos;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;

/** Exercises inventory placement, capacity and rollback boundaries. */
final class ItemRpgInstanceStateInventoryTransactionGameTests {
    private ItemRpgInstanceStateInventoryTransactionGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(value = "m0_item_instance_state_inventory_transaction_placement",
            title = "M0 item instance state inventory transaction placement",
            description = "Checks source remainder, empty-slot placement, compatible-stack merge and single-item replacement.",
            enabledByDefault = true)
    static void placementLifecycle(DynamicTest test) {
        test.onGameTest(helper -> {
            BlockPos chestPos = new BlockPos(1, 1, 1);
            helper.setBlock(chestPos, Blocks.CHEST.defaultBlockState());
            ChestBlockEntity chest = helper.getBlockEntity(chestPos, ChestBlockEntity.class);

            chest.setItem(0, statefulDiamonds(4, 7));
            ItemRpgInstanceStateInventoryTransactionResult placed =
                    ItemRpgInstanceStateInventoryTransactionService.adjustItemLevel(chest, 0, 2);
            helper.assertTrue(placed instanceof ItemRpgInstanceStateInventoryTransactionResult.Applied,
                    "Multi-item mutation should be placed into an empty slot");
            if (!(placed instanceof ItemRpgInstanceStateInventoryTransactionResult.Applied applied)) {
                throw new AssertionError("Expected successful empty-slot transaction");
            }
            helper.assertValueEqual(applied.sourceSlot(), 0, "Unexpected source slot");
            helper.assertValueEqual(applied.destinationSlot(), 1, "First empty slot should receive the changed item");
            assertStack(helper, chest.getItem(0), 3, 7, "Source remainder");
            assertStack(helper, chest.getItem(1), 1, 9, "Changed item in empty slot");

            chest.setItem(1, ItemStack.EMPTY);
            chest.setItem(2, statefulDiamonds(3, 7));
            chest.setItem(3, statefulDiamonds(2, 9));
            ItemRpgInstanceStateInventoryTransactionResult merged =
                    ItemRpgInstanceStateInventoryTransactionService.adjustItemLevel(chest, 2, 2);
            helper.assertTrue(merged instanceof ItemRpgInstanceStateInventoryTransactionResult.Applied,
                    "Mutation should merge into an existing compatible stack");
            if (!(merged instanceof ItemRpgInstanceStateInventoryTransactionResult.Applied mergeApplied)) {
                throw new AssertionError("Expected successful compatible-stack transaction");
            }
            helper.assertValueEqual(mergeApplied.destinationSlot(), 3,
                    "Compatible destination stack should be preferred over an empty slot");
            assertStack(helper, chest.getItem(2), 2, 7, "Second source remainder");
            assertStack(helper, chest.getItem(3), 3, 9, "Merged destination stack");

            chest.setItem(4, statefulDiamonds(1, 7));
            for (int slot = 5; slot < chest.getContainerSize(); slot++) {
                chest.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            }
            ItemRpgInstanceStateInventoryTransactionResult single =
                    ItemRpgInstanceStateInventoryTransactionService.adjustItemLevel(chest, 4, 1);
            helper.assertTrue(single instanceof ItemRpgInstanceStateInventoryTransactionResult.Applied,
                    "A single-item source should mutate in place without another slot");
            if (!(single instanceof ItemRpgInstanceStateInventoryTransactionResult.Applied singleApplied)) {
                throw new AssertionError("Expected successful single-item transaction");
            }
            helper.assertValueEqual(singleApplied.destinationSlot(), 4,
                    "Single-item mutation should use its original slot");
            assertStack(helper, chest.getItem(4), 1, 8, "Single-item replacement");

            test.pass();
            helper.succeed();
        });
    }

    @GameTest
    @EmptyTemplate
    @TestHolder(value = "m0_item_instance_state_inventory_transaction_capacity",
            title = "M0 item instance state inventory transaction capacity",
            description = "Checks full-inventory rejection and unchanged source/destination stacks.",
            enabledByDefault = true)
    static void capacityRejection(DynamicTest test) {
        test.onGameTest(helper -> {
            BlockPos chestPos = new BlockPos(1, 1, 1);
            helper.setBlock(chestPos, Blocks.CHEST.defaultBlockState());
            ChestBlockEntity chest = helper.getBlockEntity(chestPos, ChestBlockEntity.class);

            chest.setItem(0, statefulDiamonds(4, 7));
            for (int slot = 1; slot < chest.getContainerSize(); slot++) {
                chest.setItem(slot, statefulDiamonds(64, 7));
            }

            ItemRpgInstanceStateInventoryTransactionResult result =
                    ItemRpgInstanceStateInventoryTransactionService.adjustItemLevel(chest, 0, 1);
            assertRejected(helper, result, ItemRpgInstanceStateInventoryTransactionResult.Reason.NO_CAPACITY);
            assertStack(helper, chest.getItem(0), 4, 7, "Source after full-inventory rejection");
            for (int slot = 1; slot < chest.getContainerSize(); slot++) {
                assertStack(helper, chest.getItem(slot), 64, 7, "Occupied slot after rejection " + slot);
            }

            test.pass();
            helper.succeed();
        });
    }

    @GameTest
    @EmptyTemplate
    @TestHolder(value = "m0_item_instance_state_inventory_transaction_rollback",
            title = "M0 item instance state inventory transaction rollback",
            description = "Injects a source-slot write failure after destination placement and verifies rollback.",
            enabledByDefault = true)
    static void commitRollback(DynamicTest test) {
        test.onGameTest(helper -> {
            FailingSimpleContainer container = new FailingSimpleContainer(3);
            container.setItem(0, statefulDiamonds(4, 7));
            ItemStack originalSource = container.getItem(0).copy();
            container.failNextSourceWrite = true;

            ItemRpgInstanceStateInventoryTransactionResult result =
                    ItemRpgInstanceStateInventoryTransactionService.adjustItemLevel(container, 0, 2);
            assertRejected(helper, result,
                    ItemRpgInstanceStateInventoryTransactionResult.Reason.COMMIT_FAILED_ROLLED_BACK);

            helper.assertTrue(ItemStack.isSameItemSameComponents(container.getItem(0), originalSource),
                    "Rollback did not restore the source item components");
            helper.assertValueEqual(container.getItem(0).getCount(), originalSource.getCount(),
                    "Rollback did not restore the source count");
            helper.assertTrue(container.getItem(1).isEmpty(),
                    "Rollback left the changed item in the destination slot");
            helper.assertTrue(container.getItem(2).isEmpty(),
                    "Rollback changed an unrelated slot");

            test.pass();
            helper.succeed();
        });
    }

    @GameTest
    @EmptyTemplate
    @TestHolder(value = "m0_item_instance_state_inventory_transaction_rollback_read_failure",
            title = "M0 item instance state rollback read failure",
            description = "A rollback verification read exception is converted into a typed rollback failure.",
            enabledByDefault = true)
    static void rollbackReadFailure(DynamicTest test) {
        test.onGameTest(helper -> {
            FailingRollbackReadContainer container = new FailingRollbackReadContainer();
            ItemStack originalSource = statefulDiamonds(4, 7);
            container.setItem(0, originalSource.copy());
            container.failNextSourceWrite = true;

            ItemRpgInstanceStateInventoryTransactionResult result =
                    ItemRpgInstanceStateInventoryTransactionService.adjustItemLevel(container, 0, 2);

            assertRejected(helper, result, ItemRpgInstanceStateInventoryTransactionResult.Reason.ROLLBACK_FAILED);
            helper.assertTrue(ItemStack.isSameItemSameComponents(container.getItem(0), originalSource)
                            && container.getItem(0).getCount() == originalSource.getCount(),
                    "The source slot should still contain its original stack");
            helper.assertTrue(container.getItem(1).isEmpty(),
                    "The destination slot should have been restored despite the verification read failure");

            test.pass();
            helper.succeed();
        });
    }

    private static ItemStack statefulDiamonds(int count, int level) {
        ItemStack stack = new ItemStack(Items.DIAMOND, count);
        stack.set(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(), ItemRpgInstanceState.atLevel(level));
        return stack;
    }

    private static void assertStack(
            net.neoforged.testframework.gametest.ExtendedGameTestHelper helper,
            ItemStack stack, int expectedCount, int expectedLevel, String context) {
        helper.assertValueEqual(stack.getCount(), expectedCount, context + ": incorrect count");
        helper.assertTrue(stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()),
                context + ": missing Item Instance State component");
        helper.assertValueEqual(stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()).itemLevel(),
                expectedLevel, context + ": incorrect item level");
    }

    private static void assertRejected(
            net.neoforged.testframework.gametest.ExtendedGameTestHelper helper,
            ItemRpgInstanceStateInventoryTransactionResult result,
            ItemRpgInstanceStateInventoryTransactionResult.Reason expectedReason) {
        helper.assertTrue(result instanceof ItemRpgInstanceStateInventoryTransactionResult.Rejected,
                "Expected transaction rejection: " + expectedReason);
        if (!(result instanceof ItemRpgInstanceStateInventoryTransactionResult.Rejected rejected)) {
            throw new AssertionError("Expected rejected transaction: " + expectedReason);
        }
        helper.assertValueEqual(rejected.reason(), expectedReason, "Unexpected transaction rejection reason");
    }

    private static final class FailingSimpleContainer extends SimpleContainer {
        private boolean failNextSourceWrite;
        private FailingSimpleContainer(int size) { super(size); }
        @Override public void setItem(int slot, ItemStack stack) {
            if (slot == 0 && failNextSourceWrite) {
                failNextSourceWrite = false;
                throw new IllegalStateException("Injected source-slot write failure");
            }
            super.setItem(slot, stack);
        }
    }

    private static final class FailingRollbackReadContainer extends SimpleContainer {
        private boolean failNextSourceWrite;
        private boolean failNextRead;
        private FailingRollbackReadContainer() { super(3); }
        @Override public void setItem(int slot, ItemStack stack) {
            if (slot == 0 && failNextSourceWrite) {
                failNextSourceWrite = false;
                failNextRead = true;
                throw new IllegalStateException("Injected source-slot write failure");
            }
            super.setItem(slot, stack);
        }
        @Override public ItemStack getItem(int slot) {
            if (failNextRead) {
                failNextRead = false;
                throw new IllegalStateException("Injected rollback read failure");
            }
            return super.getItem(slot);
        }
    }
}
