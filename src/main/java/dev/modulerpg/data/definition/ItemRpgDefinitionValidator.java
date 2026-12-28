package dev.modulerpg.data.definition;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Pure validation for standalone item definitions.
 *
 * <p>The caller supplies registry resolution so this class remains independent
 * of Minecraft runtime state and can be tested as a JVM unit.</p>
 */
public final class ItemRpgDefinitionValidator {
    private static final Comparator<ItemRpgDefinition> DEFINITION_ORDER =
            Comparator.comparing(definition -> definition.id().value().toString());

    private static final Comparator<RpgDiagnostic> DIAGNOSTIC_ORDER =
            Comparator.comparing((RpgDiagnostic diagnostic) -> diagnostic.definitionId().value().toString())
                    .thenComparing(diagnostic -> diagnostic.code().code())
                    .thenComparing(RpgDiagnostic::fieldPath);

    private ItemRpgDefinitionValidator() {}

    public static ValidationResult validate(
            Collection<ItemRpgDefinition> definitions,
            Predicate<RegistryObjectId> itemExists
    ) {
        Objects.requireNonNull(definitions, "definitions");
        Objects.requireNonNull(itemExists, "itemExists");

        List<ItemRpgDefinition> ordered = definitions.stream()
                .map(definition -> Objects.requireNonNull(definition, "definition"))
                .sorted(DEFINITION_ORDER)
                .toList();

        Set<RpgDefinitionId> seen = new HashSet<>();
        Set<RpgDefinitionId> duplicates = new HashSet<>();
        List<RpgDiagnostic> diagnostics = new ArrayList<>();

        for (ItemRpgDefinition definition : ordered) {
            if (!seen.add(definition.id())) {
                duplicates.add(definition.id());
            }

            if (!itemExists.test(definition.item())) {
                diagnostics.add(new RpgDiagnostic(
                        DiagnosticCode.UNRESOLVED_ITEM_REFERENCE,
                        DiagnosticSeverity.ERROR,
                        definition.id(),
                        "item"
                ));
            }
        }

        duplicates.stream()
                .sorted(Comparator.comparing(id -> id.value().toString()))
                .map(id -> new RpgDiagnostic(
                        DiagnosticCode.DUPLICATE_DEFINITION_ID,
                        DiagnosticSeverity.ERROR,
                        id,
                        "id"
                ))
                .forEach(diagnostics::add);

        diagnostics.sort(DIAGNOSTIC_ORDER);
        return new ValidationResult(diagnostics);
    }
}
