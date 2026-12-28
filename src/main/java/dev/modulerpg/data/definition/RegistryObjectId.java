package dev.modulerpg.data.definition;

import com.mojang.serialization.Codec;
import java.util.Objects;
import net.minecraft.resources.Identifier;

/**
 * Identity of an object addressed through a Minecraft registry.
 *
 * <p>This wrapper prevents accidental interchange with RPG definition IDs.</p>
 */
public record RegistryObjectId(Identifier value) {
    public static final Codec<RegistryObjectId> CODEC =
            Identifier.CODEC.xmap(RegistryObjectId::new, RegistryObjectId::value);

    public RegistryObjectId {
        Objects.requireNonNull(value, "value");
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
