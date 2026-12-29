package dev.modulerpg.data.definition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class ItemDefinitionCatalogLoaderTest {
    private static final Identifier IRON_SWORD = Identifier.fromNamespaceAndPath("minecraft", "iron_sword");
    private static final Identifier DIAMOND_SWORD = Identifier.fromNamespaceAndPath("minecraft", "diamond_sword");

    @Test
    void loadsOneTypedDefinitionAndPreservesItsIndependentIdentity() {
        ItemDefinitionLoadResult result = load(Map.of(
                resource("weapons/iron_sword"),
                json(definition("modulerpg:weapons/iron_sword", "minecraft:iron_sword"))
        ), Set.of(IRON_SWORD));

        assertEquals(1, result.catalog().definitions().size());
        ItemRpgDefinition definition = result.catalog().definitions()
                .get(new RpgDefinitionId(Identifier.parse("modulerpg:weapons/iron_sword")));
        assertEquals(IRON_SWORD, definition.item().value());
        assertEquals(7.0, definition.profile().baseDamage());
        assertTrue(result.diagnostics().isEmpty());
    }

    @Test
    void multipleDefinitionsMayReferenceTheSameMinecraftItem() {
        ItemDefinitionLoadResult result = load(Map.of(
                resource("weapons/iron_sword"),
                json(definition("modulerpg:weapons/iron_sword", "minecraft:iron_sword")),
                resource("weapons/iron_sword_heavy"),
                json(definition("modulerpg:weapons/iron_sword_heavy", "minecraft:iron_sword"))
        ), Set.of(IRON_SWORD));

        assertEquals(2, result.catalog().definitions().size());
        assertTrue(result.diagnostics().isEmpty());
    }

    @Test
    void unknownItemReferenceRejectsOnlyItsDefinition() {
        ItemDefinitionLoadResult result = load(Map.of(
                resource("weapons/iron_sword"),
                json(definition("modulerpg:weapons/iron_sword", "minecraft:iron_sword")),
                resource("weapons/missing"),
                json(definition("modulerpg:weapons/missing", "missing_mod:weapon"))
        ), Set.of(IRON_SWORD));

        assertEquals(1, result.catalog().definitions().size());
        assertTrue(result.diagnostics().stream().anyMatch(d ->
                d.code() == ItemDefinitionResourceDiagnostic.Code.UNRESOLVED_ITEM_REFERENCE
                        && d.fieldPath().equals("item")));
    }

    @Test
    void resourceIdMustMatchDefinitionId() {
        ItemDefinitionLoadResult result = load(Map.of(
                resource("weapons/iron_sword"),
                json(definition("modulerpg:weapons/another_sword", "minecraft:iron_sword"))
        ), Set.of(IRON_SWORD));

        assertTrue(result.catalog().definitions().isEmpty());
        assertEquals(ItemDefinitionResourceDiagnostic.Code.RESOURCE_ID_MISMATCH,
                result.diagnostics().getFirst().code());
    }

    @Test
    void unknownRootAndProfileFieldsAreRejected() {
        ItemDefinitionLoadResult root = load(Map.of(
                resource("weapons/iron_sword"),
                json("""
                        {"id":"modulerpg:weapons/iron_sword","item":"minecraft:iron_sword",
                         "profile":{"base_damage":7.0,"attack_speed":1.6},"future":true}
                        """)
        ), Set.of(IRON_SWORD));
        ItemDefinitionLoadResult profile = load(Map.of(
                resource("weapons/iron_sword"),
                json("""
                        {"id":"modulerpg:weapons/iron_sword","item":"minecraft:iron_sword",
                         "profile":{"base_damage":7.0,"attack_speed":1.6,"future":1}}
                        """)
        ), Set.of(IRON_SWORD));

        assertTrue(root.catalog().definitions().isEmpty());
        assertTrue(profile.catalog().definitions().isEmpty());
        assertEquals(ItemDefinitionResourceDiagnostic.Code.UNKNOWN_FIELD, root.diagnostics().getFirst().code());
        assertEquals(ItemDefinitionResourceDiagnostic.Code.UNKNOWN_FIELD, profile.diagnostics().getFirst().code());
    }

    @Test
    void malformedShapeAndInvalidProfileValuesAreRejected() {
        ItemDefinitionLoadResult wrongShape = load(Map.of(
                resource("weapons/iron_sword"), json("[]")
        ), Set.of(IRON_SWORD));
        ItemDefinitionLoadResult badValue = load(Map.of(
                resource("weapons/iron_sword"),
                json("""
                        {"id":"modulerpg:weapons/iron_sword","item":"minecraft:iron_sword",
                         "profile":{"base_damage":-1.0,"attack_speed":1.6}}
                        """)
        ), Set.of(IRON_SWORD));

        assertTrue(wrongShape.catalog().definitions().isEmpty());
        assertTrue(badValue.catalog().definitions().isEmpty());
        assertEquals(ItemDefinitionResourceDiagnostic.Code.INVALID_SHAPE,
                wrongShape.diagnostics().getFirst().code());
        assertEquals(ItemDefinitionResourceDiagnostic.Code.INVALID_SHAPE,
                badValue.diagnostics().getFirst().code());
    }

    @Test
    void emptyResourceSetPublishesAnEmptyCatalog() {
        ItemDefinitionLoadResult result = load(Map.of(), Set.of(IRON_SWORD, DIAMOND_SWORD));

        assertTrue(result.catalog().definitions().isEmpty());
        assertTrue(result.diagnostics().isEmpty());
    }

    @Test
    void diagnosticsAreDeterministicAndImmutable() {
        ItemDefinitionLoadResult result = load(Map.of(
                resource("weapons/missing"),
                json(definition("modulerpg:weapons/missing", "missing_mod:weapon")),
                resource("weapons/iron_sword"),
                json(definition("modulerpg:weapons/iron_sword", "minecraft:iron_sword"))
        ), Set.of(IRON_SWORD));

        assertEquals(List.of("modulerpg:item_definitions/weapons/missing.json"),
                result.diagnostics().stream().map(d -> d.resourceId().toString()).toList());
        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class,
                () -> result.diagnostics().clear());
    }

    private static ItemDefinitionLoadResult load(
            Map<Identifier, JsonElement> resources,
            Set<Identifier> itemIds
    ) {
        return ItemDefinitionCatalogLoader.load(resources, List.of(), itemIds);
    }

    private static Identifier resource(String path) {
        return Identifier.fromNamespaceAndPath("modulerpg", "item_definitions/" + path + ".json");
    }

    private static JsonElement json(String value) {
        return JsonParser.parseString(value);
    }

    private static String definition(String id, String item) {
        return """
                {"id":"%s","item":"%s","profile":{"base_damage":7.0,"attack_speed":1.6}}
                """.formatted(id, item);
    }
}
