package dev.modulerpg.formula;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/** Pure graph compiler: validates references, dimensional types, cycles and complexity. */
public final class FormulaCompiler {
    private FormulaCompiler() {}

    public static FormulaCompilationResult compile(
            FormulaDefinition definition,
            Map<Identifier, FormulaValueType> inputTypes
    ) {
        return compile(definition, inputTypes, FormulaCompileLimits.DEFAULT);
    }

    public static FormulaCompilationResult compile(
            FormulaDefinition definition,
            Map<Identifier, FormulaValueType> inputTypes,
            FormulaCompileLimits limits
    ) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(inputTypes, "inputTypes");
        Objects.requireNonNull(limits, "limits");

        List<FormulaDiagnostic> diagnostics = new ArrayList<>();
        if (definition.nodes().size() > limits.maximumNodes()) {
            diagnostics.add(new FormulaDiagnostic(
                    FormulaDiagnosticCode.NODE_LIMIT_EXCEEDED,
                    definition.id().toString(),
                    "Formula declares " + definition.nodes().size()
                            + " nodes; maximum is " + limits.maximumNodes()
            ));
            return failed(diagnostics);
        }

        Map<Identifier, FormulaNode> nodes = new LinkedHashMap<>();
        definition.nodes().stream()
                .sorted(Comparator.comparing(node -> node.id().toString()))
                .forEach(node -> {
                    if (nodes.putIfAbsent(node.id(), node) != null) {
                        diagnostics.add(new FormulaDiagnostic(
                                FormulaDiagnosticCode.DUPLICATE_NODE_ID,
                                node.id().toString(),
                                "Node ID is declared more than once"
                        ));
                    }
                });

        if (!nodes.containsKey(definition.rootNode())) {
            diagnostics.add(new FormulaDiagnostic(
                    FormulaDiagnosticCode.MISSING_ROOT_NODE,
                    definition.rootNode().toString(),
                    "Formula root node does not exist"
            ));
        }

        if (!diagnostics.isEmpty()) {
            return failed(diagnostics);
        }

        Map<Identifier, FormulaValueType> normalizedInputs = new LinkedHashMap<>();
        inputTypes.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(Identifier::toString)))
                .forEach(entry -> normalizedInputs.put(
                        Objects.requireNonNull(entry.getKey(), "input ID"),
                        Objects.requireNonNull(entry.getValue(), "input type")
                ));

        CompilerContext context = new CompilerContext(nodes, normalizedInputs, limits, diagnostics);
        FormulaValueType actualOutput = context.infer(definition.rootNode(), 1);
        if (actualOutput != null && actualOutput != definition.outputType()) {
            diagnostics.add(new FormulaDiagnostic(
                    FormulaDiagnosticCode.OUTPUT_TYPE_MISMATCH,
                    definition.rootNode().toString(),
                    "Declared output type is " + definition.outputType().serializedName()
                            + " but expression produces " + actualOutput.serializedName()
            ));
        }

        if (!diagnostics.isEmpty() || actualOutput == null) {
            return failed(diagnostics);
        }

        return new FormulaCompilationResult(Optional.of(new CompiledFormula(
                definition,
                nodes,
                context.nodeTypes,
                normalizedInputs,
                limits
        )), List.of());
    }

    private static FormulaCompilationResult failed(List<FormulaDiagnostic> diagnostics) {
        return new FormulaCompilationResult(Optional.empty(), diagnostics);
    }

    private enum VisitState {
        VISITING,
        VISITED
    }

    private static final class CompilerContext {
        private final Map<Identifier, FormulaNode> nodes;
        private final Map<Identifier, FormulaValueType> inputTypes;
        private final FormulaCompileLimits limits;
        private final List<FormulaDiagnostic> diagnostics;
        private final Map<Identifier, VisitState> states = new HashMap<>();
        private final Map<Identifier, FormulaValueType> nodeTypes = new LinkedHashMap<>();

        private CompilerContext(
                Map<Identifier, FormulaNode> nodes,
                Map<Identifier, FormulaValueType> inputTypes,
                FormulaCompileLimits limits,
                List<FormulaDiagnostic> diagnostics
        ) {
            this.nodes = nodes;
            this.inputTypes = inputTypes;
            this.limits = limits;
            this.diagnostics = diagnostics;
        }

        private FormulaValueType infer(Identifier nodeId, int depth) {
            String path = nodeId.toString();
            if (depth > limits.maximumDepth()) {
                diagnostics.add(new FormulaDiagnostic(
                        FormulaDiagnosticCode.DEPTH_LIMIT_EXCEEDED,
                        path,
                        "Expression depth exceeds " + limits.maximumDepth()
                ));
                return null;
            }

            FormulaNode node = nodes.get(nodeId);
            if (node == null) {
                diagnostics.add(new FormulaDiagnostic(
                        FormulaDiagnosticCode.UNKNOWN_NODE_REFERENCE,
                        path,
                        "Referenced node does not exist"
                ));
                return null;
            }

            VisitState state = states.get(nodeId);
            if (state == VisitState.VISITING) {
                diagnostics.add(new FormulaDiagnostic(
                        FormulaDiagnosticCode.CYCLE_DETECTED,
                        path,
                        "Formula graph contains a cycle"
                ));
                return null;
            }
            if (state == VisitState.VISITED) {
                return nodeTypes.get(nodeId);
            }

            states.put(nodeId, VisitState.VISITING);
            FormulaValueType result = inferNode(node, depth);
            states.put(nodeId, VisitState.VISITED);
            if (result != null) {
                nodeTypes.put(nodeId, result);
            }
            return result;
        }

        private FormulaValueType inferNode(FormulaNode node, int depth) {
            if (!hasValidShape(node)) {
                diagnostics.add(new FormulaDiagnostic(
                        FormulaDiagnosticCode.INVALID_NODE_SHAPE,
                        node.id().toString(),
                        "Node fields do not match node kind " + node.kind().serializedName()
                ));
                return null;
            }

            return switch (node.kind()) {
                case CONSTANT -> node.value().orElseThrow().type();
                case INPUT -> inferInput(node);
                case STAGE -> infer(node.operands().getFirst(), depth + 1);
                case OPERATION -> inferOperationNode(node, depth);
            };
        }

        private FormulaValueType inferInput(FormulaNode node) {
            Identifier inputId = node.input().orElseThrow();
            FormulaValueType declaredType = node.inputType().orElseThrow();
            FormulaValueType expectedType = inputTypes.get(inputId);
            if (expectedType == null) {
                diagnostics.add(new FormulaDiagnostic(
                        FormulaDiagnosticCode.UNKNOWN_INPUT,
                        node.id().toString(),
                        "Input " + inputId + " is not declared in the formula input schema"
                ));
                return null;
            }
            if (expectedType != declaredType) {
                diagnostics.add(new FormulaDiagnostic(
                        FormulaDiagnosticCode.INPUT_TYPE_MISMATCH,
                        node.id().toString(),
                        "Input " + inputId + " is declared as " + expectedType.serializedName()
                                + " but node expects " + declaredType.serializedName()
                ));
                return null;
            }
            return declaredType;
        }

        private FormulaValueType inferOperationNode(FormulaNode node, int depth) {
            FormulaOperation operation = node.operation().orElseThrow();
            if (node.operands().size() != operation.arity()) {
                diagnostics.add(new FormulaDiagnostic(
                        FormulaDiagnosticCode.INVALID_OPERATION_ARITY,
                        node.id().toString(),
                        operation.serializedName() + " expects " + operation.arity()
                                + " operands but received " + node.operands().size()
                ));
                return null;
            }

            List<FormulaValueType> types = new ArrayList<>(node.operands().size());
            for (Identifier operand : node.operands()) {
                FormulaValueType type = infer(operand, depth + 1);
                if (type == null) {
                    return null;
                }
                types.add(type);
            }
            return inferOperationType(operation, types, node.id());
        }

        private FormulaValueType inferOperationType(
                FormulaOperation operation,
                List<FormulaValueType> types,
                Identifier nodeId
        ) {
            FormulaValueType first = types.getFirst();
            FormulaValueType second = types.size() > 1 ? types.get(1) : null;

            return switch (operation) {
                case ADD, SUBTRACT, MIN, MAX -> requireSameTypes(operation, types, nodeId, first);
                case CLAMP -> requireSameTypes(operation, types, nodeId, first);
                case NEGATE, ABS -> first;
                case MULTIPLY_BY_MULTIPLIER -> {
                    if (first == FormulaValueType.MULTIPLIER) {
                        yield second;
                    }
                    if (second == FormulaValueType.MULTIPLIER) {
                        yield first;
                    }
                    diagnostics.add(new FormulaDiagnostic(
                            FormulaDiagnosticCode.INCOMPATIBLE_TYPES,
                            nodeId.toString(),
                            "multiply_by_multiplier requires one operand of type multiplier"
                    ));
                    yield null;
                }
                case DIVIDE_BY_MULTIPLIER -> {
                    if (second != FormulaValueType.MULTIPLIER) {
                        diagnostics.add(new FormulaDiagnostic(
                                FormulaDiagnosticCode.INCOMPATIBLE_TYPES,
                                nodeId.toString(),
                                "divide_by_multiplier requires the second operand to be multiplier"
                        ));
                        yield null;
                    }
                    yield first;
                }
                case APPLY_PERCENT -> {
                    if (second != FormulaValueType.PERCENT) {
                        diagnostics.add(new FormulaDiagnostic(
                                FormulaDiagnosticCode.INCOMPATIBLE_TYPES,
                                nodeId.toString(),
                                "apply_percent requires the second operand to be percent"
                        ));
                        yield null;
                    }
                    yield first;
                }
                case RATIO -> {
                    if (first != second) {
                        diagnostics.add(new FormulaDiagnostic(
                                FormulaDiagnosticCode.INCOMPATIBLE_TYPES,
                                nodeId.toString(),
                                "ratio requires both operands to have the same type"
                        ));
                        yield null;
                    }
                    yield FormulaValueType.MULTIPLIER;
                }
            };
        }

        private FormulaValueType requireSameTypes(
                FormulaOperation operation,
                List<FormulaValueType> types,
                Identifier nodeId,
                FormulaValueType expected
        ) {
            if (types.stream().allMatch(type -> type == expected)) {
                return expected;
            }
            diagnostics.add(new FormulaDiagnostic(
                    FormulaDiagnosticCode.INCOMPATIBLE_TYPES,
                    nodeId.toString(),
                    operation.serializedName() + " requires operands of one identical value type"
            ));
            return null;
        }

        private boolean hasValidShape(FormulaNode node) {
            boolean value = node.value().isPresent();
            boolean input = node.input().isPresent();
            boolean inputType = node.inputType().isPresent();
            boolean operation = node.operation().isPresent();
            boolean stage = node.stage().isPresent();
            boolean noOperands = node.operands().isEmpty();

            return switch (node.kind()) {
                case CONSTANT -> value && !input && !inputType && !operation && noOperands && !stage;
                case INPUT -> !value && input && inputType && !operation && noOperands && !stage;
                case OPERATION -> !value && !input && !inputType && operation && !stage;
                case STAGE -> !value && !input && !inputType && !operation && stage
                        && node.operands().size() == 1;
            };
        }
    }
}
