package dev.modulerpg.formula;

import java.util.Map;
import net.minecraft.resources.Identifier;

/** Public entry point for the pure compile/validate/evaluate formula pipeline. */
public final class FormulaEngine {
    private FormulaEngine() {}

    public static FormulaCompilationResult compile(
            FormulaDefinition definition,
            Map<Identifier, FormulaValueType> inputTypes
    ) {
        return FormulaCompiler.compile(definition, inputTypes);
    }

    public static FormulaCompilationResult compile(
            FormulaDefinition definition,
            Map<Identifier, FormulaValueType> inputTypes,
            FormulaCompileLimits limits
    ) {
        return FormulaCompiler.compile(definition, inputTypes, limits);
    }

    public static FormulaEvaluationResult evaluate(
            CompiledFormula formula,
            Map<Identifier, FormulaValue> inputs
    ) {
        return FormulaEvaluator.evaluate(formula, inputs);
    }
}
