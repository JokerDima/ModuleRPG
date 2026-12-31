package dev.modulerpg.data.instance;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.resources.Identifier;

/** Immutable exact-match lookup for active non-craft generation source policies. */
public record ItemRpgGenerationRuleCatalog(Map<SourceKey, ItemRpgGenerationRule> rules) {
    public ItemRpgGenerationRuleCatalog {
        Objects.requireNonNull(rules, "rules");
        TreeMap<SourceKey, ItemRpgGenerationRule> sorted = new TreeMap<>(
                Comparator.comparing((SourceKey key) -> key.sourceKind().serializedName())
                        .thenComparing(key -> key.sourceId().toString())
        );
        sorted.putAll(rules);
        rules = Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
    }

    public static ItemRpgGenerationRuleCatalog empty() {
        return new ItemRpgGenerationRuleCatalog(Map.of());
    }

    public Optional<ItemRpgGenerationRule> find(ItemRpgGenerationSourceKind sourceKind, Identifier sourceId) {
        return Optional.ofNullable(rules.get(new SourceKey(sourceKind, sourceId)));
    }

    public record SourceKey(ItemRpgGenerationSourceKind sourceKind, Identifier sourceId) {
        public SourceKey {
            Objects.requireNonNull(sourceKind, "sourceKind");
            Objects.requireNonNull(sourceId, "sourceId");
        }
    }
}
