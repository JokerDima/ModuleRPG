package dev.modulerpg.data.instance;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;
import net.neoforged.testframework.gametest.GameTestPlayer;

/** Exercises Item Instance State through server-authoritative player lifecycle paths. */
final class ItemRpgInstanceStatePlayerLifecycleGameTests {
    private ItemRpgInstanceStatePlayerLifecycleGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m0_item_instance_state_player_inventory_transaction",
            title = "M0 item instance state player inventory transaction",
            description = "Checks the public server-authoritative facade against a ticking survival GameTest player inventory.",
            enabledByDefault = true
    )
    static void playerInventoryTransaction(DynamicTest test) {
        test.onGameTest(helper -> {
            var nullPlayerResult = ItemRpgInstanceStateServerService.adjustPlayerInventoryItemLevel(null, 0, 1);
            helper.assertTrue(nullPlayerResult instanceof ItemRpgInstanceStateInventoryTransactionResult.Rejected rejected
                            && rejected.reason() == ItemRpgInstanceStateInventoryTransactionResult.Reason.INVALID_PLAYER,
                    "A missing player must be rejected before inventory access");

            GameTestPlayer player = helper.makeTickingMockServerPlayerInLevel(GameType.SURVIVAL)
                    .moveToCentre();
            var inventory = player.getInventory();
            inventory.setItem(0, statefulDiamonds(4, 7));

            ItemRpgInstanceStateInventoryTransactionResult result =
                    ItemRpgInstanceStateServerService.adjustPlayerInventoryItemLevel(player, 0, 2);

            helper.assertTrue(result instanceof ItemRpgInstanceStateInventoryTransactionResult.Applied,
                    "Player inventory transaction should apply when a free slot exists");
            if (!(result instanceof ItemRpgInstanceStateInventoryTransactionResult.Applied applied)) {
                throw new AssertionError("Expected player inventory transaction to apply");
            }

            helper.assertValueEqual(applied.sourceSlot(), 0, "Unexpected player inventory source slot");
            helper.assertValueEqual(applied.destinationSlot(), 1,
                    "First available player inventory slot should receive the changed item");
            assertStack(helper, inventory.getItem(0), 3, 7, "Player inventory source remainder");
            assertStack(helper, inventory.getItem(1), 1, 9, "Player inventory changed item");

            test.pass();
            helper.succeed();
        });
    }

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m0_item_instance_state_drop_pickup",
            title = "M0 item instance state drop and pickup",
            description = "Checks that the persistent and network-synchronized component survives Player.drop and vanilla pickup.",
            enabledByDefault = true
    )
    static void dropAndPickup(DynamicTest test) {
        test.onGameTest(helper -> {
            GameTestPlayer player = helper.makeTickingMockServerPlayerInLevel(GameType.SURVIVAL)
                    .moveToCentre();
            ItemRpgInstanceState expectedState = ItemRpgInstanceState.atLevel(37);
            ItemStack toDrop = statefulDiamonds(1, expectedState.itemLevel());

            ItemEntity dropped = player.drop(toDrop, true, Prediction.SERVER_ONLY);
            if (dropped == null) {
                throw new AssertionError("Player.drop did not create an ItemEntity");
            }
            helper.assertFalse(dropped.getItem().isEmpty(), "Dropped ItemEntity has an empty stack");
            helper.assertValueEqual(dropped.getItem().getCount(), 1,
                    "Dropped ItemEntity has an unexpected stack count");
            helper.assertValueEqual(
                    dropped.getItem().get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()),
                    expectedState,
                    "Player.drop did not preserve the Item Instance State component"
            );

            dropped.setPos(player.getX(), player.getY(), player.getZ());

            helper.startSequence()
                    .thenWaitUntil(() -> helper.assertTrue(
                            !findStackWithState(player, expectedState).isEmpty(),
                            "Player did not pick up the dropped state-bearing item"
                    ))
                    .thenExecute(() -> {
                        ItemStack pickedUp = findStackWithState(player, expectedState);
                        helper.assertValueEqual(pickedUp.getCount(), 1,
                                "Pickup changed the dropped item count");
                        helper.assertValueEqual(
                                pickedUp.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()),
                                expectedState,
                                "Pickup changed the dropped Item Instance State"
                        );
                    })
                    .thenSucceed();
        });
    }

    private static ItemStack findStackWithState(GameTestPlayer player, ItemRpgInstanceState expectedState) {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty()
                    && stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get())
                    && expectedState.equals(stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()))) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack statefulDiamonds(int count, int level) {
        ItemStack stack = new ItemStack(Items.DIAMOND, count);
        stack.set(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(), ItemRpgInstanceState.atLevel(level));
        return stack;
    }

    private static void assertStack(
            net.neoforged.testframework.gametest.ExtendedGameTestHelper helper,
            ItemStack stack,
            int expectedCount,
            int expectedLevel,
            String context
    ) {
        helper.assertValueEqual(stack.getCount(), expectedCount, context + ": incorrect count");
        helper.assertTrue(stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()),
                context + ": missing Item Instance State component");
        helper.assertValueEqual(
                stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()).itemLevel(),
                expectedLevel,
                context + ": incorrect item level"
        );
    }
}
