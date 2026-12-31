package dev.modulerpg.formula;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Compilation outcome; a formula is present only when all mandatory checks pass. */
public record FormulaCompilationResult(
        Optional<CompiledFormula> compiled,
        List<FormulaDiagnostic> diagnostics
) {
    public FormulaCompilationResult {
        compiled = Objects.requireNonNull(compiled, "compiled");
        diagnostics = List.copyOf(Objects.requireNonNull(diagnostics, "diagnostics"));
        if (compiled.isPresent() && !diagnostics.isEmpty()) {
            throw new IllegalArgumentException("A compiled formula cannot contain error diagnostics");
        }
        if (compiled.isEmpty() && diagnostics.isEmpty()) {
            throw new IllegalArgumentException("A failed compilation must contain diagnostics");
        }
    }

    public boolean successful() {
        return compiled.isPresent();
    }
}
