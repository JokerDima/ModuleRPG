package dev.modulerpg.formula;

import java.util.Objects;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/** Source-aware diagnostic produced while loading one formula datapack resource. */
public record FormulaResourceDiagnostic(
        Code code,
        Identifier resourceId,
        Optional<Identifier> formulaId,
        String path,
        String detail
) {
    public enum Code {
        INVALID_JSON,
        RESOURCE_SIZE_LIMIT_EXCEEDED,
        INVALID_SHAPE,
        UNKNOWN_FIELD,
        RESOURCE_ID_MISMATCH,
        DUPLICATE_FORMULA_ID,
        COMPILATION_FAILED
    }

    public FormulaResourceDiagnostic {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(resourceId, "resourceId");
        formulaId = Objects.requireNonNull(formulaId, "formulaId");
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(detail, "detail");
    }
}
