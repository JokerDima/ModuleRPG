package dev.modulerpg.data.definition;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Immutable candidate catalog and deterministic resource diagnostics from one reload. */
public record ItemDefinitionLoadResult(
        ItemDefinitionCatalog catalog,
        List<ItemDefinitionResourceDiagnostic> diagnostics
) {
    public ItemDefinitionLoadResult {
        Objects.requireNonNull(catalog, "catalog");
        diagnostics = Objects.requireNonNull(diagnostics, "diagnostics").stream()
                .sorted(Comparator
                        .comparing((ItemDefinitionResourceDiagnostic d) -> d.resourceId().toString())
                        .thenComparing(d -> d.code().id())
                        .thenComparing(ItemDefinitionResourceDiagnostic::fieldPath))
                .toList();
    }

    public static ItemDefinitionLoadResult empty() {
        return new ItemDefinitionLoadResult(ItemDefinitionCatalog.empty(), List.of());
    }
}
