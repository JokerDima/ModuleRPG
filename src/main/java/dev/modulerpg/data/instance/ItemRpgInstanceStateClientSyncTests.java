package dev.modulerpg.data.instance;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;

/**
 * Manual client-side observers for real inventory component synchronization.
 *
 * <p>These are deliberately event-based client tests, not GameTests: GameTestPlayer uses a mock
 * connection and cannot prove that a real client received the component over the network.</p>
 */
final class ItemRpgInstanceStateClientSyncTests {
    private static final int PROBE_LEVEL = 42;
    private static final int MOVED_TO_SLOT = 34;
    private static final int CONTAINER_ACTION_LEVEL = 43;

    private ItemRpgInstanceStateClientSyncTests() {}

    @TestHolder(
            value = "m0_item_instance_state_client_receives_server_component",
            title = "M0 client receives server Item Instance State",
            description = "Manual client test: run /modulerpg syncprobe on the server. Passes only after this real client sees the server-created Nether Star at level 42. The framework resets default-enabled client tests on every login, so reconnecting tests initial inventory synchronization too.",
            enabledByDefault = true,
            side = Dist.CLIENT
    )
    static void receivesServerComponent(ClientTickEvent.Post event, DynamicTest test) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }

        for (int slot = 0; slot < minecraft.player.getInventory().getContainerSize(); slot++) {
            if (isProbe(minecraft.player.getInventory().getItem(slot))) {
                test.pass();
                return;
            }
        }
    }

    @TestHolder(
            value = "m0_item_instance_state_client_observes_inventory_slot_move",
            title = "M0 client observes Item Instance State after slot move",
            description = "Manual client test: after the receive test passes, move the probe Nether Star from inventory slot 35 to slot 34. Passes only when the local client inventory reports level 42 in slot 34.",
            enabledByDefault = true,
            side = Dist.CLIENT
    )
    static void observesSlotMove(ClientTickEvent.Post event, DynamicTest test) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }

        if (isProbe(minecraft.player.getInventory().getItem(MOVED_TO_SLOT))) {
            test.pass();
        }
    }

    @TestHolder(
            value = "m0_item_instance_state_second_client_observes_shared_container_action",
            title = "M0 client observes server action in shared container",
            description = "Manual two-client test: both clients open the same chest containing the level-42 probe. Press F8 on either client while the chest screen remains open. This test passes only when this real client observes level 43 in the shared container.",
            enabledByDefault = true,
            side = Dist.CLIENT
    )
    static void observesSharedContainerAction(ClientTickEvent.Post event, DynamicTest test) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }

        var menu = minecraft.player.containerMenu;
        for (int menuSlot = 0; menuSlot < menu.slots.size(); menuSlot++) {
            var slot = menu.getSlot(menuSlot);
            if (slot.container == minecraft.player.getInventory()) {
                continue;
            }
            if (isProbeAtLevel(slot.getItem(), CONTAINER_ACTION_LEVEL)) {
                test.pass();
                return;
            }
        }
    }

    private static boolean isProbeAtLevel(ItemStack stack, int expectedLevel) {
        var component = ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get();
        return !stack.isEmpty()
                && stack.is(Items.NETHER_STAR)
                && stack.has(component)
                && stack.get(component).itemLevel() == expectedLevel;
    }

    private static boolean isProbe(ItemStack stack) {
        var component = ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get();
        return !stack.isEmpty()
                && stack.is(Items.NETHER_STAR)
                && stack.has(component)
                && stack.get(component).itemLevel() == PROBE_LEVEL;
    }
}
