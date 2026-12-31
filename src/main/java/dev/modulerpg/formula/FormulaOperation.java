package dev.modulerpg.formula;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

/**
 * Closed set of operations supported by Formula Engine.
 *
 * <p>Percent and multiplier operations are deliberately separate so that
 * percentage points cannot be silently treated as a multiplier.</p>
 */
public enum FormulaOperation {
    ADD("add", 2),
    SUBTRACT("subtract", 2),
    MIN("min", 2),
    MAX("max", 2),
    CLAMP("clamp", 3),
    NEGATE("negate", 1),
    ABS("abs", 1),
    MULTIPLY_BY_MULTIPLIER("multiply_by_multiplier", 2),
    DIVIDE_BY_MULTIPLIER("divide_by_multiplier", 2),
    APPLY_PERCENT("apply_percent", 2),
    RATIO("ratio", 2);

    public static final Codec<FormulaOperation> CODEC = Codec.STRING.comapFlatMap(
            FormulaOperation::decode,
            FormulaOperation::serializedName
    );

    private final String serializedName;
    private final int arity;

    FormulaOperation(String serializedName, int arity) {
        this.serializedName = serializedName;
        this.arity = arity;
    }

    public String serializedName() {
        return serializedName;
    }

    public int arity() {
        return arity;
    }

    private static DataResult<FormulaOperation> decode(String value) {
        for (FormulaOperation operation : values()) {
            if (operation.serializedName.equals(value)) {
                return DataResult.success(operation);
            }
        }
        return DataResult.error(() -> "Unknown ModuleRPG formula operation: " + value);
    }
}
