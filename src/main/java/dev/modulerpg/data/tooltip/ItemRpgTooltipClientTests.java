package dev.modulerpg.data.tooltip;

import dev.modulerpg.data.instance.ItemRpgInstanceComponents;
import dev.modulerpg.data.instance.ItemRpgInstanceState;
import dev.modulerpg.data.profile.ItemRpgDataMaps;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Real-client observer proving that the tooltip reads the synced Data Maps and
 * the local ItemStack component. This is intentionally a client test, not a GameTest.
 */
final class ItemRpgTooltipClientTests {
    private ItemRpgTooltipClientTests() {}

    @TestHolder(
            value = "m0_item_hover_tooltip_client_data_map_sync",
            title = "M0 client receives ModuleRPG tooltip data",
            description = "Client test: after joining a world, verifies synced item Data Maps and the real ItemStack tooltip event for mapped, vanilla and instance-state items.",
            enabledByDefault = true,
            side = Dist.CLIENT
    )
    static void tooltipUsesSyncedDataMaps(ClientTickEvent.Post event, DynamicTest test) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }

        ItemStack ironSword = new ItemStack(Items.IRON_SWORD);
        if (ironSword.getItem().builtInRegistryHolder().getData(ItemRpgDataMaps.ITEM_ARCHETYPE) == null
                || ironSword.getItem().builtInRegistryHolder().getData(ItemRpgDataMaps.ITEM_PROFILE) == null) {
            // Wait for the server's optional Data Map synchronization to finish.
            return;
        }

        List<Component> swordTooltip = ironSword.getTooltipLines(
                Item.TooltipContext.of(minecraft.level, minecraft.player),
                minecraft.player,
                TooltipFlag.NORMAL
        );
        if (!hasTranslation(swordTooltip, "tooltip.modulerpg.header")
                || !hasTranslation(swordTooltip, "tooltip.modulerpg.family")
                || !hasTranslation(swordTooltip, "tooltip.modulerpg.profile.base_damage")) {
            return;
        }
        if (swordTooltip.isEmpty()
                || !swordTooltip.get(0).getString().equals(ironSword.getHoverName().getString())) {
            return;
        }

        ItemStack apple = new ItemStack(Items.APPLE);
        List<Component> vanillaTooltip = apple.getTooltipLines(
                Item.TooltipContext.of(minecraft.level, minecraft.player),
                minecraft.player,
                TooltipFlag.NORMAL
        );
        if (hasTranslation(vanillaTooltip, "tooltip.modulerpg.header")
                || vanillaTooltip.isEmpty()
                || !vanillaTooltip.get(0).getString().equals(apple.getHoverName().getString())) {
            return;
        }

        ItemStack stateful = new ItemStack(Items.NETHER_STAR);
        stateful.set(
                ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(),
                ItemRpgInstanceState.atLevel(42)
        );
        List<Component> statefulTooltip = stateful.getTooltipLines(
                Item.TooltipContext.of(minecraft.level, minecraft.player),
                minecraft.player,
                TooltipFlag.NORMAL
        );
        if (hasTranslation(statefulTooltip, "tooltip.modulerpg.item_level")) {
            test.pass();
        }
    }

    private static boolean hasTranslation(List<Component> lines, String translationKey) {
        return lines.stream().anyMatch(line ->
                line.getContents() instanceof TranslatableContents contents
                        && translationKey.equals(contents.getKey()));
    }
}
