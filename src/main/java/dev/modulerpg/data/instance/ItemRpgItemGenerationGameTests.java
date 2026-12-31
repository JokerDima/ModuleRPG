package dev.modulerpg.data.instance;

import dev.modulerpg.data.definition.ItemDefinitionCatalog;
import dev.modulerpg.data.definition.RpgDefinitionId;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;

/** Server GameTests for automatic RPG gear creation from crafting outputs. */
final class ItemRpgItemGenerationGameTests {
    private static final RpgDefinitionId IRON_SWORD_DEFINITION = new RpgDefinitionId(
            Identifier.fromNamespaceAndPath("modulerpg", "base_items/minecraft/iron_sword")
    );
    private static final RpgDefinitionId DIAMOND_HELMET_DEFINITION = new RpgDefinitionId(
            Identifier.fromNamespaceAndPath("modulerpg", "base_items/minecraft/diamond_helmet")
    );

    private ItemRpgItemGenerationGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m1_item_crafting_generates_baseline_rpg_gear",
            title = "M1 crafting creates baseline RPG gear",
            description = "Every crafted eligible output becomes a separate level-one Common RPG instance with a stable explicit Definition ID.",
            enabledByDefault = true
    )
    static void craftingCreatesBaselineGear(DynamicTest test) {
        test.onGameTest(helper -> {
            ItemStack craftedSword = new ItemStack(Items.IRON_SWORD, 2);
            ItemRpgItemGenerationService.Result result = ItemRpgItemGenerationService.prepareCrafted(
                    helper.getLevel(),
                    craftedSword,
                    ItemDefinitionCatalog.empty()
            );
            helper.assertTrue(result instanceof ItemRpgItemGenerationService.Prepared,
                    "An explicitly mapped eligible sword should be generated as RPG gear");

            var prepared = (ItemRpgItemGenerationService.Prepared) result;
            helper.assertValueEqual(prepared.instances().size(), 2,
                    "Every unit in a multi-count crafting output must become its own RPG instance");
            helper.assertValueEqual(prepared.definitionId(), IRON_SWORD_DEFINITION,
                    "Crafted gear must resolve the explicit item_definition Data Map ID");

            ItemStack first = prepared.instances().get(0);
            ItemStack second = prepared.instances().get(1);
            helper.assertValueEqual(first.getCount(), 1, "The first RPG instance must have count one");
            helper.assertValueEqual(second.getCount(), 1, "The second RPG instance must have count one");
            helper.assertTrue(!first.get(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())
                             .equals(second.get(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())),
                    "Crafted output units must never share an Instance UUID");
            helper.assertValueEqual(first.get(ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get()),
                    IRON_SWORD_DEFINITION, "The first RPG item must carry the resolved Definition ID");
            helper.assertValueEqual(first.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()),
                    ItemRpgInstanceState.craftedBaseline(), "Crafted gear starts at level one Common");
            helper.assertValueEqual(second.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()),
                    ItemRpgInstanceState.craftedBaseline(), "Every crafted item receives the same baseline state");
            helper.assertValueEqual(craftedSword.getCount(), 2,
                    "Preparation must not mutate the source crafting output");
            helper.assertFalse(craftedSword.has(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get()),
                    "Preparation must not assign identity to the source stack");

            // A second output with the same Minecraft type still receives a fresh identity.
            ItemRpgItemGenerationService.Result repeatedCraft = ItemRpgItemGenerationService.prepareCrafted(
                    helper.getLevel(),
                    new ItemStack(Items.IRON_SWORD),
                    ItemDefinitionCatalog.empty()
            );
            helper.assertTrue(repeatedCraft instanceof ItemRpgItemGenerationService.Prepared,
                    "A later crafting operation should also generate a new instance");
            var repeated = (ItemRpgItemGenerationService.Prepared) repeatedCraft;
            helper.assertTrue(!first.get(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())
                            .equals(repeated.instances().getFirst()
                                    .get(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())),
                    "Separate crafting operations must not reuse Instance UUIDs");

            test.pass();
            helper.succeed();
        });
    }

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m1_item_crafting_excludes_non_gear_and_resolves_armor",
            title = "M1 crafting excludes non-gear and resolves armor",
            description = "Ammunition and consumables remain vanilla; wearable armor uses its explicit item definition mapping.",
            enabledByDefault = true
    )
    static void craftingEligibilityAndArmorResolution(DynamicTest test) {
        test.onGameTest(helper -> {
            var arrow = ItemRpgItemGenerationService.prepareCrafted(
                    helper.getLevel(),
                    new ItemStack(Items.ARROW, 4),
                    ItemDefinitionCatalog.empty()
            );
            helper.assertTrue(arrow instanceof ItemRpgItemGenerationService.Skipped skipped
                            && skipped.reason() == ItemRpgItemGenerationService.SkipReason.NOT_ELIGIBLE_GEAR,
                    "Crafted arrows must remain normal stackable items");

            var apple = ItemRpgItemGenerationService.prepareCrafted(
                    helper.getLevel(),
                    new ItemStack(Items.APPLE, 3),
                    ItemDefinitionCatalog.empty()
            );
            helper.assertTrue(apple instanceof ItemRpgItemGenerationService.Skipped skipped
                            && skipped.reason() == ItemRpgItemGenerationService.SkipReason.NOT_ELIGIBLE_GEAR,
                    "Crafted consumables must remain normal stackable items");

            var helmet = ItemRpgItemGenerationService.prepareCrafted(
                    helper.getLevel(),
                    new ItemStack(Items.DIAMOND_HELMET),
                    ItemDefinitionCatalog.empty()
            );
            helper.assertTrue(helmet instanceof ItemRpgItemGenerationService.Prepared,
                    "Player-wearable armor must be RPG-eligible even without an archetype role");
            var preparedHelmet = (ItemRpgItemGenerationService.Prepared) helmet;
            helper.assertValueEqual(preparedHelmet.definitionId(), DIAMOND_HELMET_DEFINITION,
                    "Wearable armor must resolve its declared Definition ID");
            helper.assertValueEqual(
                    preparedHelmet.instances().getFirst()
                            .get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get())
                            .ordinaryRarity(),
                    ItemRpgOrdinaryRarity.COMMON,
                    "Crafted armor must start at Common rarity"
            );

            test.pass();
            helper.succeed();
        });
    }

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m1_item_source_policy_generates_configured_item",
            title = "M1 source policy generates configured RPG item",
            description = "An exact configured source rule selects its base item and applies the configured source-level offset and rarity weights.",
            enabledByDefault = true
    )
    static void configuredSourceRuleGeneratesItem(DynamicTest test) {
        test.onGameTest(helper -> {
            JsonObject modifierJson = new JsonObject();
            modifierJson.addProperty("priority", 1000);
            helper.assertTrue(
                    ItemRpgSourceLootModifier.CODEC.codec().parse(JsonOps.INSTANCE, modifierJson)
                            .result().isPresent(),
                    "The registered loot modifier codec must accept a default no-condition instance"
            );
            JsonObject invalidModifierJson = new JsonObject();
            invalidModifierJson.addProperty("priority", "invalid");
            helper.assertTrue(
                    ItemRpgSourceLootModifier.CODEC.codec().parse(JsonOps.INSTANCE, invalidModifierJson)
                            .error().isPresent(),
                    "The loot modifier codec must reject an invalid priority type"
            );

            Identifier sourceId = Identifier.fromNamespaceAndPath("minecraft", "zombie");
            ItemRpgGenerationRule rule = new ItemRpgGenerationRule(
                    Identifier.fromNamespaceAndPath("modulerpg", "test/zombie_drop"),
                    ItemRpgGenerationSourceKind.ENTITY_DROP,
                    sourceId,
                    1.0,
                    java.util.List.of(new ItemRpgGenerationRule.Candidate(
                            new dev.modulerpg.data.definition.RegistryObjectId(
                                    Identifier.fromNamespaceAndPath("minecraft", "iron_sword")),
                            1.0
                    )),
                    new ItemRpgGenerationRule.ItemLevelPolicy(
                            1, 100, 0, 0, java.util.Optional.of(43)),
                    java.util.List.of(new ItemRpgGenerationRule.RarityWeight(
                            ItemRpgOrdinaryRarity.MYTHIC, 1.0))
            );
            var sourceKey = new ItemRpgGenerationRuleCatalog.SourceKey(
                    ItemRpgGenerationSourceKind.ENTITY_DROP,
                    sourceId
            );
            ItemRpgGenerationRuleCatalog rules = new ItemRpgGenerationRuleCatalog(
                    java.util.Map.of(sourceKey, rule)
            );
            ItemRpgGenerationSourceContext context = new ItemRpgGenerationSourceContext(
                    ItemRpgGenerationSourceKind.ENTITY_DROP,
                    sourceId,
                    0
            );

            var generated = ItemRpgItemGenerationService.prepareFromSource(
                    helper.getLevel(),
                    context,
                    rules,
                    ItemDefinitionCatalog.empty(),
                    helper.getLevel().getRandom()
            );
            helper.assertTrue(generated instanceof ItemRpgItemGenerationService.Prepared,
                    "The matching, enabled source rule should generate an RPG item");
            ItemStack stack = ((ItemRpgItemGenerationService.Prepared) generated).instances().getFirst();
            helper.assertValueEqual(stack.getItem(), Items.IRON_SWORD,
                    "The configured weighted candidate must be selected");
            helper.assertValueEqual(
                    stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()).itemLevel(),
                    43,
                    "A zero source-level offset should preserve the source level"
            );
            helper.assertValueEqual(
                    stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()).ordinaryRarity(),
                    ItemRpgOrdinaryRarity.MYTHIC,
                    "A single positive rarity weight deterministically selects Mythic"
            );

            var missingRule = ItemRpgItemGenerationService.prepareFromSource(
                    helper.getLevel(),
                    new ItemRpgGenerationSourceContext(
                            ItemRpgGenerationSourceKind.ENTITY_DROP,
                            Identifier.fromNamespaceAndPath("minecraft", "skeleton"),
                            43
                    ),
                    rules,
                    ItemDefinitionCatalog.empty(),
                    helper.getLevel().getRandom()
            );
            helper.assertTrue(missingRule instanceof ItemRpgItemGenerationService.Skipped skipped
                            && skipped.reason() == ItemRpgItemGenerationService.SkipReason.NO_SOURCE_RULE,
                    "Unconfigured sources must not fall through to random generation");

            ItemRpgGenerationRule noFixedLevelRule = new ItemRpgGenerationRule(
                    Identifier.fromNamespaceAndPath("modulerpg", "test/zombie_drop_dynamic"),
                    ItemRpgGenerationSourceKind.ENTITY_DROP,
                    sourceId,
                    1.0,
                    java.util.List.of(new ItemRpgGenerationRule.Candidate(
                            new dev.modulerpg.data.definition.RegistryObjectId(
                                    Identifier.fromNamespaceAndPath("minecraft", "iron_sword")),
                            1.0
                    )),
                    new ItemRpgGenerationRule.ItemLevelPolicy(1, 100, 0, 0),
                    java.util.List.of(new ItemRpgGenerationRule.RarityWeight(
                            ItemRpgOrdinaryRarity.COMMON, 1.0))
            );
            var noLevelRule = new ItemRpgGenerationRuleCatalog(java.util.Map.of(
                    sourceKey, noFixedLevelRule
            ));
            var noSourceLevel = ItemRpgItemGenerationService.prepareFromSource(
                    helper.getLevel(),
                    context,
                    noLevelRule,
                    ItemDefinitionCatalog.empty(),
                    helper.getLevel().getRandom()
            );
            helper.assertTrue(noSourceLevel instanceof ItemRpgItemGenerationService.Skipped skipped
                            && skipped.reason() == ItemRpgItemGenerationService.SkipReason.SOURCE_LEVEL_UNAVAILABLE,
                    "A loot adapter without an RPG source level must not substitute a vanilla XP level");

            test.pass();
            helper.succeed();
        });
    }

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m1_item_crafting_does_not_reroll_existing_instances",
            title = "M1 crafting does not reroll existing instances",
            description = "A stack that already carries RPG instance data is not assigned a second identity.",
            enabledByDefault = true
    )
    static void alreadyIndividualizedOutputIsNotRerolled(DynamicTest test) {
        test.onGameTest(helper -> {
            var firstResult = ItemRpgItemGenerationService.prepareCrafted(
                    helper.getLevel(),
                    new ItemStack(Items.IRON_SWORD),
                    ItemDefinitionCatalog.empty()
            );
            helper.assertTrue(firstResult instanceof ItemRpgItemGenerationService.Prepared,
                    "The first test generation should succeed");
            ItemStack first = ((ItemRpgItemGenerationService.Prepared) firstResult).instances().getFirst();
            var duplicate = ItemRpgItemGenerationService.prepareCrafted(
                    helper.getLevel(),
                    first,
                    ItemDefinitionCatalog.empty()
            );
            helper.assertTrue(duplicate instanceof ItemRpgItemGenerationService.Skipped skipped
                            && skipped.reason() == ItemRpgItemGenerationService.SkipReason.ALREADY_HAS_INSTANCE_DATA,
                    "Already individualized gear must not be assigned a second identity");

            test.pass();
            helper.succeed();
        });
    }
}
