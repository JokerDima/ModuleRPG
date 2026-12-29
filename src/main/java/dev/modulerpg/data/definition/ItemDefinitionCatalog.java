package dev.modulerpg.data.definition;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Immutable set of independently identified RPG item definitions for one server resource generation. */
public record ItemDefinitionCatalog(Map<RpgDefinitionId, ItemRpgDefinition> definitions) {
    public ItemDefinitionCatalog {
        Objects.requireNonNull(definitions, "definitions");
        TreeMap<RpgDefinitionId, ItemRpgDefinition> sorted = new TreeMap<>(
                Comparator.comparing(id -> id.value().toString())
        );
        sorted.putAll(definitions);
        definitions = Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
    }

    public static ItemDefinitionCatalog empty() {
        return new ItemDefinitionCatalog(Map.of());
    }
}
