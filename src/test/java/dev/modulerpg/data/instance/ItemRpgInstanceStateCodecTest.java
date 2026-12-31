package dev.modulerpg.data.instance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

class ItemRpgInstanceStateCodecTest {
    @Test
    void currentStateDecodesAndRoundTripsRarity() {
        JsonObject input = stateJson(2, 7, "rare");

        ItemRpgInstanceState decoded = ItemRpgInstanceState.CODEC.parse(JsonOps.INSTANCE, input)
                .result()
                .orElseThrow();

        assertEquals(2, decoded.schemaVersion());
        assertEquals(7, decoded.itemLevel());
        assertEquals(ItemRpgOrdinaryRarity.RARE, decoded.ordinaryRarity());

        JsonObject encoded = ItemRpgInstanceState.CODEC.encodeStart(JsonOps.INSTANCE, decoded)
                .result()
                .orElseThrow()
                .getAsJsonObject();

        assertEquals(input, encoded);
    }

    @Test
    void legacySchemaMigratesLevelAndDefaultsRarityToCommon() {
        JsonObject input = stateJson(1, 43, null);

        ItemRpgInstanceState decoded = ItemRpgInstanceState.CODEC.parse(JsonOps.INSTANCE, input)
                .result()
                .orElseThrow();

        assertEquals(ItemRpgInstanceState.CURRENT_SCHEMA_VERSION, decoded.schemaVersion());
        assertEquals(43, decoded.itemLevel());
        assertEquals(ItemRpgOrdinaryRarity.COMMON, decoded.ordinaryRarity());

        JsonObject encoded = ItemRpgInstanceState.CODEC.encodeStart(JsonOps.INSTANCE, decoded)
                .result()
                .orElseThrow()
                .getAsJsonObject();
        assertEquals(2, encoded.get("schema_version").getAsInt());
        assertEquals("common", encoded.get("ordinary_rarity").getAsString());
    }

    @Test
    void requiredFieldsCannotBeOmitted() {
        JsonObject missingVersion = new JsonObject();
        missingVersion.addProperty("item_level", 7);
        JsonObject missingLevel = new JsonObject();
        missingLevel.addProperty("schema_version", 2);
        JsonObject missingCurrentRarity = stateJson(2, 7, null);

        assertDecodeFails(missingVersion);
        assertDecodeFails(missingLevel);
        assertDecodeFails(missingCurrentRarity);
    }

    @Test
    void unsupportedSchemaVersionsAndInvalidRarityAreRejected() {
        assertDecodeFails(stateJson(0, 7, null));
        assertDecodeFails(stateJson(3, 7, "common"));
        assertDecodeFails(stateJson(2, 7, "transcendent"));
        assertDecodeFails(stateJson(1, 7, "rare"));
    }

    @Test
    void maximumIntegerItemLevelIsAccepted() {
        ItemRpgInstanceState decoded = ItemRpgInstanceState.CODEC.parse(
                JsonOps.INSTANCE,
                stateJson(2, Integer.MAX_VALUE, "common")
        ).result().orElseThrow();

        assertEquals(Integer.MAX_VALUE, decoded.itemLevel());
    }

    @Test
    void integralNumericValuesAreAcceptedAndEncodedAsIntegers() {
        JsonObject input = stateJson(2, 7, "common");
        input.addProperty("schema_version", 2.0);
        input.addProperty("item_level", 7.0);

        ItemRpgInstanceState decoded = ItemRpgInstanceState.CODEC.parse(JsonOps.INSTANCE, input)
                .result()
                .orElseThrow();

        JsonObject encoded = ItemRpgInstanceState.CODEC.encodeStart(JsonOps.INSTANCE, decoded)
                .result()
                .orElseThrow()
                .getAsJsonObject();

        assertEquals("2", encoded.get("schema_version").getAsJsonPrimitive().getAsString());
        assertEquals("7", encoded.get("item_level").getAsJsonPrimitive().getAsString());
    }

    @Test
    void wrongFieldTypesAndFractionalValuesAreRejected() {
        JsonObject wrongVersionType = stateJson(2, 7, "common");
        wrongVersionType.addProperty("schema_version", "2");
        JsonObject wrongLevelType = stateJson(2, 7, "common");
        wrongLevelType.addProperty("item_level", "7");
        JsonObject fractionalLevel = stateJson(2, 7, "common");
        fractionalLevel.addProperty("item_level", 7.5);
        JsonObject fractionalVersion = stateJson(2, 7, "common");
        fractionalVersion.addProperty("schema_version", 2.5);

        assertDecodeFails(wrongVersionType);
        assertDecodeFails(wrongLevelType);
        assertDecodeFails(fractionalLevel);
        assertDecodeFails(fractionalVersion);
    }

    @Test
    void itemLevelMustBePositive() {
        assertDecodeFails(stateJson(1, 0, null));
        assertDecodeFails(stateJson(2, -1, "common"));
    }

    @Test
    void directConstructionEnforcesTheCodecInvariants() {
        assertThrows(IllegalArgumentException.class,
                () -> new ItemRpgInstanceState(1, 7, ItemRpgOrdinaryRarity.COMMON));
        assertThrows(IllegalArgumentException.class,
                () -> new ItemRpgInstanceState(2, 0, ItemRpgOrdinaryRarity.COMMON));
        assertThrows(IllegalArgumentException.class,
                () -> new ItemRpgInstanceState(2, 7, null));
    }

    @Test
    void craftedBaselineIsLevelOneCommon() {
        assertEquals(ItemRpgInstanceState.atLevel(1, ItemRpgOrdinaryRarity.COMMON),
                ItemRpgInstanceState.craftedBaseline());
    }

    private static void assertDecodeFails(JsonObject input) {
        assertTrue(
                ItemRpgInstanceState.CODEC.parse(JsonOps.INSTANCE, input).error().isPresent(),
                () -> "Expected item instance state decode to fail for: " + input
        );
    }

    private static JsonObject stateJson(int schemaVersion, int itemLevel, String rarity) {
        JsonObject json = new JsonObject();
        json.addProperty("schema_version", schemaVersion);
        json.addProperty("item_level", itemLevel);
        if (rarity != null) {
            json.addProperty("ordinary_rarity", rarity);
        }
        return json;
    }
}
