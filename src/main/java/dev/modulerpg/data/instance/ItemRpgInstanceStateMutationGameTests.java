package dev.modulerpg.data.instance;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;

/**
 * Verifies controlled Item Instance State mutations and stack isolation.
 */
final class ItemRpgInstanceStateMutationGameTests {
    private ItemRpgInstanceStateMutationGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m0_item_instance_state_mutation_lifecycle",
            title = "M0 item instance state mutation lifecycle",
            description = "Checks one-item isolation, level boundaries and atomic rejection.",
            enabledByDefault = true
    )
    static void mutationLifecycle(DynamicTest test) {
        test.onGameTest(helper -> {
            var component = ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get();

            ItemStack source = new ItemStack(Items.DIAMOND, 4);
            ItemRpgInstanceState originalState = ItemRpgInstanceState.atLevel(7);
            source.set(component, originalState);

            ItemRpgInstanceStateMutationResult multiResult =
                    ItemRpgInstanceStateMutationService.adjustItemLevel(source, 2);
            helper.assertTrue(multiResult instanceof ItemRpgInstanceStateMutationResult.Applied,
                    "A valid mutation of a multi-item stack should apply");
            if (!(multiResult instanceof ItemRpgInstanceStateMutationResult.Applied multiApplied)) {
                throw new AssertionError("Expected applied multi-stack mutation");
            }

            helper.assertValueEqual(multiApplied.changedStack().getCount(), 1,
                    "The mutated stack must contain exactly one item");
            helper.assertValueEqual(multiApplied.changedStack().get(component).itemLevel(), 9,
                    "The isolated item did not receive the new level");
            helper.assertValueEqual(multiApplied.remainder().getCount(), 3,
                    "The original stack should retain the other three items");
            helper.assertValueEqual(multiApplied.remainder().get(component), originalState,
                    "The remainder should retain the original state");
            helper.assertFalse(
                    ItemStack.isSameItemSameComponents(multiApplied.changedStack(), multiApplied.remainder()),
                    "Stacks with different RPG levels must not be component-compatible"
            );

            ItemStack single = new ItemStack(Items.DIAMOND);
            single.set(component, ItemRpgInstanceState.atLevel(5));
            ItemRpgInstanceStateMutationResult singleResult =
                    ItemRpgInstanceStateMutationService.adjustItemLevel(single, -2);
            helper.assertTrue(singleResult instanceof ItemRpgInstanceStateMutationResult.Applied,
                    "A valid single-item mutation should apply");
            if (!(singleResult instanceof ItemRpgInstanceStateMutationResult.Applied singleApplied)) {
                throw new AssertionError("Expected applied single-item mutation");
            }
            helper.assertValueEqual(singleApplied.changedStack().getCount(), 1,
                    "Single-item mutation changed the stack count");
            helper.assertTrue(singleApplied.remainder().isEmpty(),
                    "Single-item mutation should not produce a remainder");
            helper.assertValueEqual(singleApplied.changedStack().get(component).itemLevel(), 3,
                    "Single-item mutation did not apply the negative delta");

            ItemStack missingState = new ItemStack(Items.DIAMOND, 3);
            assertRejectedWithoutMutation(
                    helper,
                    missingState,
                    1,
                    ItemRpgInstanceStateMutationResult.Reason.MISSING_STATE,
                    3,
                    null
            );

            ItemStack zeroDelta = new ItemStack(Items.DIAMOND, 3);
            zeroDelta.set(component, ItemRpgInstanceState.atLevel(4));
            ItemRpgInstanceState zeroDeltaState = zeroDelta.get(component);
            assertRejectedWithoutMutation(
                    helper,
                    zeroDelta,
                    0,
                    ItemRpgInstanceStateMutationResult.Reason.ZERO_DELTA,
                    3,
                    zeroDeltaState
            );

            ItemStack belowMinimum = new ItemStack(Items.DIAMOND, 3);
            belowMinimum.set(component, ItemRpgInstanceState.atLevel(1));
            ItemRpgInstanceState minimumState = belowMinimum.get(component);
            assertRejectedWithoutMutation(
                    helper,
                    belowMinimum,
                    -1,
                    ItemRpgInstanceStateMutationResult.Reason.LEVEL_BELOW_MINIMUM,
                    3,
                    minimumState
            );

            ItemStack overflow = new ItemStack(Items.DIAMOND, 3);
            overflow.set(component, ItemRpgInstanceState.atLevel(Integer.MAX_VALUE));
            ItemRpgInstanceState maximumState = overflow.get(component);
            assertRejectedWithoutMutation(
                    helper,
                    overflow,
                    1,
                    ItemRpgInstanceStateMutationResult.Reason.LEVEL_OVERFLOW,
                    3,
                    maximumState
            );

            ItemRpgInstanceStateMutationResult emptyResult =
                    ItemRpgInstanceStateMutationService.adjustItemLevel(ItemStack.EMPTY, 1);
            helper.assertTrue(emptyResult instanceof ItemRpgInstanceStateMutationResult.Rejected rejected
                            && rejected.reason() == ItemRpgInstanceStateMutationResult.Reason.EMPTY_SOURCE,
                    "An empty source should be rejected explicitly");

            test.pass();
            helper.succeed();
        });
    }

    private static void assertRejectedWithoutMutation(
            net.neoforged.testframework.gametest.ExtendedGameTestHelper helper,
            ItemStack source,
            int delta,
            ItemRpgInstanceStateMutationResult.Reason expectedReason,
            int expectedCount,
            ItemRpgInstanceState expectedState
    ) {
        ItemRpgInstanceStateMutationResult result =
                ItemRpgInstanceStateMutationService.adjustItemLevel(source, delta);
        helper.assertTrue(result instanceof ItemRpgInstanceStateMutationResult.Rejected,
                "Invalid mutation should be rejected: " + expectedReason);
        if (!(result instanceof ItemRpgInstanceStateMutationResult.Rejected rejected)) {
            throw new AssertionError("Expected rejected mutation: " + expectedReason);
        }
        helper.assertValueEqual(rejected.reason(), expectedReason,
                "Unexpected mutation rejection reason");
        helper.assertValueEqual(source.getCount(), expectedCount,
                "Rejected mutation changed the source stack count");
        if (expectedState != null) {
            helper.assertValueEqual(
                    source.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()),
                    expectedState,
                    "Rejected mutation changed the source state"
            );
        } else {
            helper.assertFalse(source.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()),
                    "Rejected mutation attached state to a vanilla stack"
            );
        }
    }
}
