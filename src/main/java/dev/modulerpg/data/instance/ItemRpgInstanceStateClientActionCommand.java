package dev.modulerpg.data.instance;

import dev.modulerpg.ModuleRPG;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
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
@EventBusSubscriber(modid = ModuleRPG.MODID, value = Dist.CLIENT)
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

    static int sendRequest(boolean stale, boolean invalidSlot) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            ModuleRPG.LOGGER.info("[ModuleRPG] Container smoke input ignored: no active client player/world");
            return 0;
        }

        if (invalidSlot) {
            ClientPacketDistributor.sendToServer(
                    new ItemRpgInstanceStateContainerActionRequest(999, PROBE_LEVEL)
            );
            ModuleRPG.LOGGER.info("[ModuleRPG] F10 smoke request sent: deliberately invalid menu slot 999");
            return 1;
        }

        AbstractContainerMenu menu = minecraft.player.containerMenu;
        for (int menuSlot = 0; menuSlot < menu.slots.size(); menuSlot++) {
            Slot slot = menu.getSlot(menuSlot);
            if (slot.container == minecraft.player.getInventory()) {
                continue;
            }

            ItemStack stack = slot.getItem();
            if (!isProbe(stack, PROBE_LEVEL)
                    && !(stale && isProbe(stack, PROBE_LEVEL + 1))) {
                continue;
            }

            int observedLevel = stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()).itemLevel();
            int expectedLevel = stale ? observedLevel + 1 : observedLevel;
            ClientPacketDistributor.sendToServer(new ItemRpgInstanceStateContainerActionRequest(
                    menuSlot,
                    expectedLevel
            ));
            ModuleRPG.LOGGER.info(
                    "[ModuleRPG] {} smoke request sent: menuSlot={}, observedLevel={}, expectedLevel={}",
                    stale ? "F9 stale-state" : "F8 apply",
                    menuSlot,
                    observedLevel,
                    expectedLevel
            );
            return 1;
        }

        ModuleRPG.LOGGER.info(
                "[ModuleRPG] {} smoke request not sent: no Nether Star probe at level {}{} in the currently open non-player container",
                stale ? "F9 stale-state" : "F8 apply",
                PROBE_LEVEL,
                stale ? " or " + (PROBE_LEVEL + 1) : ""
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
