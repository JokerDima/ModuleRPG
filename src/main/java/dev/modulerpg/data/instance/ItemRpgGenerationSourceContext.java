package dev.modulerpg.data.instance;

import java.util.Objects;
import net.minecraft.resources.Identifier;

/** Source identity and optional contextual level resolved by the acquisition-specific integration. A level of zero means unavailable. */
public record ItemRpgGenerationSourceContext(
        ItemRpgGenerationSourceKind sourceKind,
        Identifier sourceId,
        int sourceLevel
) {
    public ItemRpgGenerationSourceContext {
        Objects.requireNonNull(sourceKind, "sourceKind");
        Objects.requireNonNull(sourceId, "sourceId");
        if (sourceLevel < 0) {
            throw new IllegalArgumentException("sourceLevel must be non-negative");
        }
    }
}
