package dev.modulerpg.data.definition;

import java.util.Objects;

/**
 * Structured validation diagnostic without locale-dependent message text.
 */
public record RpgDiagnostic(
        DiagnosticCode code,
        DiagnosticSeverity severity,
        RpgDefinitionId definitionId,
        String fieldPath
) {
    public RpgDiagnostic {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(definitionId, "definitionId");
        Objects.requireNonNull(fieldPath, "fieldPath");
    }
}
