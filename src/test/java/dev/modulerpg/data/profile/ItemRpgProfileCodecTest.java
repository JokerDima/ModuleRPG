package dev.modulerpg.data.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

class ItemRpgProfileCodecTest {
    @Test
    void validProfileDecodesAndRoundTrips() {
        JsonObject input = profileJson(7.0, 1.6);

        ItemRpgProfile decoded = ItemRpgProfile.CODEC.parse(JsonOps.INSTANCE, input)
                .result()
                .orElseThrow();

        assertEquals(7.0, decoded.baseDamage(), 0.0);
        assertEquals(1.6, decoded.attackSpeed(), 0.0);

        JsonObject encoded = ItemRpgProfile.CODEC.encodeStart(JsonOps.INSTANCE, decoded)
                .result()
                .orElseThrow()
                .getAsJsonObject();

        assertEquals(input, encoded);
    }

    @Test
    void bothProfileFieldsAreRequired() {
        JsonObject missingBaseDamage = new JsonObject();
        missingBaseDamage.addProperty("attack_speed", 1.6);

        JsonObject missingAttackSpeed = new JsonObject();
        missingAttackSpeed.addProperty("base_damage", 7.0);

        assertDecodeFails(missingBaseDamage);
        assertDecodeFails(missingAttackSpeed);
    }

    @Test
    void fieldsRejectNonNumericValues() {
        JsonObject invalidBaseDamage = profileJson(7.0, 1.6);
        invalidBaseDamage.addProperty("base_damage", "seven");

        JsonObject invalidAttackSpeed = profileJson(7.0, 1.6);
        invalidAttackSpeed.addProperty("attack_speed", "fast");

        assertDecodeFails(invalidBaseDamage);
        assertDecodeFails(invalidAttackSpeed);
    }

    @Test
    void baseDamageMustBeFiniteAndNonNegative() {
        assertBaseDamageRejected(-0.001);
        assertBaseDamageRejected(Double.NaN);
        assertBaseDamageRejected(Double.POSITIVE_INFINITY);
        assertBaseDamageRejected(Double.NEGATIVE_INFINITY);
    }

    @Test
    void zeroBaseDamageIsAllowed() {
        ItemRpgProfile decoded = ItemRpgProfile.CODEC.parse(
                JsonOps.INSTANCE,
                profileJson(0.0, 1.6)
        ).result().orElseThrow();

        assertEquals(0.0, decoded.baseDamage(), 0.0);
    }

    @Test
    void attackSpeedMustBeFiniteAndPositive() {
        assertAttackSpeedRejected(0.0);
        assertAttackSpeedRejected(-0.001);
        assertAttackSpeedRejected(Double.NaN);
        assertAttackSpeedRejected(Double.POSITIVE_INFINITY);
        assertAttackSpeedRejected(Double.NEGATIVE_INFINITY);
    }

    @Test
    void directConstructionEnforcesTheSameValueInvariantsAsCodec() {
        assertThrows(IllegalArgumentException.class, () -> new ItemRpgProfile(-1.0, 1.6));
        assertThrows(IllegalArgumentException.class, () -> new ItemRpgProfile(7.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new ItemRpgProfile(Double.NaN, 1.6));
        assertThrows(IllegalArgumentException.class, () -> new ItemRpgProfile(7.0, Double.POSITIVE_INFINITY));
    }

    private static void assertBaseDamageRejected(double value) {
        JsonObject input = profileJson(7.0, 1.6);
        input.add("base_damage", new JsonPrimitive(value));
        assertDecodeFails(input);
    }

    private static void assertAttackSpeedRejected(double value) {
        JsonObject input = profileJson(7.0, 1.6);
        input.add("attack_speed", new JsonPrimitive(value));
        assertDecodeFails(input);
    }

    private static void assertDecodeFails(JsonObject input) {
        assertTrue(
                ItemRpgProfile.CODEC.parse(JsonOps.INSTANCE, input).error().isPresent(),
                () -> "Expected profile decode to fail for: " + input
        );
    }

    private static JsonObject profileJson(double baseDamage, double attackSpeed) {
        JsonObject json = new JsonObject();
        json.addProperty("base_damage", baseDamage);
        json.addProperty("attack_speed", attackSpeed);
        return json;
    }
}
