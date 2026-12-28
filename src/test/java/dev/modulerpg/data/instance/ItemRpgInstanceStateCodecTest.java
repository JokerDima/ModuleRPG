package dev.modulerpg.data.instance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

class ItemRpgInstanceStateCodecTest {
    @Test
    void validStateDecodesAndRoundTrips() {
        JsonObject input = stateJson(1, 7);

        ItemRpgInstanceState decoded = ItemRpgInstanceState.CODEC.parse(JsonOps.INSTANCE, input)
                .result()
                .orElseThrow();

        assertEquals(1, decoded.schemaVersion());
        assertEquals(7, decoded.itemLevel());

        JsonObject encoded = ItemRpgInstanceState.CODEC.encodeStart(JsonOps.INSTANCE, decoded)
                .result()
                .orElseThrow()
                .getAsJsonObject();

        assertEquals(input, encoded);
    }

    @Test
    void requiredFieldsCannotBeOmitted() {
        JsonObject missingVersion = new JsonObject();
        missingVersion.addProperty("item_level", 7);

        JsonObject missingLevel = new JsonObject();
        missingLevel.addProperty("schema_version", 1);

        assertDecodeFails(missingVersion);
        assertDecodeFails(missingLevel);
    }

    @Test
    void unsupportedSchemaVersionsAreRejected() {
        assertDecodeFails(stateJson(0, 7));
        assertDecodeFails(stateJson(2, 7));
    }

    @Test
    void maximumIntegerItemLevelIsAccepted() {
        ItemRpgInstanceState decoded = ItemRpgInstanceState.CODEC.parse(
                JsonOps.INSTANCE,
                stateJson(1, Integer.MAX_VALUE)
        ).result().orElseThrow();

        assertEquals(Integer.MAX_VALUE, decoded.itemLevel());
    }

    @Test
    void integralNumericValuesAreAcceptedAndEncodedAsIntegers() {
        JsonObject input = new JsonObject();
        input.addProperty("schema_version", 1.0);
        input.addProperty("item_level", 7.0);

        ItemRpgInstanceState decoded = ItemRpgInstanceState.CODEC.parse(JsonOps.INSTANCE, input)
                .result()
                .orElseThrow();

        assertEquals(7, decoded.itemLevel());

        JsonObject encoded = ItemRpgInstanceState.CODEC.encodeStart(JsonOps.INSTANCE, decoded)
                .result()
                .orElseThrow()
                .getAsJsonObject();

        assertTrue(encoded.get("schema_version").getAsJsonPrimitive().isNumber());
        assertEquals("1", encoded.get("schema_version").getAsJsonPrimitive().getAsString());
        assertEquals("7", encoded.get("item_level").getAsJsonPrimitive().getAsString());
    }

    @Test
    void wrongFieldTypesAndFractionalValuesAreRejected() {
        JsonObject wrongVersionType = new JsonObject();
        wrongVersionType.addProperty("schema_version", "1");
        wrongVersionType.addProperty("item_level", 7);

        JsonObject wrongLevelType = new JsonObject();
        wrongLevelType.addProperty("schema_version", 1);
        wrongLevelType.addProperty("item_level", "7");

        JsonObject fractionalLevel = new JsonObject();
        fractionalLevel.addProperty("schema_version", 1);
        fractionalLevel.addProperty("item_level", 7.5);

        JsonObject fractionalVersion = new JsonObject();
        fractionalVersion.addProperty("schema_version", 1.5);
        fractionalVersion.addProperty("item_level", 7);

        assertDecodeFails(wrongVersionType);
        assertDecodeFails(wrongLevelType);
        assertDecodeFails(fractionalLevel);
        assertDecodeFails(fractionalVersion);
    }

    @Test
    void itemLevelMustBePositive() {
        assertDecodeFails(stateJson(1, 0));
        assertDecodeFails(stateJson(1, -1));
    }

    @Test
    void directConstructionEnforcesTheCodecInvariants() {
        assertThrows(IllegalArgumentException.class, () -> new ItemRpgInstanceState(2, 7));
        assertThrows(IllegalArgumentException.class, () -> new ItemRpgInstanceState(1, 0));
    }

    private static void assertDecodeFails(JsonObject input) {
        assertTrue(
                ItemRpgInstanceState.CODEC.parse(JsonOps.INSTANCE, input).error().isPresent(),
                () -> "Expected item instance state decode to fail for: " + input
        );
    }

    private static JsonObject stateJson(int schemaVersion, int itemLevel) {
        JsonObject json = new JsonObject();
        json.addProperty("schema_version", schemaVersion);
        json.addProperty("item_level", itemLevel);
        return json;
    }
}
