package dev.modulerpg.data.definition;

import java.util.List;
import java.util.Objects;

/** Immutable result of validating a collection of RPG definitions. */
public record ValidationResult(List<RpgDiagnostic> diagnostics) {
    public ValidationResult {
        diagnostics = List.copyOf(Objects.requireNonNull(diagnostics, "diagnostics"));
    }

    public boolean hasErrors() {
        return diagnostics.stream().anyMatch(
                diagnostic -> diagnostic.severity() == DiagnosticSeverity.ERROR
        );
    }

    public boolean isValid() {
        return !hasErrors();
    }
}
