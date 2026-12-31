package dev.modulerpg.formula;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.resources.Identifier;

/** Deterministic evaluator for formulas that passed FormulaCompiler. */
public final class FormulaEvaluator {
    private FormulaEvaluator() {}

    public static FormulaEvaluationResult evaluate(
            CompiledFormula formula,
            Map<Identifier, FormulaValue> inputs
    ) {
        Objects.requireNonNull(formula, "formula");
        Objects.requireNonNull(inputs, "inputs");

        EvaluationContext context = new EvaluationContext(formula, inputs);
        try {
            FormulaValue value = context.evaluate(formula.definition().rootNode());
            return new FormulaEvaluationResult.Success(value, context.trace);
        } catch (EvaluationAbort abort) {
            return new FormulaEvaluationResult.Failure(abort.diagnostic, context.trace);
        }
    }

    private static final class EvaluationContext {
        private final CompiledFormula formula;
        private final Map<Identifier, FormulaValue> inputs;
        private final Map<Identifier, FormulaValue> memoized = new HashMap<>();
        private final List<FormulaTraceEntry> trace = new ArrayList<>();

        private EvaluationContext(CompiledFormula formula, Map<Identifier, FormulaValue> inputs) {
            this.formula = formula;
            this.inputs = inputs;
        }

        private FormulaValue evaluate(Identifier nodeId) {
            FormulaValue existing = memoized.get(nodeId);
            if (existing != null) {
                return existing;
            }

            FormulaNode node = formula.nodes().get(nodeId);
            if (node == null) {
                fail(FormulaDiagnosticCode.UNKNOWN_NODE_REFERENCE, nodeId,
                        "Compiled graph references a missing node");
            }

            FormulaValue result;
            List<FormulaValue> operandValues = new ArrayList<>(node.operands().size());
            String traceOperation;

            switch (node.kind()) {
                case CONSTANT -> {
                    result = node.value().orElseThrow();
                    traceOperation = "constant";
                }
                case INPUT -> {
                    Identifier inputId = node.input().orElseThrow();
                    FormulaValue inputValue = inputs.get(inputId);
                    if (inputValue == null) {
                        fail(FormulaDiagnosticCode.MISSING_INPUT_VALUE, node.id(),
                                "No runtime value was supplied for input " + inputId);
                    }
                    FormulaValueType expected = formula.inputTypes().get(inputId);
                    if (inputValue.type() != expected) {
                        fail(FormulaDiagnosticCode.INPUT_VALUE_TYPE_MISMATCH, node.id(),
                                "Input " + inputId + " expected "
                                        + expected.serializedName() + " but received "
                                        + inputValue.type().serializedName());
                    }
                    result = inputValue;
                    traceOperation = "input:" + inputId;
                }
                case STAGE -> {
                    FormulaValue stageValue = evaluate(node.operands().getFirst());
                    operandValues.add(stageValue);
                    result = stageValue;
                    traceOperation = "stage:" + node.stage().orElseThrow();
                }
                case OPERATION -> {
                    for (Identifier operand : node.operands()) {
                        operandValues.add(evaluate(operand));
                    }
                    traceOperation = node.operation().orElseThrow().serializedName();
                    result = apply(node, operandValues);
                }
                default -> throw new IllegalStateException("Unsupported formula node kind " + node.kind());
            }

            FormulaValueType resultType = formula.nodeTypes().get(node.id());
            if (resultType == null) {
                fail(FormulaDiagnosticCode.INVALID_NODE_SHAPE, node.id(),
                        "Compiled node has no inferred output type");
            }
            if (!Double.isFinite(result.amount())) {
                fail(FormulaDiagnosticCode.NON_FINITE_RESULT, node.id(),
                        "Formula operation produced NaN or Infinity");
            }
            if (result.type() != resultType) {
                fail(FormulaDiagnosticCode.INCOMPATIBLE_TYPES, node.id(),
                        "Runtime result type does not match the compiled output type");
            }

            memoized.put(node.id(), result);
            trace.add(new FormulaTraceEntry(node.id(), traceOperation, operandValues, result));
            return result;
        }

        private FormulaValue apply(FormulaNode node, List<FormulaValue> values) {
            FormulaOperation operation = node.operation().orElseThrow();
            double left = values.getFirst().amount();
            double right = values.size() > 1 ? values.get(1).amount() : 0.0;
            double result = switch (operation) {
                case ADD -> left + right;
                case SUBTRACT -> left - right;
                case MIN -> Math.min(left, right);
                case MAX -> Math.max(left, right);
                case CLAMP -> clamp(left, right, values.get(2).amount(), node.id());
                case NEGATE -> -left;
                case ABS -> Math.abs(left);
                case MULTIPLY_BY_MULTIPLIER -> left * right;
                case DIVIDE_BY_MULTIPLIER -> divide(left, right, node.id());
                case APPLY_PERCENT -> left * (right / 100.0);
                case RATIO -> divide(left, right, node.id());
            };
            FormulaValueType outputType = formula.nodeTypes().get(node.id());
            if (!Double.isFinite(result)) {
                fail(FormulaDiagnosticCode.NON_FINITE_RESULT, node.id(),
                        operation.serializedName() + " produced NaN or Infinity");
            }
            return new FormulaValue(outputType, result);
        }

        private double divide(double dividend, double divisor, Identifier nodeId) {
            if (divisor == 0.0) {
                fail(FormulaDiagnosticCode.DIVISION_BY_ZERO, nodeId,
                        "Division by zero is not permitted");
            }
            return dividend / divisor;
        }

        private double clamp(double value, double minimum, double maximum, Identifier nodeId) {
            if (minimum > maximum) {
                fail(FormulaDiagnosticCode.INVALID_CLAMP_BOUNDS, nodeId,
                        "Clamp minimum must not exceed its maximum");
            }
            return Math.max(minimum, Math.min(value, maximum));
        }

        private void fail(FormulaDiagnosticCode code, Identifier nodeId, String detail) {
            throw new EvaluationAbort(new FormulaDiagnostic(code, nodeId.toString(), detail));
        }
    }

    private static final class EvaluationAbort extends RuntimeException {
        private final FormulaDiagnostic diagnostic;

        private EvaluationAbort(FormulaDiagnostic diagnostic) {
            super(diagnostic.detail());
            this.diagnostic = diagnostic;
        }
    }
}
