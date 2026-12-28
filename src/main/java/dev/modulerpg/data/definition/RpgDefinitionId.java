package dev.modulerpg.data.definition;

import com.mojang.serialization.Codec;
import java.util.Objects;
import net.minecraft.resources.Identifier;

/**
 * Stable identity of an RPG-owned definition.
 *
 * <p>This is intentionally distinct from a Minecraft registry object ID,
 * even when both identifiers have the same textual value.</p>
 */
public record RpgDefinitionId(Identifier value) {
    public static final Codec<RpgDefinitionId> CODEC =
            Identifier.CODEC.xmap(RpgDefinitionId::new, RpgDefinitionId::value);

    public RpgDefinitionId {
        Objects.requireNonNull(value, "value");
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
