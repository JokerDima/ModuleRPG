package dev.modulerpg.data.profile;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.Identifier;

/**
 * Immutable runtime view of the item profiles loaded for one server.
 *
 * <p>Entries are ordered by namespaced registry ID so diagnostics and consumers
 * observe a stable iteration order across reloads.</p>
 */
public record ItemProfileSnapshot(
        long revision,
        Map<Identifier, ItemRpgProfile> itemProfiles,
        List<ItemProfileOverrideDiagnostic> diagnostics
) {
    public ItemProfileSnapshot(long revision, Map<Identifier, ItemRpgProfile> itemProfiles) {
        this(revision, itemProfiles, List.of());
    }

    public ItemProfileSnapshot {
        TreeMap<Identifier, ItemRpgProfile> sorted =
                new TreeMap<>(Comparator.comparing(Identifier::toString));
        sorted.putAll(itemProfiles);
        itemProfiles = Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
        diagnostics = List.copyOf(diagnostics);
    }
}
