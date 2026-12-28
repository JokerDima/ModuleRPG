package dev.modulerpg.data.instance;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.RegistryLayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;

/**
 * Verifies ItemRPG state persistence and ItemStack component lifecycle.
 */
final class ItemRpgInstanceStateGameTests {
    private ItemRpgInstanceStateGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m0_item_instance_state_stack_lifecycle",
            title = "M0 item instance state stack lifecycle",
            description = "Checks ItemStack component persistence, copy, split and stack compatibility.",
            enabledByDefault = true
    )
    static void stackLifecycle(DynamicTest test) {
        test.onGameTest(helper -> {
            ItemStack original = new ItemStack(Items.DIAMOND, 4);
            ItemRpgInstanceState state = ItemRpgInstanceState.atLevel(7);
            original.set(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(), state);

            helper.assertTrue(original.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()),
                    "The state component was not attached");
            helper.assertValueEqual(
                    original.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()),
                    state,
                    "The attached state does not match the source value"
            );

            ItemStack copied = original.copy();
            helper.assertValueEqual(copied.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()), state,
                    "ItemStack.copy did not preserve the state component");
            helper.assertValueEqual(copied.getCount(), 4,
                    "ItemStack.copy did not preserve the stack count");

            ItemStack split = original.split(1);
            helper.assertValueEqual(split.getCount(), 1, "Split stack should contain one item");
            helper.assertValueEqual(original.getCount(), 3, "Original stack should retain three items");
            helper.assertValueEqual(split.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()), state,
                    "Split stack did not preserve the state component");
            helper.assertValueEqual(original.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()), state,
                    "Remaining stack did not preserve the state component");

            ItemStack equalState = new ItemStack(Items.DIAMOND, 2);
            equalState.set(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(), ItemRpgInstanceState.atLevel(7));
            ItemStack differentState = new ItemStack(Items.DIAMOND, 2);
            differentState.set(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(), ItemRpgInstanceState.atLevel(8));

            helper.assertTrue(ItemStack.isSameItemSameComponents(split, equalState),
                    "Stacks with equal RPG state should be component-compatible");
            helper.assertFalse(ItemStack.isSameItemSameComponents(split, differentState),
                    "Stacks with different RPG state must not be component-compatible");

            RegistryAccess registryAccess = helper.getLevel().registryAccess();
            var ops = registryAccess.createSerializationContext(NbtOps.INSTANCE);
            Tag encoded = ItemStack.CODEC.encodeStart(ops, split).result().orElseThrow(
                    () -> new AssertionError("ItemStack codec failed to encode the state-bearing stack")
            );
            ItemStack decoded = ItemStack.CODEC.parse(ops, encoded).result().orElseThrow(
                    () -> new AssertionError("ItemStack codec failed to decode the state-bearing stack")
            );
            helper.assertValueEqual(decoded.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()), state,
                    "ItemStack codec round-trip did not preserve the RPG state");
            helper.assertValueEqual(decoded.getCount(), 1,
                    "ItemStack codec round-trip did not preserve stack count");

            ItemStack vanillaStack = new ItemStack(Items.DIAMOND);
            helper.assertFalse(vanillaStack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()),
                    "Vanilla stacks must not receive RPG state implicitly");

            test.pass();
            helper.succeed();
        });
    }
}
