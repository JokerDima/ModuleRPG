package dev.modulerpg.formula;

import java.util.List;
import java.util.Objects;
import net.minecraft.resources.Identifier;

/** One evaluated graph node in deterministic post-order explain trace. */
public record FormulaTraceEntry(
        Identifier nodeId,
        String operation,
        List<FormulaValue> inputs,
        FormulaValue result
) {
    public FormulaTraceEntry {
        Objects.requireNonNull(nodeId, "nodeId");
        Objects.requireNonNull(operation, "operation");
        inputs = List.copyOf(Objects.requireNonNull(inputs, "inputs"));
        Objects.requireNonNull(result, "result");
    }
}
