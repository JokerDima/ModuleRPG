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

    private static boolean isProbe(ItemStack stack) {
        var component = ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get();
        return !stack.isEmpty()
                && stack.is(Items.NETHER_STAR)
                && stack.has(component)
                && stack.get(component).itemLevel() == PROBE_LEVEL;
    }
}
