package dev.modulerpg.data.archetype;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import net.minecraft.resources.Identifier;

/**
 * Data-driven classification for a registered Minecraft item.
 *
 * <p>Families are namespaced identifiers so other packs and mods can add
 * their own families. Roles and capabilities are intentionally multi-valued:
 * an axe can be both a melee weapon and a tool.</p>
 */
public record ItemRpgItemArchetype(
        Identifier family,
        List<ItemRpgItemRole> roles,
        List<ItemRpgItemCapability> capabilities
) {
    private static final Codec<List<ItemRpgItemRole>> ROLES_CODEC =
            ItemRpgItemRole.CODEC.listOf().validate(values -> validateList(values, "roles", true));

    private static final Codec<List<ItemRpgItemCapability>> CAPABILITIES_CODEC =
            ItemRpgItemCapability.CODEC.listOf().validate(
                    values -> validateList(values, "capabilities", false)
            );

    public static final Codec<ItemRpgItemArchetype> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("family").forGetter(ItemRpgItemArchetype::family),
            ROLES_CODEC.fieldOf("roles").forGetter(ItemRpgItemArchetype::roles),
            CAPABILITIES_CODEC.optionalFieldOf("capabilities", List.of())
                    .forGetter(ItemRpgItemArchetype::capabilities)
    ).apply(instance, ItemRpgItemArchetype::new));

    public ItemRpgItemArchetype {
        Objects.requireNonNull(family, "family");
        roles = immutableDistinct(roles, "roles", true);
        capabilities = immutableDistinct(capabilities, "capabilities", false);
    }

    public boolean hasRole(ItemRpgItemRole role) {
        return roles.contains(Objects.requireNonNull(role, "role"));
    }

    public boolean hasCapability(ItemRpgItemCapability capability) {
        return capabilities.contains(Objects.requireNonNull(capability, "capability"));
    }

    private static <T> DataResult<List<T>> validateList(
            List<T> values,
            String field,
            boolean requireNonEmpty
    ) {
        if (requireNonEmpty && values.isEmpty()) {
            return DataResult.error(() -> field + " must contain at least one value");
        }
        if (new HashSet<>(values).size() != values.size()) {
            return DataResult.error(() -> field + " must not contain duplicate values");
        }
        return DataResult.success(List.copyOf(values));
    }

    private static <T> List<T> immutableDistinct(
            List<T> values,
            String field,
            boolean requireNonEmpty
    ) {
        Objects.requireNonNull(values, field);
        if (requireNonEmpty && values.isEmpty()) {
            throw new IllegalArgumentException(field + " must contain at least one value");
        }
        List<T> copy = List.copyOf(values);
        if (new HashSet<>(copy).size() != copy.size()) {
            throw new IllegalArgumentException(field + " must not contain duplicate values");
        }
        return copy;
    }
}
