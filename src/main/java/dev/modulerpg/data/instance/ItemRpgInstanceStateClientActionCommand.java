package dev.modulerpg.data.instance;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.modulerpg.ModuleRPG;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Development-only client command for sending validated container action intents. */
@EventBusSubscriber(modid = ModuleRPG.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class ItemRpgInstanceStateClientActionCommand {
    private static final String ENABLE_PROPERTY = "modulerpg.enableNetworkSmokeTests";
    private static final int PROBE_LEVEL = 42;

    private ItemRpgInstanceStateClientActionCommand() {}

    @SubscribeEvent
    public static void register(RegisterClientCommandsEvent event) {
        if (!Boolean.getBoolean(ENABLE_PROPERTY)) {
            return;
        }

        event.getDispatcher().register(Commands.literal("modulerpg")
                .then(Commands.literal("requestprobe")
                        .executes(context -> sendRequest(false, false))
                        .then(Commands.literal("stale")
                                .executes(context -> sendRequest(true, false)))
                        .then(Commands.literal("invalid-slot")
                                .executes(context -> sendRequest(false, true)))));
    }

    private static int sendRequest(boolean stale, boolean invalidSlot) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return 0;
        }

        if (invalidSlot) {
            ClientPacketDistributor.sendToServer(
                    new ItemRpgInstanceStateContainerActionRequest(999, PROBE_LEVEL)
            );
            minecraft.player.displayClientMessage(
                    Component.literal("ModuleRPG: sent an intentionally invalid menu-slot request; inspect the server log."),
                    false
            );
            return 1;
        }

        AbstractContainerMenu menu = minecraft.player.containerMenu;
        for (int menuSlot = 0; menuSlot < menu.slots.size(); menuSlot++) {
            Slot slot = menu.getSlot(menuSlot);
            if (slot.container == minecraft.player.getInventory()) {
                continue;
            }

            ItemStack stack = slot.getItem();
            int targetLevel = stale ? PROBE_LEVEL + 1 : PROBE_LEVEL;
            if (!isProbe(stack, targetLevel)) {
                continue;
            }

            int expectedLevel = stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()).itemLevel();
            ClientPacketDistributor.sendToServer(new ItemRpgInstanceStateContainerActionRequest(
                    menuSlot,
                    stale ? expectedLevel + 1 : expectedLevel
            ));
            minecraft.player.displayClientMessage(
                    Component.literal(stale
                            ? "ModuleRPG: sent an intentionally stale request; the server should reject it."
                            : "ModuleRPG: sent a container action request; observe this container from the second client."),
                    false
            );
            return 1;
        }

        minecraft.player.displayClientMessage(
                Component.literal(stale
                        ? "ModuleRPG: no level-43 probe was found in the currently open non-player container."
                        : "ModuleRPG: no level-42 probe was found in the currently open non-player container."),
                false
        );
        return 0;
    }

    private static boolean isProbe(ItemStack stack, int expectedLevel) {
        var component = ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get();
        return !stack.isEmpty()
                && stack.is(Items.NETHER_STAR)
                && stack.has(component)
                && stack.get(component).itemLevel() == expectedLevel;
    }
}
