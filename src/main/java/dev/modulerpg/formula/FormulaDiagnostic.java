package dev.modulerpg.formula;

import java.util.Objects;

/** One deterministic formula diagnostic with a stable code and graph path. */
public record FormulaDiagnostic(
        FormulaDiagnosticCode code,
        String path,
        String detail
) {
    public FormulaDiagnostic {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(detail, "detail");
    }
}
