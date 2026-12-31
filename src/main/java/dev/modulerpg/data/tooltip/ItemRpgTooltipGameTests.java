package dev.modulerpg.data.tooltip;

import dev.modulerpg.data.instance.ItemRpgInstanceComponents;
import dev.modulerpg.data.instance.ItemRpgInstanceState;
import dev.modulerpg.data.profile.ItemRpgDataMaps;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;

/** Verifies the ModuleRPG tooltip content path on the real ItemStack tooltip API. */
final class ItemRpgTooltipGameTests {
    private ItemRpgTooltipGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m0_item_hover_tooltip_classification_and_profile",
            title = "M0 item hover tooltip classification and profile",
            description = "Checks that mapped RPG items receive localized ModuleRPG lines while retaining their vanilla tooltip.",
            enabledByDefault = true
    )
    static void classificationAndProfile(DynamicTest test) {
        test.onGameTest(helper -> {
            var level = helper.getLevel();

            ItemStack vanillaApple = new ItemStack(Items.APPLE);
            List<Component> vanillaLines = vanillaApple.getTooltipLines(
                    Item.TooltipContext.of(level.registryAccess()), null, TooltipFlag.NORMAL
            );
            helper.assertFalse(hasTranslation(vanillaLines, "tooltip.modulerpg.header"),
                    "An item without ModuleRPG data received a ModuleRPG tooltip section");
            helper.assertTrue(!vanillaLines.isEmpty(),
                    "The vanilla apple tooltip unexpectedly had no lines");
            helper.assertValueEqual(
                    vanillaLines.get(0).getString(),
                    vanillaApple.getHoverName().getString(),
                    "The vanilla tooltip's item name was not preserved"
            );

            ItemStack ironSword = new ItemStack(Items.IRON_SWORD);
            helper.assertNotNull(
                    ironSword.getItem().builtInRegistryHolder().getData(ItemRpgDataMaps.ITEM_ARCHETYPE),
                    "The test iron sword is missing its ModuleRPG archetype Data Map"
            );
            helper.assertNotNull(
                    ironSword.getItem().builtInRegistryHolder().getData(ItemRpgDataMaps.ITEM_PROFILE),
                    "The test iron sword is missing its ModuleRPG profile Data Map"
            );

            List<Component> rpgLines = ironSword.getTooltipLines(
                    Item.TooltipContext.of(level.registryAccess()), null, TooltipFlag.NORMAL
            );
            helper.assertTrue(hasTranslation(rpgLines, "tooltip.modulerpg.header"),
                    "A ModuleRPG-mapped item did not receive the ModuleRPG tooltip header");
            helper.assertTrue(hasTranslation(rpgLines, "tooltip.modulerpg.family"),
                    "The ModuleRPG item family was not displayed");
            helper.assertTrue(hasTranslation(rpgLines, "tooltip.modulerpg.roles"),
                    "The ModuleRPG item roles were not displayed");
            helper.assertTrue(hasTranslation(rpgLines, "tooltip.modulerpg.capabilities"),
                    "The ModuleRPG item capabilities were not displayed");
            helper.assertTrue(hasTranslation(rpgLines, "tooltip.modulerpg.profile.base_damage"),
                    "The ModuleRPG base-damage profile value was not displayed");
            helper.assertTrue(hasTranslation(rpgLines, "tooltip.modulerpg.profile.attack_speed"),
                    "The ModuleRPG attack-speed profile value was not displayed");
            helper.assertValueEqual(
                    rpgLines.get(0).getString(),
                    ironSword.getHoverName().getString(),
                    "The original Minecraft item name was removed or reordered"
            );

            test.pass();
            helper.succeed();
        });
    }

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m0_item_hover_tooltip_instance_state",
            title = "M0 item hover tooltip instance state",
            description = "Checks that an Item Instance State component triggers the ModuleRPG section even without an item archetype/profile.",
            enabledByDefault = true
    )
    static void instanceState(DynamicTest test) {
        test.onGameTest(helper -> {
            ItemStack stack = new ItemStack(Items.NETHER_STAR);
            stack.set(
                    ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(),
                    ItemRpgInstanceState.atLevel(42)
            );

            List<Component> lines = stack.getTooltipLines(
                    Item.TooltipContext.of(helper.getLevel().registryAccess()), null, TooltipFlag.NORMAL
            );
            helper.assertTrue(hasTranslation(lines, "tooltip.modulerpg.header"),
                    "A state-bearing item did not receive the ModuleRPG tooltip header");
            helper.assertTrue(hasTranslation(lines, "tooltip.modulerpg.item_level"),
                    "The current Item Instance State level was not displayed");
            helper.assertValueEqual(
                    lines.get(0).getString(),
                    stack.getHoverName().getString(),
                    "The vanilla item name was not preserved for an instance-state item"
            );

            test.pass();
            helper.succeed();
        });
    }

    private static boolean hasTranslation(List<Component> lines, String translationKey) {
        return lines.stream().anyMatch(line ->
                line.getContents() instanceof TranslatableContents contents
                        && translationKey.equals(contents.getKey()));
    }
}
