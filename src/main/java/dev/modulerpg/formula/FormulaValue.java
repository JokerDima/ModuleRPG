package dev.modulerpg.formula;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;

/** One finite numeric value with an explicit Formula Engine type. */
public record FormulaValue(FormulaValueType type, double amount) {
    private static final Codec<Double> FINITE_DOUBLE = Codec.DOUBLE.validate(value ->
            Double.isFinite(value)
                    ? DataResult.success(value)
                    : DataResult.error(() -> "Formula values must be finite")
    );

    public static final Codec<FormulaValue> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            FormulaValueType.CODEC.fieldOf("value_type").forGetter(FormulaValue::type),
            FINITE_DOUBLE.fieldOf("value").forGetter(FormulaValue::amount)
    ).apply(instance, FormulaValue::new));

    public FormulaValue {
        Objects.requireNonNull(type, "type");
        if (!Double.isFinite(amount)) {
            throw new IllegalArgumentException("Formula value must be finite");
        }
    }
}
