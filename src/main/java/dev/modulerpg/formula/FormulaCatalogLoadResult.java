package dev.modulerpg.formula;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import net.minecraft.resources.Identifier;

/** Immutable candidate compiled catalog and deterministic resource diagnostics from one reload. */
public record FormulaCatalogLoadResult(
        Map<Identifier, CompiledFormula> formulas,
        List<FormulaResourceDiagnostic> diagnostics
) {
    public FormulaCatalogLoadResult {
        Objects.requireNonNull(formulas, "formulas");
        TreeMap<Identifier, CompiledFormula> sorted = new TreeMap<>(
                Comparator.comparing(Identifier::toString)
        );
        sorted.putAll(formulas);
        formulas = Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
        diagnostics = Objects.requireNonNull(diagnostics, "diagnostics").stream()
                .sorted(Comparator
                        .comparing((FormulaResourceDiagnostic d) -> d.resourceId().toString())
                        .thenComparing(d -> d.code().name())
                        .thenComparing(d -> d.formulaId().map(Identifier::toString).orElse(""))
                        .thenComparing(FormulaResourceDiagnostic::path)
                        .thenComparing(FormulaResourceDiagnostic::detail))
                .toList();
    }

    public static FormulaCatalogLoadResult empty() {
        return new FormulaCatalogLoadResult(Map.of(), List.of());
    }
}
