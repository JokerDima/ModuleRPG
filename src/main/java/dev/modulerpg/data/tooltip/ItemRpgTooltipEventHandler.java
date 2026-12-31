package dev.modulerpg.data.tooltip;

import dev.modulerpg.ModuleRPG;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Selects the RPG, detailed or vanilla tooltip view on the client.
 *
 * <p>Ordinary Minecraft stacks are never modified. For an individualized RPG
 * item the default tooltip is replaced by the concise ModuleRPG view, Control
 * selects the detailed breakdown, and Alt leaves the original vanilla lines
 * intact.</p>
 */
@EventBusSubscriber(modid = ModuleRPG.MODID, value = Dist.CLIENT)
public final class ItemRpgTooltipEventHandler {
    private ItemRpgTooltipEventHandler() {}

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        ItemRpgTooltipMode mode = ItemRpgTooltipMode.resolve(
                minecraft.hasControlDown(),
                minecraft.hasAltDown()
        );
        if (mode == ItemRpgTooltipMode.VANILLA) {
            return;
        }

        List<Component> moduleLines = ItemRpgTooltipContent.create(event.getItemStack(), mode);
        if (moduleLines.isEmpty()) {
            return;
        }

        List<Component> tooltip = event.getToolTip();
        tooltip.clear();
        tooltip.addAll(moduleLines);
    }
}
