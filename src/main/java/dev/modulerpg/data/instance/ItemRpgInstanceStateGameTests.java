package dev.modulerpg.data.instance;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.BlockSnapshot;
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

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m0_item_instance_state_container_save_load",
            title = "M0 item instance state container save/load",
            description = "Checks state-bearing ItemStacks through the vanilla container BlockEntity save/load serialization path.",
            enabledByDefault = true
    )
    static void containerSaveLoad(DynamicTest test) {
        test.onGameTest(helper -> {
            BlockPos sourcePos = new BlockPos(1, 1, 1);
            BlockPos destinationPos = new BlockPos(3, 1, 1);
            helper.setBlock(sourcePos, Blocks.CHEST.defaultBlockState());
            helper.setBlock(destinationPos, Blocks.CHEST.defaultBlockState());

            ChestBlockEntity source = helper.getBlockEntity(sourcePos, ChestBlockEntity.class);
            ItemStack stored = new ItemStack(Items.DIAMOND, 5);
            ItemRpgInstanceState state = ItemRpgInstanceState.atLevel(12);
            stored.set(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(), state);
            source.setItem(0, stored);
            source.setChanged();

            var level = helper.getLevel();
            BlockPos absoluteSourcePos = helper.absolutePos(sourcePos);
            BlockSnapshot savedBlock = BlockSnapshot.create(Level.OVERWORLD, level, absoluteSourcePos, 3);
            helper.assertNotNull(savedBlock.getTag(),
                    "Chest snapshot did not capture its block entity data");

            // Recreate through the same BlockEntity load path used by NeoForge's
            // block snapshot restoration. This is not a disk-backed world restart.
            var recreated = savedBlock.recreateBlockEntity(level.registryAccess());
            helper.assertTrue(recreated instanceof ChestBlockEntity,
                    "Saved chest block entity could not be recreated");
            ChestBlockEntity recreatedChest = (ChestBlockEntity) recreated;
            assertStoredStack(helper, recreatedChest.getItem(0), state, 5,
                    "Direct block-entity recreation");

            helper.setBlock(sourcePos, Blocks.AIR);
            helper.assertTrue(savedBlock.restoreToLocation(level, absoluteSourcePos, 3),
                    "Saved chest block could not be restored to the test world");

            ChestBlockEntity restored = helper.getBlockEntity(sourcePos, ChestBlockEntity.class);
            assertStoredStack(helper, restored.getItem(0), state, 5,
                    "Restored chest block entity");

            ItemStack transferred = restored.removeItem(0, 2);
            helper.assertValueEqual(transferred.getCount(), 2,
                    "Container extraction did not preserve the requested count");
            helper.assertValueEqual(transferred.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()), state,
                    "Container extraction lost the RPG state");
            helper.assertValueEqual(restored.getItem(0).getCount(), 3,
                    "Container remainder count is incorrect");
            helper.assertValueEqual(restored.getItem(0).get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()), state,
                    "Container remainder lost the RPG state");

            ChestBlockEntity destination = helper.getBlockEntity(destinationPos, ChestBlockEntity.class);
            destination.setItem(4, transferred);
            destination.setChanged();
            assertStoredStack(helper, destination.getItem(4), state, 2,
                    "Second-container transfer");

            ItemStack vanillaStack = new ItemStack(Items.DIAMOND, 3);
            destination.setItem(5, vanillaStack);
            helper.assertFalse(destination.getItem(5).has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()),
                    "A vanilla stack acquired RPG state during an unrelated container operation");

            test.pass();
            helper.succeed();
        });
    }

    private static void assertStoredStack(
            net.neoforged.testframework.gametest.ExtendedGameTestHelper helper,
            ItemStack stack,
            ItemRpgInstanceState expectedState,
            int expectedCount,
            String context
    ) {
        helper.assertFalse(stack.isEmpty(), context + ": stack unexpectedly empty");
        helper.assertValueEqual(stack.getItem(), Items.DIAMOND, context + ": wrong item type");
        helper.assertValueEqual(stack.getCount(), expectedCount, context + ": wrong stack count");
        helper.assertValueEqual(
                stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()),
                expectedState,
                context + ": RPG state was not preserved"
        );
    }

}
