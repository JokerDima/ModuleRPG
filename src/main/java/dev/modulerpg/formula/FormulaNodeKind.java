package dev.modulerpg.formula;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

/** Node kinds in the flat, explicitly linked Formula Engine graph. */
public enum FormulaNodeKind {
    CONSTANT("constant"),
    INPUT("input"),
    OPERATION("operation"),
    STAGE("stage");

    public static final Codec<FormulaNodeKind> CODEC = Codec.STRING.comapFlatMap(
            FormulaNodeKind::decode,
            FormulaNodeKind::serializedName
    );

    private final String serializedName;

    FormulaNodeKind(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }

    private static DataResult<FormulaNodeKind> decode(String value) {
        for (FormulaNodeKind kind : values()) {
            if (kind.serializedName.equals(value)) {
                return DataResult.success(kind);
            }
        }
        return DataResult.error(() -> "Unknown ModuleRPG formula node kind: " + value);
    }
}
