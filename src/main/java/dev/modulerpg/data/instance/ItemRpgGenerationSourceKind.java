package dev.modulerpg.data.instance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

/** Supported source identities for configurable non-craft generation rules. */
public enum ItemRpgGenerationSourceKind {
    LOOT_TABLE("loot_table"),
    ENTITY_DROP("entity_drop"),
    CONTAINER("container"),
    SMITHING("smithing"),
    SMELTING("smelting");

    public static final Codec<ItemRpgGenerationSourceKind> CODEC = Codec.STRING.comapFlatMap(
            ItemRpgGenerationSourceKind::decode,
            ItemRpgGenerationSourceKind::serializedName
    );

    private final String serializedName;

    ItemRpgGenerationSourceKind(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }

    private static DataResult<ItemRpgGenerationSourceKind> decode(String value) {
        for (ItemRpgGenerationSourceKind kind : values()) {
            if (kind.serializedName.equals(value)) {
                return DataResult.success(kind);
            }
        }
        return DataResult.error(() -> "Unknown RPG item generation source kind: " + value);
    }
}
