package dev.modulerpg.data.archetype;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

/** Broad RPG roles an item can serve; one item may have multiple roles. */
public enum ItemRpgItemRole {
    MELEE_WEAPON("melee_weapon"),
    RANGED_WEAPON("ranged_weapon"),
    TOOL("tool"),
    AMMUNITION("ammunition"),
    THROWABLE("throwable"),
    DEFENSE("defense"),
    UTILITY("utility"),
    NAVIGATION("navigation"),
    TRANSPORT("transport"),
    STORAGE("storage");

    public static final Codec<ItemRpgItemRole> CODEC = Codec.STRING.comapFlatMap(
            ItemRpgItemRole::decode,
            ItemRpgItemRole::serializedName
    );

    private final String serializedName;

    ItemRpgItemRole(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }

    private static DataResult<ItemRpgItemRole> decode(String value) {
        for (ItemRpgItemRole role : values()) {
            if (role.serializedName.equals(value)) {
                return DataResult.success(role);
            }
        }
        return DataResult.error(() -> "Unknown ModuleRPG item role: " + value);
    }
}
