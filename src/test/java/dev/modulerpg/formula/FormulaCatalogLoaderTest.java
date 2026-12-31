package dev.modulerpg.formula;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class FormulaCatalogLoaderTest {
    private static final FormulaValueType DAMAGE = FormulaValueType.DAMAGE;
    private static final Identifier BASE_DAMAGE = id("inputs/base_damage");

    @Test
    void loadsAConstantFormulaIntoAnImmutableCompiledCatalog() {
        FormulaCatalogLoadResult result = load(Map.of(
                resource("weapon/base_damage"),
                json("""
                        {
                          "id": "modulerpg:weapon/base_damage",
                          "output_type": "damage",
                          "root": "modulerpg:root",
                          "nodes": [
                            {
                              "id": "modulerpg:root",
                              "type": "constant",
                              "value": {"value_type": "damage", "value": 7.0}
                            }
                          ]
                        }
                        """)
        ), Map.of());

        assertEquals(1, result.formulas().size());
        assertTrue(result.diagnostics().isEmpty());
        assertEquals(DAMAGE, result.formulas().get(id("weapon/base_damage")).outputType());
        assertThrows(UnsupportedOperationException.class, () -> result.formulas().clear());
    }

    @Test
    void compilesInputReferencesAgainstTheInjectedTypedSchema() {
        FormulaCatalogLoadResult result = load(Map.of(
                resource("weapon/input_damage"),
                json("""
                        {
                          "id": "modulerpg:weapon/input_damage",
                          "output_type": "damage",
                          "root": "modulerpg:base",
                          "nodes": [
                            {
                              "id": "modulerpg:base",
                              "type": "input",
                              "input": "modulerpg:inputs/base_damage",
                              "input_type": "damage"
                            }
                          ]
                        }
                        """)
        ), Map.of(BASE_DAMAGE, DAMAGE));

        assertEquals(1, result.formulas().size());
        assertTrue(result.diagnostics().isEmpty());
        assertEquals(DAMAGE, result.formulas().get(id("weapon/input_damage"))
                .inputTypes().get(BASE_DAMAGE));
    }

    @Test
    void invalidFormulaDoesNotPreventValidSiblingFromLoading() {
        FormulaCatalogLoadResult result = load(Map.of(
                resource("weapon/valid"),
                json(constantFormula("modulerpg:weapon/valid", 9.0)),
                resource("weapon/invalid"),
                json("""
                        {
                          "id": "modulerpg:weapon/invalid",
                          "output_type": "damage",
                          "root": "modulerpg:root",
                          "nodes": [
                            {
                              "id": "modulerpg:root",
                              "type": "input",
                              "input": "modulerpg:inputs/not_registered",
                              "input_type": "damage"
                            }
                          ]
                        }
                        """)
        ), Map.of());

        assertEquals(1, result.formulas().size());
        assertTrue(result.formulas().containsKey(id("weapon/valid")));
        assertFalse(result.formulas().containsKey(id("weapon/invalid")));
        assertTrue(result.diagnostics().stream().anyMatch(diagnostic ->
                diagnostic.code() == FormulaResourceDiagnostic.Code.COMPILATION_FAILED
                        && diagnostic.detail().contains(FormulaDiagnosticCode.UNKNOWN_INPUT.name())));
    }

    @Test
    void resourcePathMustMatchFormulaId() {
        FormulaCatalogLoadResult result = load(Map.of(
                resource("weapon/one"),
                json(constantFormula("modulerpg:weapon/other", 5.0))
        ), Map.of());

        assertTrue(result.formulas().isEmpty());
        assertEquals(FormulaResourceDiagnostic.Code.RESOURCE_ID_MISMATCH,
                result.diagnostics().getFirst().code());
    }

    @Test
    void unknownRootAndNodeFieldsAreRejected() {
        FormulaCatalogLoadResult unknownRoot = load(Map.of(
                resource("weapon/root_field"),
                json("""
                        {
                          "id": "modulerpg:weapon/root_field",
                          "output_type": "damage",
                          "root": "modulerpg:root",
                          "nodes": [],
                          "future": true
                        }
                        """)
        ), Map.of());
        FormulaCatalogLoadResult unknownNode = load(Map.of(
                resource("weapon/node_field"),
                json("""
                        {
                          "id": "modulerpg:weapon/node_field",
                          "output_type": "damage",
                          "root": "modulerpg:root",
                          "nodes": [
                            {
                              "id": "modulerpg:root",
                              "type": "constant",
                              "value": {"value_type": "damage", "value": 1.0},
                              "future": true
                            }
                          ]
                        }
                        """)
        ), Map.of());

        assertEquals(FormulaResourceDiagnostic.Code.UNKNOWN_FIELD, unknownRoot.diagnostics().getFirst().code());
        assertEquals(FormulaResourceDiagnostic.Code.UNKNOWN_FIELD, unknownNode.diagnostics().getFirst().code());
    }

    @Test
    void malformedShapesAreRejectedBeforeCompilation() {
        FormulaCatalogLoadResult wrongRoot = load(Map.of(
                resource("weapon/wrong_root"),
                json("[]")
        ), Map.of());
        FormulaCatalogLoadResult wrongNode = load(Map.of(
                resource("weapon/wrong_node"),
                json("""
                        {
                          "id": "modulerpg:weapon/wrong_node",
                          "output_type": "damage",
                          "root": "modulerpg:root",
                          "nodes": [{"id": "modulerpg:root", "type": "unknown"}]
                        }
                        """)
        ), Map.of());

        assertEquals(FormulaResourceDiagnostic.Code.INVALID_SHAPE, wrongRoot.diagnostics().getFirst().code());
        assertEquals(FormulaResourceDiagnostic.Code.INVALID_SHAPE, wrongNode.diagnostics().getFirst().code());
    }

    @Test
    void duplicateFormulaIdsRejectEveryConflictingResource() {
        FormulaCatalogLoadResult result = load(Map.of(
                resource("weapon/one"),
                json(constantFormula("modulerpg:weapon/shared", 1.0)),
                resource("weapon/two"),
                json(constantFormula("modulerpg:weapon/shared", 2.0))
        ), Map.of());

        assertTrue(result.formulas().isEmpty());
        assertEquals(2, result.diagnostics().stream()
                .filter(diagnostic -> diagnostic.code()
                        == FormulaResourceDiagnostic.Code.DUPLICATE_FORMULA_ID)
                .count());
    }

    @Test
    void unknownFieldsInsideConstantValueAreRejected() {
        FormulaCatalogLoadResult result = load(Map.of(
                resource("weapon/nested_field"),
                json("""
                        {
                          "id": "modulerpg:weapon/nested_field",
                          "output_type": "damage",
                          "root": "modulerpg:root",
                          "nodes": [
                            {
                              "id": "modulerpg:root",
                              "type": "constant",
                              "value": {"value_type": "damage", "value": 1.0, "future": true}
                            }
                          ]
                        }
                        """)
        ), Map.of());

        assertTrue(result.formulas().isEmpty());
        assertEquals(FormulaResourceDiagnostic.Code.UNKNOWN_FIELD, result.diagnostics().getFirst().code());
        assertEquals("nodes[0].value", result.diagnostics().getFirst().path());
    }

    @Test
    void emptyResourceSetProducesAnEmptySuccessfulCatalog() {
        FormulaCatalogLoadResult result = load(Map.of(), Map.of());

        assertTrue(result.formulas().isEmpty());
        assertTrue(result.diagnostics().isEmpty());
    }

    @Test
    void diagnosticsAreSortedDeterministically() {
        FormulaCatalogLoadResult result = load(Map.of(
                resource("weapon/z_invalid"),
                json("[]"),
                resource("weapon/a_invalid"),
                json("[]")
        ), Map.of());

        assertEquals(List.of(
                "modulerpg:formulas/weapon/a_invalid.json",
                "modulerpg:formulas/weapon/z_invalid.json"
        ), result.diagnostics().stream()
                .map(diagnostic -> diagnostic.resourceId().toString())
                .toList());
        assertThrows(UnsupportedOperationException.class, () -> result.diagnostics().clear());
    }

    private static FormulaCatalogLoadResult load(
            Map<Identifier, JsonElement> resources,
            Map<Identifier, FormulaValueType> schema
    ) {
        return FormulaCatalogLoader.load(resources, List.of(), schema);
    }

    private static Identifier resource(String path) {
        return Identifier.fromNamespaceAndPath("modulerpg", "formulas/" + path + ".json");
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("modulerpg", path);
    }

    private static JsonElement json(String value) {
        return JsonParser.parseString(value);
    }

    private static String constantFormula(String formulaId, double value) {
        return """
                {
                  "id": "%s",
                  "output_type": "damage",
                  "root": "modulerpg:root",
                  "nodes": [
                    {
                      "id": "modulerpg:root",
                      "type": "constant",
                      "value": {"value_type": "damage", "value": %s}
                    }
                  ]
                }
                """.formatted(formulaId, value);
    }
}
