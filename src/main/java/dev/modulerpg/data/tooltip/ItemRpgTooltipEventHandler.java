package dev.modulerpg.data.tooltip;

import dev.modulerpg.ModuleRPG;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Appends ModuleRPG information while preserving the original Minecraft tooltip.
 *
 * <p>This event is side-independent and can also be fired while Minecraft builds
 * tooltip search data with no current player. The content builder only reads the
 * stack's synced Data Maps and persistent Data Components, so it does not depend
 * on a player or world context.</p>
 */
@EventBusSubscriber(modid = ModuleRPG.MODID)
public final class ItemRpgTooltipEventHandler {
    private ItemRpgTooltipEventHandler() {}

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        List<Component> moduleLines = ItemRpgTooltipContent.create(event.getItemStack());
        if (moduleLines.isEmpty()) {
            return;
        }

        List<Component> tooltip = event.getToolTip();
        tooltip.add(Component.empty());
        tooltip.addAll(moduleLines);
    }
}
