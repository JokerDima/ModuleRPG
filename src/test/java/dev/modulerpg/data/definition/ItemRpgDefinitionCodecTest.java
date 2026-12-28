package dev.modulerpg.data.definition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import dev.modulerpg.data.profile.ItemRpgProfile;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class ItemRpgDefinitionCodecTest {
    @Test
    void validDefinitionDecodesAndRoundTrips() {
        JsonObject input = definitionJson();

        ItemRpgDefinition decoded = ItemRpgDefinition.CODEC.parse(JsonOps.INSTANCE, input)
                .result()
                .orElseThrow();

        assertEquals(new RpgDefinitionId(id("example:weapons/long_sword")), decoded.id());
        assertEquals(new RegistryObjectId(id("minecraft:diamond_sword")), decoded.item());
        assertEquals(new ItemRpgProfile(7.0, 1.6), decoded.profile());

        JsonObject encoded = ItemRpgDefinition.CODEC.encodeStart(JsonOps.INSTANCE, decoded)
                .result()
                .orElseThrow()
                .getAsJsonObject();

        assertEquals(input, encoded);
    }

    @Test
    void allDefinitionFieldsAreRequired() {
        JsonObject missingId = definitionJson();
        missingId.remove("id");

        JsonObject missingItem = definitionJson();
        missingItem.remove("item");

        JsonObject missingProfile = definitionJson();
        missingProfile.remove("profile");

        assertDecodeFails(missingId);
        assertDecodeFails(missingItem);
        assertDecodeFails(missingProfile);
    }

    @Test
    void invalidNestedProfileIsRejected() {
        JsonObject input = definitionJson();
        input.getAsJsonObject("profile").addProperty("attack_speed", 0.0);

        assertDecodeFails(input);
    }

    private static void assertDecodeFails(JsonObject input) {
        assertTrue(ItemRpgDefinition.CODEC.parse(JsonOps.INSTANCE, input).error().isPresent());
    }

    private static JsonObject definitionJson() {
        JsonObject root = new JsonObject();
        root.addProperty("id", "example:weapons/long_sword");
        root.addProperty("item", "minecraft:diamond_sword");

        JsonObject profile = new JsonObject();
        profile.addProperty("base_damage", 7.0);
        profile.addProperty("attack_speed", 1.6);
        root.add("profile", profile);
        return root;
    }

    private static Identifier id(String value) {
        return Identifier.parse(value);
    }
}
