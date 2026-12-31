package dev.modulerpg.formula;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.resources.Identifier;

/** Immutable, revisioned compiled formula catalog for one active server. */
public record FormulaCatalogSnapshot(
        long revision,
        Map<Identifier, CompiledFormula> formulas,
        List<FormulaResourceDiagnostic> diagnostics
) {
    public FormulaCatalogSnapshot {
        if (revision < 0) {
            throw new IllegalArgumentException("revision must be non-negative");
        }
        Objects.requireNonNull(formulas, "formulas");
        TreeMap<Identifier, CompiledFormula> sorted = new TreeMap<>(
                Comparator.comparing(Identifier::toString)
        );
        sorted.putAll(formulas);
        formulas = Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
        diagnostics = List.copyOf(Objects.requireNonNull(diagnostics, "diagnostics"));
    }

    public Optional<CompiledFormula> find(Identifier formulaId) {
        return Optional.ofNullable(formulas.get(Objects.requireNonNull(formulaId, "formulaId")));
    }

    public static FormulaCatalogSnapshot empty() {
        return new FormulaCatalogSnapshot(0L, Map.of(), List.of());
    }
}
