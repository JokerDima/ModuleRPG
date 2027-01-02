package dev.modulerpg.data.instance;

import dev.modulerpg.data.definition.RegistryObjectId;
import dev.modulerpg.data.definition.RpgDefinitionId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.testframework.DynamicTest;
import net.neoforged.testframework.annotation.TestHolder;
import net.neoforged.testframework.gametest.EmptyTemplate;
import net.neoforged.testframework.gametest.GameTest;

/**
 * Exercises the registered Global Loot Modifier through LootTable#getRandomItems,
 * using the actual vanilla zombie and simple-dungeon loot tables.
 */
final class ItemRpgLootPipelineGameTests {
    private static final Identifier ZOMBIE_TYPE_ID =
            Identifier.fromNamespaceAndPath("minecraft", "zombie");
    private static final Identifier ZOMBIE_TABLE_ID =
            Identifier.fromNamespaceAndPath("minecraft", "entities/zombie");
    private static final Identifier SKELETON_TABLE_ID =
            Identifier.fromNamespaceAndPath("minecraft", "entities/skeleton");
    private static final Identifier SIMPLE_DUNGEON_TABLE_ID =
            Identifier.fromNamespaceAndPath("minecraft", "chests/simple_dungeon");
    private static final Identifier ABANDONED_MINESHAFT_TABLE_ID =
            Identifier.fromNamespaceAndPath("minecraft", "chests/abandoned_mineshaft");

    private static final RpgDefinitionId IRON_SWORD_DEFINITION = new RpgDefinitionId(
            Identifier.fromNamespaceAndPath("modulerpg", "base_items/minecraft/iron_sword")
    );
    private static final RpgDefinitionId DIAMOND_HELMET_DEFINITION = new RpgDefinitionId(
            Identifier.fromNamespaceAndPath("modulerpg", "base_items/minecraft/diamond_helmet")
    );

    private ItemRpgLootPipelineGameTests() {}

    @GameTest
    @EmptyTemplate
    @TestHolder(
            value = "m1_item_loot_modifier_exact_source_pipeline",
            title = "Проверка точных loot-источников / Exact loot-source pipeline",
            description = "Настоящие таблицы зомби и сундука проходят через Global Loot Modifier; проверяются предметы, уровни, редкость и сохранение ванильного лута. / Real zombie and chest tables pass through the Global Loot Modifier; generated gear and vanilla loot are checked.",
            enabledByDefault = true
    )
    static void exactLootSourcesGenerateGearAndRetainVanillaLoot(DynamicTest test) {
        test.onGameTest(helper -> {
            ServerLevel level = helper.getLevel();
            ReloadableServerResources resources = level.getServer().getServerResources().managers();

            ItemRpgGenerationRuleLoadResult originalSnapshot =
                    ItemRpgGenerationRuleReloadListener.swapResultForGameTest(
                            resources,
                            ItemRpgGenerationRuleLoadResult.empty()
                    );
            Map<Identifier, LootObservation> observations = new HashMap<>();
            ItemRpgSourceLootModifier.GameTestObserver originalObserver =
                    ItemRpgSourceLootModifier.swapGameTestObserver((source, original, modified) ->
                            observations.put(source.sourceId(), new LootObservation(
                                    source.sourceKind(), original, modified
                            ))
                    );
            try {
                Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, 1, 1, 1);
                Skeleton skeleton = helper.spawnWithNoFreeWill(EntityTypes.SKELETON, 3, 1, 1);

                LootTable zombieTable = getLootTable(level, ZOMBIE_TABLE_ID);
                LootTable skeletonTable = getLootTable(level, SKELETON_TABLE_ID);
                LootTable chestTable = getLootTable(level, SIMPLE_DUNGEON_TABLE_ID);
                LootTable unrelatedChestTable = getLootTable(level, ABANDONED_MINESHAFT_TABLE_ID);

                helper.assertValueEqual(zombieTable.getLootTableId(), ZOMBIE_TABLE_ID,
                        "The loaded zombie table must retain its exact queried table ID");
                helper.assertValueEqual(chestTable.getLootTableId(), SIMPLE_DUNGEON_TABLE_ID,
                        "The loaded chest table must retain its exact queried table ID");

                LootParams zombieParams = entityLootParams(level, zombie);
                LootParams skeletonParams = entityLootParams(level, skeleton);
                LootParams chestParams = chestLootParams(level);

                ItemRpgGenerationRuleCatalog configuredCatalog = configuredTestRules();
                ItemRpgGenerationRuleReloadListener.swapResultForGameTest(
                        resources,
                        new ItemRpgGenerationRuleLoadResult(configuredCatalog, List.of())
                );

                List<ItemStack> zombieLoot = roll(zombieTable, zombieParams, 0x5EEDL);
                List<ItemStack> chestLoot = roll(chestTable, chestParams, 0xC0FFEE);

                assertVanillaItemsPreserved(helper, observations.get(ZOMBIE_TYPE_ID),
                        "Entity loot must retain every vanilla zombie drop in the same modifier invocation");
                assertVanillaItemsPreserved(helper, observations.get(SIMPLE_DUNGEON_TABLE_ID),
                        "Chest loot must retain every vanilla simple-dungeon item in the same modifier invocation");

                ItemStack generatedSword = findSingleGeneratedItem(helper, zombieLoot, Items.IRON_SWORD,
                        "The exact zombie entity source must add one RPG iron sword");
                assertGeneratedItem(helper, generatedSword, 43, ItemRpgOrdinaryRarity.MYTHIC,
                        IRON_SWORD_DEFINITION, "The zombie source rule");

                ItemStack generatedHelmet = findSingleGeneratedItem(helper, chestLoot, Items.DIAMOND_HELMET,
                        "The exact simple-dungeon loot-table source must add one RPG diamond helmet");
                assertGeneratedItem(helper, generatedHelmet, 27, ItemRpgOrdinaryRarity.RARE,
                        DIAMOND_HELMET_DEFINITION, "The chest loot-table rule");

                ItemRpgInstanceId swordId =
                        generatedSword.get(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get());
                ItemRpgInstanceId helmetId =
                        generatedHelmet.get(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get());
                helper.assertTrue(!swordId.equals(helmetId),
                        "Different loot generation events must create different Item Instance IDs");

                List<ItemStack> skeletonLoot = roll(
                        skeletonTable,
                        skeletonParams,
                        0x5EEDL
                );
                assertNoGeneratedRpgItems(helper, skeletonLoot,
                        "An unrelated skeleton source must not match the zombie entity rule");

                List<ItemStack> unrelatedChestLoot = roll(
                        unrelatedChestTable,
                        chestParams,
                        0xC0FFEE
                );
                assertNoGeneratedRpgItems(helper, unrelatedChestLoot,
                        "An unrelated chest table must not match the simple-dungeon rule");
            } finally {
                ItemRpgSourceLootModifier.swapGameTestObserver(originalObserver);
                ItemRpgGenerationRuleReloadListener.swapResultForGameTest(resources, originalSnapshot);
            }

            test.pass();
            helper.succeed();
        });
    }

    private static ItemRpgGenerationRuleCatalog configuredTestRules() {
        ItemRpgGenerationRule zombieRule = new ItemRpgGenerationRule(
                Identifier.fromNamespaceAndPath("modulerpg_test", "zombie_drop"),
                ItemRpgGenerationSourceKind.ENTITY_DROP,
                ZOMBIE_TYPE_ID,
                1.0,
                List.of(new ItemRpgGenerationRule.Candidate(
                        new RegistryObjectId(Identifier.fromNamespaceAndPath("minecraft", "iron_sword")),
                        1.0
                )),
                new ItemRpgGenerationRule.ItemLevelPolicy(1, 99, 0, 0, Optional.of(43)),
                List.of(new ItemRpgGenerationRule.RarityWeight(ItemRpgOrdinaryRarity.MYTHIC, 1.0))
        );

        ItemRpgGenerationRule chestRule = new ItemRpgGenerationRule(
                Identifier.fromNamespaceAndPath("modulerpg_test", "simple_dungeon_chest"),
                ItemRpgGenerationSourceKind.LOOT_TABLE,
                SIMPLE_DUNGEON_TABLE_ID,
                1.0,
                List.of(new ItemRpgGenerationRule.Candidate(
                        new RegistryObjectId(Identifier.fromNamespaceAndPath("minecraft", "diamond_helmet")),
                        1.0
                )),
                new ItemRpgGenerationRule.ItemLevelPolicy(1, 99, 0, 0, Optional.of(27)),
                List.of(new ItemRpgGenerationRule.RarityWeight(ItemRpgOrdinaryRarity.RARE, 1.0))
        );

        return new ItemRpgGenerationRuleCatalog(Map.of(
                new ItemRpgGenerationRuleCatalog.SourceKey(
                        ItemRpgGenerationSourceKind.ENTITY_DROP,
                        ZOMBIE_TYPE_ID
                ),
                zombieRule,
                new ItemRpgGenerationRuleCatalog.SourceKey(
                        ItemRpgGenerationSourceKind.LOOT_TABLE,
                        SIMPLE_DUNGEON_TABLE_ID
                ),
                chestRule
        ));
    }

    private static LootTable getLootTable(ServerLevel level, Identifier tableId) {
        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, tableId);
        return level.getServer().reloadableRegistries().getLootTable(key);
    }

    private static LootParams entityLootParams(ServerLevel level, net.minecraft.world.entity.Entity entity) {
        return new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, entity)
                .withParameter(LootContextParams.ORIGIN, entity.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
                .create(LootContextParamSets.ENTITY);
    }

    private static LootParams chestLootParams(ServerLevel level) {
        return new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, new Vec3(0.5, 64.5, 0.5))
                .create(LootContextParamSets.CHEST);
    }

    private static List<ItemStack> roll(LootTable table, LootParams params, long seed) {
        // NeoForge's getRandomItems path applies Global Loot Modifiers; getRandomItemsRaw does not.
        return List.copyOf(table.getRandomItems(params, seed));
    }

    private static void assertVanillaItemsPreserved(
            GameTestHelper helper,
            LootObservation observation,
            String message
    ) {
        helper.assertTrue(observation != null, message + ": loot modifier was not invoked for the exact source");
        helper.assertFalse(observation.originalLoot().isEmpty(), message + ": vanilla loot was empty before modification");

        Map<Item, Integer> expectedCounts = new HashMap<>();
        observation.originalLoot().forEach(stack ->
                expectedCounts.merge(stack.getItem(), stack.getCount(), Integer::sum));
        expectedCounts.forEach((item, expectedCount) -> {
            int actualCount = observation.modifiedLoot().stream()
                    .filter(stack -> stack.getItem() == item)
                    .mapToInt(ItemStack::getCount)
                    .sum();
            helper.assertTrue(actualCount >= expectedCount,
                    message + ": missing or reduced vanilla item " + item);
        });

        helper.assertValueEqual(
                observation.modifiedLoot().size(),
                observation.originalLoot().size() + 1,
                message + ": the source rule must append exactly one new RPG stack"
        );
    }

    private static ItemStack findSingleGeneratedItem(
            GameTestHelper helper,
            List<ItemStack> loot,
            Item item,
            String message
    ) {
        List<ItemStack> generated = loot.stream()
                .filter(stack -> stack.getItem() == item
                        && stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get()))
                .toList();
        helper.assertValueEqual(generated.size(), 1, message);
        return generated.getFirst();
    }

    private static void assertGeneratedItem(
            GameTestHelper helper,
            ItemStack stack,
            int expectedLevel,
            ItemRpgOrdinaryRarity expectedRarity,
            RpgDefinitionId expectedDefinition,
            String sourceDescription
    ) {
        helper.assertValueEqual(stack.getCount(), 1,
                sourceDescription + " must generate count-one RPG gear");
        helper.assertValueEqual(stack.getMaxStackSize(), 1,
                sourceDescription + " must generate non-stackable RPG gear");
        helper.assertTrue(stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get()),
                sourceDescription + " must attach a fresh Item Instance ID");
        helper.assertTrue(stack.has(ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get()),
                sourceDescription + " must attach the resolved RPG Definition");
        helper.assertTrue(stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get()),
                sourceDescription + " must attach Item Instance State");

        ItemRpgInstanceState state = stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get());
        helper.assertValueEqual(state.itemLevel(), expectedLevel,
                sourceDescription + " must apply the configured fixed source level");
        helper.assertValueEqual(state.ordinaryRarity(), expectedRarity,
                sourceDescription + " must apply the configured ordinary rarity");
        helper.assertValueEqual(
                stack.get(ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get()),
                expectedDefinition,
                sourceDescription + " must use the explicit RPG Definition mapping"
        );
    }

    private static void assertNoGeneratedRpgItems(
            GameTestHelper helper,
            List<ItemStack> loot,
            String message
    ) {
        helper.assertTrue(loot.stream().noneMatch(
                        stack -> stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())),
                message);
    }

    private record LootObservation(
            ItemRpgGenerationSourceKind sourceKind,
            List<ItemStack> originalLoot,
            List<ItemStack> modifiedLoot
    ) {}

}
