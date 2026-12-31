package dev.modulerpg.data.instance;

import java.util.Objects;
import net.minecraft.resources.Identifier;

/** Source identity and level input resolved by the acquisition-specific integration. */
public record ItemRpgGenerationSourceContext(
        ItemRpgGenerationSourceKind sourceKind,
        Identifier sourceId,
        int sourceLevel
) {
    public ItemRpgGenerationSourceContext {
        Objects.requireNonNull(sourceKind, "sourceKind");
        Objects.requireNonNull(sourceId, "sourceId");
        if (sourceLevel < 1) {
            throw new IllegalArgumentException("sourceLevel must be positive");
        }
    }
}
