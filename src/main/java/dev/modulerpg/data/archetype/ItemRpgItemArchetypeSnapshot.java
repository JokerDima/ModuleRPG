package dev.modulerpg.data.archetype;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.resources.Identifier;

/** Immutable, deterministically ordered view of registered item archetypes. */
public record ItemRpgItemArchetypeSnapshot(
        long revision,
        Map<Identifier, ItemRpgItemArchetype> archetypes
) {
    public ItemRpgItemArchetypeSnapshot {
        if (revision < 0) {
            throw new IllegalArgumentException("revision must be non-negative");
        }
        TreeMap<Identifier, ItemRpgItemArchetype> sorted =
                new TreeMap<>(Comparator.comparing(Identifier::toString));
        sorted.putAll(archetypes);
        archetypes = Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
    }

    public Optional<ItemRpgItemArchetype> find(Identifier itemId) {
        return Optional.ofNullable(archetypes.get(Objects.requireNonNull(itemId, "itemId")));
    }

    public List<Identifier> itemsWithRole(ItemRpgItemRole role) {
        Objects.requireNonNull(role, "role");
        return archetypes.entrySet().stream()
                .filter(entry -> entry.getValue().hasRole(role))
                .map(Map.Entry::getKey)
                .toList();
    }

    public List<Identifier> itemsWithCapability(ItemRpgItemCapability capability) {
        Objects.requireNonNull(capability, "capability");
        return archetypes.entrySet().stream()
                .filter(entry -> entry.getValue().hasCapability(capability))
                .map(Map.Entry::getKey)
                .toList();
    }

    public int count(ItemRpgItemRole role) {
        return itemsWithRole(role).size();
    }
}
