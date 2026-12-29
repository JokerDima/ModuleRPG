package dev.modulerpg.data.profile;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;

/** Fully validated candidate produced by applying one world override document. */
public record ItemProfileOverrideLoadResult(
        Map<Identifier, ItemRpgProfile> itemProfiles,
        List<ItemProfileOverrideDiagnostic> diagnostics
) {
    public ItemProfileOverrideLoadResult {
        var sorted = new java.util.TreeMap<Identifier, ItemRpgProfile>(
                Comparator.comparing(Identifier::toString)
        );
        sorted.putAll(itemProfiles);
        itemProfiles = Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
        diagnostics = diagnostics.stream()
                .sorted(Comparator
                        .comparing((ItemProfileOverrideDiagnostic d) ->
                                d.itemId() == null ? "" : d.itemId().toString())
                        .thenComparing(d -> d.code().name())
                        .thenComparing(ItemProfileOverrideDiagnostic::fieldPath))
                .toList();
    }
}
