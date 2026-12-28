package dev.modulerpg.data.instance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Persistent RPG state attached to one ItemStack.
 *
 * <p>This first schema is deliberately small. Item level is stored as an
 * instance fact, but this type does not yet affect gameplay or combat.</p>
 */
public record ItemRpgInstanceState(int schemaVersion, int itemLevel) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public static final Codec<ItemRpgInstanceState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(CURRENT_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
                    .fieldOf("schema_version")
                    .forGetter(ItemRpgInstanceState::schemaVersion),
            Codec.intRange(1, Integer.MAX_VALUE)
                    .fieldOf("item_level")
                    .forGetter(ItemRpgInstanceState::itemLevel)
    ).apply(instance, ItemRpgInstanceState::new));

    public ItemRpgInstanceState {
        if (schemaVersion != CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException(
                    "Unsupported item instance state schema version: " + schemaVersion
            );
        }
        if (itemLevel < 1) {
            throw new IllegalArgumentException("itemLevel must be positive");
        }
    }

    public static ItemRpgInstanceState atLevel(int itemLevel) {
        return new ItemRpgInstanceState(CURRENT_SCHEMA_VERSION, itemLevel);
    }
}
