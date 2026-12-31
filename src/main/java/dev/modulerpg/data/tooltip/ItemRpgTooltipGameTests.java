package dev.modulerpg.data.tooltip;

import dev.modulerpg.data.definition.RpgDefinitionId;
import dev.modulerpg.data.instance.ItemRpgInstanceComponents;
import dev.modulerpg.data.instance.ItemRpgInstanceId;
import dev.modulerpg.data.instance.ItemRpgInstanceState;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;

/** Verifies the concise and detailed ModuleRPG tooltip content builders. */
final class ItemRpgTooltipGameTests {
    private static final RpgDefinitionId TEST_DEFINITION_ID = new RpgDefinitionId(
            Identifier.fromNamespaceAndPath("modulerpg", "test/iron_sword")
    );

    private ItemRpgTooltipGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m0_item_hover_tooltip_classification_and_profile",
            title = "M0 item hover tooltip classification and profile",
            description = "Checks that only individualized RPG gear receives the mod view and that summary/detail contain the appropriate data.",
            enabledByDefault = true
    )
    static void classificationAndProfile(DynamicTest test) {
        test.onGameTest(helper -> {
            ItemStack vanillaApple = new ItemStack(Items.APPLE);
            helper.assertTrue(
                    ItemRpgTooltipContent.create(vanillaApple, ItemRpgTooltipMode.SUMMARY).isEmpty(),
                    "A vanilla consumable must keep its normal tooltip"
            );

            ItemStack ordinaryMappedSword = new ItemStack(Items.IRON_SWORD);
            helper.assertTrue(
                    ItemRpgTooltipContent.create(ordinaryMappedSword, ItemRpgTooltipMode.SUMMARY).isEmpty(),
                    "A Data Map classification alone must not replace the tooltip of an ordinary vanilla sword"
            );

            ItemStack rpgSword = createRpgSword();
            rpgSword.set(
                    ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(),
                    ItemRpgInstanceState.atLevel(43)
            );

            List<Component> summary = ItemRpgTooltipContent.create(
                    rpgSword,
                    ItemRpgTooltipMode.SUMMARY
            );
            helper.assertTrue(!summary.isEmpty(), "An individualized RPG sword should have a ModuleRPG summary");
            helper.assertValueEqual(
                    summary.get(0).getString(),
                    rpgSword.getHoverName().getString(),
                    "The first line must be the item's current display name"
            );
            helper.assertTrue(hasTranslation(summary, "tooltip.modulerpg.summary.header"),
                    "The concise RPG summary heading was not displayed");
            helper.assertTrue(hasTranslation(summary, "tooltip.modulerpg.item_level"),
                    "The current RPG item level was not displayed");
            helper.assertTrue(hasTranslation(summary, "tooltip.modulerpg.durability"),
                    "Vanilla durability was not included in the RPG summary");
            helper.assertTrue(hasTranslation(summary, "tooltip.modulerpg.controls"),
                    "The summary did not explain the modifier-key controls");
            helper.assertFalse(hasTranslation(summary, "tooltip.modulerpg.profile.base_damage"),
                    "A source profile value must not be presented as an effective final stat in the concise view");

            List<Component> detailed = ItemRpgTooltipContent.create(
                    rpgSword,
                    ItemRpgTooltipMode.DETAILED
            );
            helper.assertTrue(hasTranslation(detailed, "tooltip.modulerpg.detail.header"),
                    "The detailed RPG view did not receive its heading");
            helper.assertTrue(hasTranslation(detailed, "tooltip.modulerpg.detail.item_id"),
                    "The detailed RPG view did not show the Minecraft item ID");
            helper.assertTrue(hasTranslation(detailed, "tooltip.modulerpg.detail.definition_id"),
                    "The detailed RPG view did not show the RPG Definition ID");
            helper.assertTrue(hasTranslation(detailed, "tooltip.modulerpg.detail.instance_id"),
                    "The detailed RPG view did not show the Instance ID");
            helper.assertTrue(hasTranslation(detailed, "tooltip.modulerpg.detail.archetype_source"),
                    "The detailed RPG view did not identify the archetype data source");
            helper.assertTrue(hasTranslation(detailed, "tooltip.modulerpg.detail.profile_source"),
                    "The detailed RPG view did not identify the profile data source");
            helper.assertTrue(hasTranslation(detailed, "tooltip.modulerpg.detail.profile_note"),
                    "The raw profile values were not distinguished from resolved final stats");
            helper.assertTrue(hasTranslation(detailed, "tooltip.modulerpg.profile.base_damage"),
                    "The raw base-damage profile value was not available in the detailed view");
            helper.assertTrue(hasTranslation(detailed, "tooltip.modulerpg.profile.attack_speed"),
                    "The raw attack-speed profile value was not available in the detailed view");
            helper.assertTrue(hasTranslation(detailed, "tooltip.modulerpg.detail.durability_source"),
                    "The detailed view did not identify the durability source");

            helper.assertTrue(
                    ItemRpgTooltipContent.create(rpgSword, ItemRpgTooltipMode.VANILLA).isEmpty(),
                    "The vanilla mode must not replace or append any lines"
            );

            ItemStack arrowWithLegacyState = new ItemStack(Items.ARROW);
            arrowWithLegacyState.set(
                    ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(),
                    ItemRpgInstanceState.atLevel(12)
            );
            helper.assertTrue(
                    ItemRpgTooltipContent.create(arrowWithLegacyState, ItemRpgTooltipMode.SUMMARY).isEmpty(),
                    "Ammunition must not receive the RPG gear tooltip, even if stale prototype state is present"
            );
            arrowWithLegacyState.set(
                    ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get(),
                    ItemRpgInstanceId.create()
            );
            arrowWithLegacyState.set(
                    ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get(),
                    TEST_DEFINITION_ID
            );
            helper.assertTrue(
                    ItemRpgTooltipContent.create(arrowWithLegacyState, ItemRpgTooltipMode.SUMMARY).isEmpty(),
                    "Ammunition must remain excluded even if identity components are injected"
            );

            test.pass();
            helper.succeed();
        });
    }

    private static ItemStack createRpgSword() {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        stack.set(
                ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get(),
                ItemRpgInstanceId.create()
        );
        stack.set(
                ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get(),
                TEST_DEFINITION_ID
        );
        return stack;
    }

    private static boolean hasTranslation(List<Component> lines, String translationKey) {
        return lines.stream().anyMatch(line ->
                line.getContents() instanceof TranslatableContents contents
                        && translationKey.equals(contents.getKey()));
    }
}
