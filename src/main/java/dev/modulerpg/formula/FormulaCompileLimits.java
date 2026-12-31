package dev.modulerpg.formula;

/**
 * Hard compilation limits for untrusted datapack formula graphs.
 *
 * <p>The defaults are conservative initial values and can be revised after
 * profiling. Recursive depth is capped to keep compiler/evaluator call stacks bounded.</p>
 */
public record FormulaCompileLimits(int maximumDepth, int maximumNodes) {
    public static final FormulaCompileLimits DEFAULT = new FormulaCompileLimits(64, 1024);
    private static final int ABSOLUTE_MAXIMUM_DEPTH = 256;

    public FormulaCompileLimits {
        if (maximumDepth < 1 || maximumDepth > ABSOLUTE_MAXIMUM_DEPTH) {
            throw new IllegalArgumentException(
                    "maximumDepth must be between 1 and " + ABSOLUTE_MAXIMUM_DEPTH
            );
        }
        if (maximumNodes < 1) {
            throw new IllegalArgumentException("maximumNodes must be positive");
        }
    }
}
