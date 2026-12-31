package dev.modulerpg.formula;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.resources.Identifier;

/** Immutable, type-checked formula graph ready for evaluation. */
public final class CompiledFormula {
    private final FormulaDefinition definition;
    private final Map<Identifier, FormulaNode> nodes;
    private final Map<Identifier, FormulaValueType> nodeTypes;
    private final Map<Identifier, FormulaValueType> inputTypes;
    private final FormulaCompileLimits limits;

    CompiledFormula(
            FormulaDefinition definition,
            Map<Identifier, FormulaNode> nodes,
            Map<Identifier, FormulaValueType> nodeTypes,
            Map<Identifier, FormulaValueType> inputTypes,
            FormulaCompileLimits limits
    ) {
        this.definition = Objects.requireNonNull(definition, "definition");
        this.nodes = immutable(nodes);
        this.nodeTypes = immutable(nodeTypes);
        this.inputTypes = immutable(inputTypes);
        this.limits = Objects.requireNonNull(limits, "limits");
    }

    private static <V> Map<Identifier, V> immutable(Map<Identifier, V> source) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }

    public FormulaDefinition definition() {
        return definition;
    }

    public Map<Identifier, FormulaNode> nodes() {
        return nodes;
    }

    public Map<Identifier, FormulaValueType> nodeTypes() {
        return nodeTypes;
    }

    public Map<Identifier, FormulaValueType> inputTypes() {
        return inputTypes;
    }

    public FormulaCompileLimits limits() {
        return limits;
    }

    public FormulaValueType outputType() {
        return definition.outputType();
    }
}
