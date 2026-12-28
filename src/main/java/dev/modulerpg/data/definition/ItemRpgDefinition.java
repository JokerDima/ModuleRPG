package dev.modulerpg.data.definition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.modulerpg.data.profile.ItemRpgProfile;
import java.util.Objects;

/**
 * Standalone RPG definition that associates an RPG identity with a Minecraft
 * item registry object and its typed profile.
 *
 * <p>This is a data model only. It does not register a datapack registry,
 * load resources, or alter item behavior.</p>
 */
public record ItemRpgDefinition(
        RpgDefinitionId id,
        RegistryObjectId item,
        ItemRpgProfile profile
) {
    public static final Codec<ItemRpgDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RpgDefinitionId.CODEC.fieldOf("id").forGetter(ItemRpgDefinition::id),
            RegistryObjectId.CODEC.fieldOf("item").forGetter(ItemRpgDefinition::item),
            ItemRpgProfile.CODEC.fieldOf("profile").forGetter(ItemRpgDefinition::profile)
    ).apply(instance, ItemRpgDefinition::new));

    public ItemRpgDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(profile, "profile");
    }
}
