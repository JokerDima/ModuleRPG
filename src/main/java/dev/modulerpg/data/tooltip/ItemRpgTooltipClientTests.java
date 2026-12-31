package dev.modulerpg.data.tooltip;

import dev.modulerpg.data.definition.RpgDefinitionId;
import dev.modulerpg.data.instance.ItemRpgInstanceComponents;
import dev.modulerpg.data.instance.ItemRpgInstanceId;
import dev.modulerpg.data.instance.ItemRpgInstanceState;
import dev.modulerpg.data.profile.ItemRpgDataMaps;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Real-client observer proving that only identified gear receives the default
 * ModuleRPG tooltip while Data Maps are synchronized to the client.
 */
final class ItemRpgTooltipClientTests {
    private static final RpgDefinitionId TEST_DEFINITION_ID = new RpgDefinitionId(
            Identifier.fromNamespaceAndPath("modulerpg", "client_test/iron_sword")
    );

    private ItemRpgTooltipClientTests() {}

    @TestHolder(
            value = "m0_item_hover_tooltip_client_data_map_sync",
            title = "M0 client receives ModuleRPG tooltip data",
            description = "Client test: after joining a world, verifies synced item Data Maps and default/detailed tooltip modes for identified RPG gear.",
            enabledByDefault = true,
            side = Dist.CLIENT
    )
    static void tooltipUsesSyncedDataMaps(ClientTickEvent.Post event, DynamicTest test) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null
                || minecraft.hasControlDown() || minecraft.hasAltDown()) {
            return;
        }

        ItemStack ordinarySword = new ItemStack(Items.IRON_SWORD);
        if (ordinarySword.getItem().builtInRegistryHolder().getData(ItemRpgDataMaps.ITEM_ARCHETYPE) == null
                || ordinarySword.getItem().builtInRegistryHolder().getData(ItemRpgDataMaps.ITEM_PROFILE) == null) {
            // Wait for the server's optional Data Map synchronization to finish.
            return;
        }

        List<Component> ordinarySwordTooltip = ordinarySword.getTooltipLines(
                Item.TooltipContext.of(minecraft.level, minecraft.player),
                minecraft.player,
                TooltipFlag.NORMAL
        );
        if (hasTranslation(ordinarySwordTooltip, "tooltip.modulerpg.summary.header")) {
            return;
        }

        ItemStack rpgSword = new ItemStack(Items.IRON_SWORD);
        rpgSword.set(
                ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get(),
                ItemRpgInstanceId.create()
        );
        rpgSword.set(ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get(), TEST_DEFINITION_ID);
        rpgSword.set(
                ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(),
                ItemRpgInstanceState.atLevel(43)
        );

        List<Component> summary = rpgSword.getTooltipLines(
                Item.TooltipContext.of(minecraft.level, minecraft.player),
                minecraft.player,
                TooltipFlag.NORMAL
        );
        if (!hasTranslation(summary, "tooltip.modulerpg.summary.header")
                || !hasTranslation(summary, "tooltip.modulerpg.item_level")) {
            return;
        }
        if (summary.isEmpty()
                || !summary.get(0).getString().equals(rpgSword.getHoverName().getString())) {
            return;
        }

        List<Component> detailed = ItemRpgTooltipContent.create(
                rpgSword,
                ItemRpgTooltipMode.DETAILED
        );
        if (!hasTranslation(detailed, "tooltip.modulerpg.detail.profile_source")
                || !hasTranslation(detailed, "tooltip.modulerpg.profile.base_damage")) {
            return;
        }

        ItemStack apple = new ItemStack(Items.APPLE);
        List<Component> vanillaTooltip = apple.getTooltipLines(
                Item.TooltipContext.of(minecraft.level, minecraft.player),
                minecraft.player,
                TooltipFlag.NORMAL
        );
        if (hasTranslation(vanillaTooltip, "tooltip.modulerpg.summary.header")
                || vanillaTooltip.isEmpty()
                || !vanillaTooltip.get(0).getString().equals(apple.getHoverName().getString())) {
            return;
        }

        test.pass();
    }

    private static boolean hasTranslation(List<Component> lines, String translationKey) {
        return lines.stream().anyMatch(line ->
                line.getContents() instanceof TranslatableContents contents
                        && translationKey.equals(contents.getKey()));
    }
}
