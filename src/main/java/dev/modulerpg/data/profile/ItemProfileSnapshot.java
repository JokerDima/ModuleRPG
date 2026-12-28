package dev.modulerpg.data.profile;

import java.util.Map;
import net.minecraft.resources.Identifier;

/**
 * Immutable runtime view of the item profiles loaded for one server.
 */
public record ItemProfileSnapshot(long revision, Map<Identifier, ItemRpgProfile> itemProfiles) {
    public ItemProfileSnapshot {
        itemProfiles = Map.copyOf(itemProfiles);
    }
}
