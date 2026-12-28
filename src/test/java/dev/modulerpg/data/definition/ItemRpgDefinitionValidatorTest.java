package dev.modulerpg.data.definition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.modulerpg.data.profile.ItemRpgProfile;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class ItemRpgDefinitionValidatorTest {
    private static final RegistryObjectId DIAMOND_SWORD = registryId("minecraft:diamond_sword");
    private static final RegistryObjectId IRON_SWORD = registryId("minecraft:iron_sword");

    @Test
    void validDefinitionsProduceNoDiagnostics() {
        ValidationResult result = ItemRpgDefinitionValidator.validate(
                List.of(definition("example:weapons/diamond", DIAMOND_SWORD),
                        definition("example:weapons/iron", IRON_SWORD)),
                Set.of(DIAMOND_SWORD, IRON_SWORD)::contains
        );

        assertTrue(result.isValid());
        assertFalse(result.hasErrors());
        assertTrue(result.diagnostics().isEmpty());
    }

    @Test
    void duplicateDefinitionIdsProduceOneStableErrorPerDuplicateId() {
        ValidationResult result = ItemRpgDefinitionValidator.validate(
                List.of(definition("example:weapons/shared", DIAMOND_SWORD),
                        definition("example:weapons/shared", IRON_SWORD)),
                ignored -> true
        );

        assertFalse(result.isValid());
        assertEquals(1, result.diagnostics().size());
        RpgDiagnostic diagnostic = result.diagnostics().getFirst();
        assertEquals(DiagnosticCode.DUPLICATE_DEFINITION_ID, diagnostic.code());
        assertEquals("definition.duplicate_id", diagnostic.code().code());
        assertEquals(DiagnosticSeverity.ERROR, diagnostic.severity());
        assertEquals("id", diagnostic.fieldPath());
    }

    @Test
    void unresolvedRegistryReferencesProduceStableErrors() {
        ValidationResult result = ItemRpgDefinitionValidator.validate(
                List.of(definition("example:weapons/unknown", registryId("missing_mod:weapon"))),
                ignored -> false
        );

        assertFalse(result.isValid());
        RpgDiagnostic diagnostic = result.diagnostics().getFirst();
        assertEquals(DiagnosticCode.UNRESOLVED_ITEM_REFERENCE, diagnostic.code());
        assertEquals("definition.unresolved_item_reference", diagnostic.code().code());
        assertEquals(DiagnosticSeverity.ERROR, diagnostic.severity());
        assertEquals("item", diagnostic.fieldPath());
    }

    @Test
    void diagnosticsHaveDeterministicOrdering() {
        ItemRpgDefinition unresolvedZ = definition("example:z_weapon", registryId("missing:z"));
        ItemRpgDefinition unresolvedA = definition("example:a_weapon", registryId("missing:a"));

        ValidationResult result = ItemRpgDefinitionValidator.validate(
                List.of(unresolvedZ, unresolvedA),
                ignored -> false
        );

        assertEquals(List.of(unresolvedA.id(), unresolvedZ.id()),
                result.diagnostics().stream().map(RpgDiagnostic::definitionId).toList());
    }

    @Test
    void validationResultDefensivelyCopiesDiagnostics() {
        var mutable = new java.util.ArrayList<RpgDiagnostic>();
        ValidationResult result = new ValidationResult(mutable);
        mutable.add(new RpgDiagnostic(DiagnosticCode.DUPLICATE_DEFINITION_ID,
                DiagnosticSeverity.ERROR, definition("example:a", DIAMOND_SWORD).id(), "id"));

        assertTrue(result.diagnostics().isEmpty());
        assertTrue(result.isValid());
    }

    private static ItemRpgDefinition definition(String id, RegistryObjectId item) {
        return new ItemRpgDefinition(
                new RpgDefinitionId(Identifier.parse(id)),
                item,
                new ItemRpgProfile(7.0, 1.6)
        );
    }

    private static RegistryObjectId registryId(String id) {
        return new RegistryObjectId(Identifier.parse(id));
    }
}
