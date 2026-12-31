package dev.modulerpg.formula;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

/**
 * Core numeric domains supported by Formula Engine.
 *
 * <p>These are semantic types, not interchangeable unitless doubles. The exact
 * unit conventions for several domains remain part of the M1 balance contract.</p>
 */
public enum FormulaValueType {
    DAMAGE("damage"),
    ARMOR("armor"),
    RESISTANCE("resistance"),
    DURATION("duration"),
    ATTACK_SPEED("attack_speed"),
    DISTANCE("distance"),
    ATTRIBUTE_POINTS("attribute_points"),
    RESOURCE_AMOUNT("resource_amount"),
    PERCENT("percent"),
    PROBABILITY("probability"),
    MULTIPLIER("multiplier"),
    SCALAR("scalar");

    public static final Codec<FormulaValueType> CODEC = Codec.STRING.comapFlatMap(
            FormulaValueType::decode,
            FormulaValueType::serializedName
    );

    private final String serializedName;

    FormulaValueType(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }

    private static DataResult<FormulaValueType> decode(String value) {
        for (FormulaValueType type : values()) {
            if (type.serializedName.equals(value)) {
                return DataResult.success(type);
            }
        }
        return DataResult.error(() -> "Unknown ModuleRPG formula value type: " + value);
    }
}
