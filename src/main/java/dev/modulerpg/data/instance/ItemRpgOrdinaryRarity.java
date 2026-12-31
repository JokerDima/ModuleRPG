package dev.modulerpg.data.instance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

/** Ordinary item rarity. Magical, Runic and Unique are separate dimensions/categories. */
public enum ItemRpgOrdinaryRarity {
    COMMON("common", 0),
    UNCOMMON("uncommon", 1),
    RARE("rare", 2),
    MYTHIC("mythic", 3),
    LEGENDARY("legendary", 4);

    public static final Codec<ItemRpgOrdinaryRarity> CODEC = Codec.STRING.comapFlatMap(
            ItemRpgOrdinaryRarity::decode,
            ItemRpgOrdinaryRarity::serializedName
    );

    private final String serializedName;
    private final int networkId;

    ItemRpgOrdinaryRarity(String serializedName, int networkId) {
        this.serializedName = serializedName;
        this.networkId = networkId;
    }

    public String serializedName() {
        return serializedName;
    }

    public int networkId() {
        return networkId;
    }

    public static ItemRpgOrdinaryRarity fromNetworkId(int id) {
        for (ItemRpgOrdinaryRarity rarity : values()) {
            if (rarity.networkId == id) {
                return rarity;
            }
        }
        throw new IllegalArgumentException("Unknown ordinary item rarity network id: " + id);
    }

    private static DataResult<ItemRpgOrdinaryRarity> decode(String value) {
        for (ItemRpgOrdinaryRarity rarity : values()) {
            if (rarity.serializedName.equals(value)) {
                return DataResult.success(rarity);
            }
        }
        return DataResult.error(() -> "Unknown ordinary item rarity: " + value);
    }
}
