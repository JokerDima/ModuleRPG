package dev.modulerpg.formula;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class FormulaEngineTest {
    private static final FormulaValueType DAMAGE = FormulaValueType.DAMAGE;

    @Test
    void evaluatesNestedStagesAndProducesDeterministicExplainTrace() {
        FormulaDefinition formula = definition(
                "weapon/final_damage",
                DAMAGE,
                "final",
                List.of(
                        FormulaNode.input(id("base_node"), id("base_damage"), DAMAGE),
                        FormulaNode.constant(id("more"), new FormulaValue(FormulaValueType.MULTIPLIER, 1.5)),
                        FormulaNode.operation(id("scaled"), FormulaOperation.MULTIPLY_BY_MULTIPLIER,
                                List.of(id("base_node"), id("more"))),
                        FormulaNode.stage(id("scaled_stage"), id("stage/scaled"), id("scaled")),
                        FormulaNode.constant(id("flat"), new FormulaValue(DAMAGE, 2.0)),
                        FormulaNode.operation(id("final"), FormulaOperation.ADD,
                                List.of(id("scaled_stage"), id("flat")))
                )
        );

        CompiledFormula compiled = compile(formula, Map.of(id("base_damage"), DAMAGE));
        Map<Identifier, FormulaValue> inputs = Map.of(
                id("base_damage"), new FormulaValue(DAMAGE, 10.0)
        );

        FormulaEvaluationResult.Success first = assertInstanceOf(
                FormulaEvaluationResult.Success.class,
                FormulaEngine.evaluate(compiled, inputs)
        );
        FormulaEvaluationResult.Success second = assertInstanceOf(
                FormulaEvaluationResult.Success.class,
                FormulaEngine.evaluate(compiled, inputs)
        );

        assertEquals(DAMAGE, first.value().type());
        assertEquals(17.0, first.value().amount(), 1.0e-12);
        assertEquals(first.trace(), second.trace());
        assertEquals(6, first.trace().size());
        assertEquals("stage:modulerpg:stage/scaled",
                first.trace().get(3).operation());
    }

    @Test
    void percentPointsAndMultipliersHaveDifferentOperations() {
        FormulaDefinition formula = definition(
                "weapon/increased_damage",
                DAMAGE,
                "total",
                List.of(
                        FormulaNode.input(id("base"), id("base_damage"), DAMAGE),
                        FormulaNode.constant(id("percent"), new FormulaValue(FormulaValueType.PERCENT, 25.0)),
                        FormulaNode.operation(id("bonus"), FormulaOperation.APPLY_PERCENT,
                                List.of(id("base"), id("percent"))),
                        FormulaNode.operation(id("total"), FormulaOperation.ADD,
                                List.of(id("base"), id("bonus")))
                )
        );

        FormulaEvaluationResult.Success result = assertInstanceOf(
                FormulaEvaluationResult.Success.class,
                FormulaEngine.evaluate(
                        compile(formula, Map.of(id("base_damage"), DAMAGE)),
                        Map.of(id("base_damage"), new FormulaValue(DAMAGE, 100.0))
                )
        );

        assertEquals(125.0, result.value().amount(), 1.0e-12);
        assertTrue(result.trace().stream().anyMatch(entry -> entry.operation().equals("apply_percent")));
    }

    @Test
    void additionRejectsIncompatibleDimensions() {
        FormulaDefinition formula = definition(
                "invalid/add_dimensions",
                DAMAGE,
                "sum",
                List.of(
                        FormulaNode.constant(id("damage"), new FormulaValue(DAMAGE, 10.0)),
                        FormulaNode.constant(id("duration"), new FormulaValue(FormulaValueType.DURATION, 2.0)),
                        FormulaNode.operation(id("sum"), FormulaOperation.ADD,
                                List.of(id("damage"), id("duration")))
                )
        );

        FormulaCompilationResult result = FormulaEngine.compile(formula, Map.of());

        assertFalse(result.successful());
        assertTrue(hasCode(result, FormulaDiagnosticCode.INCOMPATIBLE_TYPES));
    }

    @Test
    void percentOperationRejectsMultiplierInput() {
        FormulaDefinition formula = definition(
                "invalid/percent",
                DAMAGE,
                "applied",
                List.of(
                        FormulaNode.constant(id("damage"), new FormulaValue(DAMAGE, 10.0)),
                        FormulaNode.constant(id("multiplier"),
                                new FormulaValue(FormulaValueType.MULTIPLIER, 1.25)),
                        FormulaNode.operation(id("applied"), FormulaOperation.APPLY_PERCENT,
                                List.of(id("damage"), id("multiplier")))
                )
        );

        FormulaCompilationResult result = FormulaEngine.compile(formula, Map.of());

        assertFalse(result.successful());
        assertTrue(hasCode(result, FormulaDiagnosticCode.INCOMPATIBLE_TYPES));
    }

    @Test
    void compilerRejectsUnknownInputAndInputSchemaMismatch() {
        FormulaDefinition unknown = definition(
                "invalid/unknown_input",
                DAMAGE,
                "input_node",
                List.of(FormulaNode.input(id("input_node"), id("missing_input"), DAMAGE))
        );
        FormulaCompilationResult missing = FormulaEngine.compile(unknown, Map.of());
        assertTrue(hasCode(missing, FormulaDiagnosticCode.UNKNOWN_INPUT));

        FormulaDefinition mismatch = definition(
                "invalid/input_type",
                DAMAGE,
                "input_node",
                List.of(FormulaNode.input(id("input_node"), id("base_damage"), DAMAGE))
        );
        FormulaCompilationResult wrongType = FormulaEngine.compile(
                mismatch,
                Map.of(id("base_damage"), FormulaValueType.DURATION)
        );
        assertTrue(hasCode(wrongType, FormulaDiagnosticCode.INPUT_TYPE_MISMATCH));
    }

    @Test
    void compilerRejectsCyclesAndMissingNodeReferences() {
        FormulaDefinition cycle = definition(
                "invalid/cycle",
                DAMAGE,
                "sum",
                List.of(
                        FormulaNode.operation(id("sum"), FormulaOperation.ADD,
                                List.of(id("stage"), id("one"))),
                        FormulaNode.stage(id("stage"), id("stage/loop"), id("sum")),
                        FormulaNode.constant(id("one"), new FormulaValue(DAMAGE, 1.0))
                )
        );
        assertTrue(hasCode(FormulaEngine.compile(cycle, Map.of()), FormulaDiagnosticCode.CYCLE_DETECTED));

        FormulaDefinition missing = definition(
                "invalid/reference",
                DAMAGE,
                "root",
                List.of(FormulaNode.stage(id("root"), id("stage/root"), id("absent")))
        );
        assertTrue(hasCode(FormulaEngine.compile(missing, Map.of()),
                FormulaDiagnosticCode.UNKNOWN_NODE_REFERENCE));
    }

    @Test
    void compilerEnforcesNodeAndDepthLimits() {
        FormulaDefinition graph = definition(
                "invalid/limits",
                DAMAGE,
                "stage_3",
                List.of(
                        FormulaNode.constant(id("one"), new FormulaValue(DAMAGE, 1.0)),
                        FormulaNode.stage(id("stage_1"), id("stage/one"), id("one")),
                        FormulaNode.stage(id("stage_2"), id("stage/two"), id("stage_1")),
                        FormulaNode.stage(id("stage_3"), id("stage/three"), id("stage_2"))
                )
        );

        FormulaCompilationResult depth = FormulaEngine.compile(graph, Map.of(),
                new FormulaCompileLimits(2, 20));
        assertTrue(hasCode(depth, FormulaDiagnosticCode.DEPTH_LIMIT_EXCEEDED));

        FormulaCompilationResult nodes = FormulaEngine.compile(graph, Map.of(),
                new FormulaCompileLimits(20, 3));
        assertTrue(hasCode(nodes, FormulaDiagnosticCode.NODE_LIMIT_EXCEEDED));
    }

    @Test
    void evaluatorRejectsMissingAndWrongTypedRuntimeInputs() {
        FormulaDefinition formula = definition(
                "weapon/input",
                DAMAGE,
                "input",
                List.of(FormulaNode.input(id("input"), id("weapon_damage"), DAMAGE))
        );
        CompiledFormula compiled = compile(formula, Map.of(id("weapon_damage"), DAMAGE));

        FormulaEvaluationResult missing = FormulaEngine.evaluate(compiled, Map.of());
        assertTrue(failureCode(missing, FormulaDiagnosticCode.MISSING_INPUT_VALUE));

        FormulaEvaluationResult wrong = FormulaEngine.evaluate(
                compiled,
                Map.of(id("weapon_damage"),
                        new FormulaValue(FormulaValueType.DURATION, 1.0))
        );
        assertTrue(failureCode(wrong, FormulaDiagnosticCode.INPUT_VALUE_TYPE_MISMATCH));
    }

    @Test
    void evaluatorRejectsDivisionByZeroAndNonFiniteOverflow() {
        FormulaDefinition divide = definition(
                "invalid/divide",
                FormulaValueType.MULTIPLIER,
                "ratio",
                List.of(
                        FormulaNode.constant(id("one"), new FormulaValue(DAMAGE, 1.0)),
                        FormulaNode.constant(id("zero"), new FormulaValue(DAMAGE, 0.0)),
                        FormulaNode.operation(id("ratio"), FormulaOperation.RATIO,
                                List.of(id("one"), id("zero")))
                )
        );
        FormulaEvaluationResult division = FormulaEngine.evaluate(
                compile(divide, Map.of()), Map.of());
        assertTrue(failureCode(division, FormulaDiagnosticCode.DIVISION_BY_ZERO));

        FormulaDefinition overflow = definition(
                "invalid/overflow",
                DAMAGE,
                "result",
                List.of(
                        FormulaNode.input(id("input"), id("damage"), DAMAGE),
                        FormulaNode.constant(id("multiplier"),
                                new FormulaValue(FormulaValueType.MULTIPLIER, 10.0)),
                        FormulaNode.operation(id("result"), FormulaOperation.MULTIPLY_BY_MULTIPLIER,
                                List.of(id("input"), id("multiplier")))
                )
        );
        FormulaEvaluationResult nonFinite = FormulaEngine.evaluate(
                compile(overflow, Map.of(id("damage"), DAMAGE)),
                Map.of(id("damage"), new FormulaValue(DAMAGE, Double.MAX_VALUE))
        );
        assertTrue(failureCode(nonFinite, FormulaDiagnosticCode.NON_FINITE_RESULT));
    }

    @Test
    void evaluatorRejectsInvalidClampBounds() {
        FormulaDefinition formula = definition(
                "invalid/clamp",
                DAMAGE,
                "clamp",
                List.of(
                        FormulaNode.constant(id("value"), new FormulaValue(DAMAGE, 5.0)),
                        FormulaNode.constant(id("minimum"), new FormulaValue(DAMAGE, 10.0)),
                        FormulaNode.constant(id("maximum"), new FormulaValue(DAMAGE, 1.0)),
                        FormulaNode.operation(id("clamp"), FormulaOperation.CLAMP,
                                List.of(id("value"), id("minimum"), id("maximum")))
                )
        );

        FormulaEvaluationResult result = FormulaEngine.evaluate(compile(formula, Map.of()), Map.of());
        assertTrue(failureCode(result, FormulaDiagnosticCode.INVALID_CLAMP_BOUNDS));
    }

    @Test
    void formulaDefinitionCodecRoundTripsFlatGraph() {
        FormulaDefinition original = definition(
                "weapon/base_damage",
                DAMAGE,
                "root",
                List.of(
                        FormulaNode.constant(id("constant"), new FormulaValue(DAMAGE, 8.5)),
                        FormulaNode.stage(id("root"), id("stage/base"), id("constant"))
                )
        );

        JsonObject encoded = FormulaDefinition.CODEC.encodeStart(JsonOps.INSTANCE, original)
                .result()
                .orElseThrow()
                .getAsJsonObject();
        FormulaDefinition decoded = FormulaDefinition.CODEC.parse(JsonOps.INSTANCE, encoded)
                .result()
                .orElseThrow();

        assertEquals(original, decoded);
    }

    @Test
    void codecsRejectUnknownOperationsAndNonFiniteValues() {
        JsonObject unknownOperation = new JsonObject();
        unknownOperation.addProperty("id", "modulerpg:bad");
        unknownOperation.addProperty("type", "operation");
        unknownOperation.addProperty("operation", "execute_script");
        assertTrue(FormulaNode.CODEC.parse(JsonOps.INSTANCE, unknownOperation).error().isPresent());

        JsonObject nonFinite = new JsonObject();
        nonFinite.addProperty("value_type", "damage");
        nonFinite.addProperty("value", Double.POSITIVE_INFINITY);
        assertTrue(FormulaValue.CODEC.parse(JsonOps.INSTANCE, nonFinite).error().isPresent());
    }

    private static FormulaDefinition definition(
            String id,
            FormulaValueType output,
            String root,
            List<FormulaNode> nodes
    ) {
        return new FormulaDefinition(Identifier.parse("modulerpg:" + id),
                output, Identifier.parse("modulerpg:" + root), nodes);
    }

    private static CompiledFormula compile(
            FormulaDefinition definition,
            Map<Identifier, FormulaValueType> inputs
    ) {
        return FormulaEngine.compile(definition, inputs).compiled().orElseThrow(
                () -> new AssertionError("Formula compilation failed: "
                        + FormulaEngine.compile(definition, inputs).diagnostics())
        );
    }

    private static Identifier id(String path) {
        return Identifier.parse("modulerpg:" + path);
    }

    private static boolean hasCode(
            FormulaCompilationResult result,
            FormulaDiagnosticCode code
    ) {
        return result.diagnostics().stream().anyMatch(diagnostic -> diagnostic.code() == code);
    }

    private static boolean failureCode(
            FormulaEvaluationResult result,
            FormulaDiagnosticCode code
    ) {
        return result instanceof FormulaEvaluationResult.Failure failure
                && failure.diagnostic().code() == code;
    }
}
