package dev.modulerpg.data.instance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

final class ItemRpgGenerationRuleCodecTest {
    private static final Identifier RESOURCE_ID =
            Identifier.fromNamespaceAndPath("modulerpg", "item_generation_rules/zombie.json");
    private static final Identifier RULE_ID =
            Identifier.fromNamespaceAndPath("modulerpg", "zombie");
    private static final Identifier ZOMBIE_ID =
            Identifier.fromNamespaceAndPath("minecraft", "zombie");
    private static final Identifier IRON_SWORD_ID =
            Identifier.fromNamespaceAndPath("minecraft", "iron_sword");

    @Test
    void validRuleRoundTripsAllConfiguredGenerationInputs() {
        JsonObject input = validRuleJson(RULE_ID);

        ItemRpgGenerationRule decoded = ItemRpgGenerationRule.CODEC.parse(JsonOps.INSTANCE, input)
                .result()
                .orElseThrow();

        assertEquals(ItemRpgGenerationSourceKind.ENTITY_DROP, decoded.sourceKind());
        assertEquals(ZOMBIE_ID, decoded.sourceId());
        assertEquals(0.25, decoded.chance());
        assertEquals(2, decoded.candidates().size());
        assertEquals(1, decoded.itemLevel().minimumItemLevel());
        assertEquals(99, decoded.itemLevel().maximumItemLevel());
        assertEquals(-2, decoded.itemLevel().sourceLevelOffsetMin());
        assertEquals(3, decoded.itemLevel().sourceLevelOffsetMax());
        assertEquals(java.util.Optional.of(43), decoded.itemLevel().fixedSourceLevel());
        assertEquals(ItemRpgOrdinaryRarity.COMMON, decoded.rarityWeights().getFirst().rarity());

        JsonObject encoded = ItemRpgGenerationRule.CODEC.encodeStart(JsonOps.INSTANCE, decoded)
                .result()
                .orElseThrow()
                .getAsJsonObject();
        assertEquals(input, encoded);
    }

    @Test
    void chanceAndWeightsMustBeFiniteAndWithinTheirDomains() {
        JsonObject badChance = validRuleJson(RULE_ID);
        badChance.addProperty("chance", 1.01);

        JsonObject badCandidateWeight = validRuleJson(RULE_ID);
        badCandidateWeight.getAsJsonArray("candidates").get(0).getAsJsonObject()
                .addProperty("weight", 0.0);

        JsonObject badRarityWeight = validRuleJson(RULE_ID);
        badRarityWeight.getAsJsonArray("rarity_weights").get(0).getAsJsonObject()
                .addProperty("weight", -1.0);

        assertDecodeFails(badChance);
        assertDecodeFails(badCandidateWeight);
        assertDecodeFails(badRarityWeight);
    }

    @Test
    void duplicateCandidatesAndRaritiesAreRejected() {
        JsonObject duplicateCandidates = validRuleJson(RULE_ID);
        JsonObject firstCandidate = duplicateCandidates.getAsJsonArray("candidates")
                .get(0).getAsJsonObject().deepCopy();
        duplicateCandidates.getAsJsonArray("candidates").add(firstCandidate);

        JsonObject duplicateRarities = validRuleJson(RULE_ID);
        JsonObject firstRarity = duplicateRarities.getAsJsonArray("rarity_weights")
                .get(0).getAsJsonObject().deepCopy();
        duplicateRarities.getAsJsonArray("rarity_weights").add(firstRarity);

        assertDecodeFails(duplicateCandidates);
        assertDecodeFails(duplicateRarities);
    }

    @Test
    void ruleLoaderRequiresResourceIdMatchAndRegisteredCandidates() {
        JsonObject valid = validRuleJson(RULE_ID);
        var loaded = ItemRpgGenerationRuleCatalogLoader.load(
                Map.of(RESOURCE_ID, valid),
                Set.of(IRON_SWORD_ID, Identifier.fromNamespaceAndPath("minecraft", "diamond_sword"))
        );

        assertEquals(1, loaded.catalog().rules().size());
        assertTrue(loaded.diagnostics().isEmpty());

        JsonObject wrongId = validRuleJson(
                Identifier.fromNamespaceAndPath("modulerpg", "a_different_rule")
        );
        var mismatched = ItemRpgGenerationRuleCatalogLoader.load(
                Map.of(RESOURCE_ID, wrongId),
                Set.of(IRON_SWORD_ID, Identifier.fromNamespaceAndPath("minecraft", "diamond_sword"))
        );
        assertTrue(mismatched.catalog().rules().isEmpty());
        assertTrue(mismatched.diagnostics().stream().anyMatch(diagnostic ->
                diagnostic.code() == ItemRpgGenerationRuleLoadResult.Code.RESOURCE_ID_MISMATCH));

        var unresolved = ItemRpgGenerationRuleCatalogLoader.load(
                Map.of(RESOURCE_ID, valid),
                Set.of(Identifier.fromNamespaceAndPath("minecraft", "diamond_sword"))
        );
        assertTrue(unresolved.catalog().rules().isEmpty());
        assertTrue(unresolved.diagnostics().stream().anyMatch(diagnostic ->
                diagnostic.code() == ItemRpgGenerationRuleLoadResult.Code.UNRESOLVED_ITEM));
    }

    @Test
    void twoRulesCannotSilentlyOverrideTheSameSourceSelector() {
        Identifier secondResource = Identifier.fromNamespaceAndPath("othermod", "item_generation_rules/another.json");
        JsonObject first = validRuleJson(RULE_ID);
        JsonObject second = validRuleJson(
                Identifier.fromNamespaceAndPath("othermod", "another")
        );
        var loaded = ItemRpgGenerationRuleCatalogLoader.load(
                Map.of(
                        RESOURCE_ID, first,
                        secondResource, second
                ),
                Set.of(IRON_SWORD_ID, Identifier.fromNamespaceAndPath("minecraft", "diamond_sword"))
        );

        assertTrue(loaded.catalog().rules().isEmpty());
        assertEquals(2, loaded.diagnostics().stream()
                .filter(diagnostic -> diagnostic.code()
                        == ItemRpgGenerationRuleLoadResult.Code.DUPLICATE_SOURCE_RULE)
                .count());
    }

    private static void assertDecodeFails(JsonObject input) {
        assertTrue(ItemRpgGenerationRule.CODEC.parse(JsonOps.INSTANCE, input).error().isPresent(),
                () -> "Expected source rule decoding to fail: " + input);
    }

    private static JsonObject validRuleJson(Identifier ruleId) {
        JsonObject json = new JsonObject();
        json.addProperty("id", ruleId.toString());
        json.addProperty("source_kind", "entity_drop");
        json.addProperty("source_id", ZOMBIE_ID.toString());
        json.addProperty("chance", 0.25);

        JsonArray candidates = new JsonArray();
        candidates.add(candidate(IRON_SWORD_ID, 3.0));
        candidates.add(candidate(
                Identifier.fromNamespaceAndPath("minecraft", "diamond_sword"),
                1.0
        ));
        json.add("candidates", candidates);

        JsonObject itemLevel = new JsonObject();
        itemLevel.addProperty("minimum", 1);
        itemLevel.addProperty("maximum", 99);
        itemLevel.addProperty("source_level_offset_min", -2);
        itemLevel.addProperty("source_level_offset_max", 3);
        itemLevel.addProperty("fixed_source_level", 43);
        json.add("item_level", itemLevel);

        JsonArray rarities = new JsonArray();
        rarities.add(rarity("common", 80.0));
        rarities.add(rarity("rare", 20.0));
        json.add("rarity_weights", rarities);
        return json;
    }

    private static JsonObject candidate(Identifier itemId, double weight) {
        JsonObject candidate = new JsonObject();
        candidate.addProperty("item", itemId.toString());
        candidate.addProperty("weight", weight);
        return candidate;
    }

    private static JsonObject rarity(String rarity, double weight) {
        JsonObject json = new JsonObject();
        json.addProperty("rarity", rarity);
        json.addProperty("weight", weight);
        return json;
    }
}
