package dev.modulerpg.data.archetype;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.List;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class ItemRpgItemArchetypeCodecTest {
    @Test
    void validMultiRoleArchetypeDecodesAndRoundTrips() {
        JsonObject input = archetypeJson(
                "modulerpg:axe",
                List.of("melee_weapon", "tool"),
                List.of("melee_attack", "mining", "shield_disruption")
        );

        ItemRpgItemArchetype decoded = ItemRpgItemArchetype.CODEC.parse(JsonOps.INSTANCE, input)
                .result()
                .orElseThrow();

        assertEquals(Identifier.parse("modulerpg:axe"), decoded.family());
        assertEquals(
                List.of(ItemRpgItemRole.MELEE_WEAPON, ItemRpgItemRole.TOOL),
                decoded.roles()
        );
        assertTrue(decoded.hasRole(ItemRpgItemRole.MELEE_WEAPON));
        assertTrue(decoded.hasRole(ItemRpgItemRole.TOOL));
        assertTrue(decoded.hasCapability(ItemRpgItemCapability.SHIELD_DISRUPTION));

        JsonObject encoded = ItemRpgItemArchetype.CODEC.encodeStart(JsonOps.INSTANCE, decoded)
                .result()
                .orElseThrow()
                .getAsJsonObject();
        assertEquals(input, encoded);
    }

    @Test
    void capabilitiesAreOptional() {
        JsonObject input = archetypeJson("modulerpg:utility", List.of("utility"), List.of());
        input.remove("capabilities");

        ItemRpgItemArchetype decoded = ItemRpgItemArchetype.CODEC.parse(JsonOps.INSTANCE, input)
                .result()
                .orElseThrow();

        assertTrue(decoded.capabilities().isEmpty());
    }

    @Test
    void emptyRolesAreRejected() {
        assertDecodeFails(archetypeJson("modulerpg:invalid", List.of(), List.of()));
    }

    @Test
    void duplicateRolesAndCapabilitiesAreRejected() {
        assertDecodeFails(archetypeJson(
                "modulerpg:duplicate_role",
                List.of("tool", "tool"),
                List.of()
        ));
        assertDecodeFails(archetypeJson(
                "modulerpg:duplicate_capability",
                List.of("tool"),
                List.of("mining", "mining")
        ));
    }

    @Test
    void unknownRoleAndCapabilityAreRejected() {
        assertDecodeFails(archetypeJson(
                "modulerpg:unknown_role",
                List.of("weapon_like"),
                List.of()
        ));
        assertDecodeFails(archetypeJson(
                "modulerpg:unknown_capability",
                List.of("tool"),
                List.of("teleport")
        ));
    }

    @Test
    void directConstructionEnforcesTheSameInvariants() {
        assertThrows(IllegalArgumentException.class, () -> new ItemRpgItemArchetype(
                Identifier.parse("modulerpg:empty"),
                List.of(),
                List.of()
        ));
        assertThrows(IllegalArgumentException.class, () -> new ItemRpgItemArchetype(
                Identifier.parse("modulerpg:duplicate"),
                List.of(ItemRpgItemRole.TOOL, ItemRpgItemRole.TOOL),
                List.of()
        ));
    }

    private static void assertDecodeFails(JsonObject input) {
        assertTrue(ItemRpgItemArchetype.CODEC.parse(JsonOps.INSTANCE, input).error().isPresent());
    }

    private static JsonObject archetypeJson(
            String family,
            List<String> roles,
            List<String> capabilities
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("family", family);

        JsonArray roleArray = new JsonArray();
        roles.forEach(roleArray::add);
        root.add("roles", roleArray);

        JsonArray capabilityArray = new JsonArray();
        capabilities.forEach(capabilityArray::add);
        if (!capabilities.isEmpty()) {
            root.add("capabilities", capabilityArray);
        }
        return root;
    }
}
