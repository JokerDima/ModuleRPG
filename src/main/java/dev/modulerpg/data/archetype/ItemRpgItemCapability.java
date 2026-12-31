package dev.modulerpg.data.archetype;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

/**
 * Machine-readable capabilities used by later combat, tool and interaction systems.
 * These flags describe vanilla item behaviour; they do not implement or override it.
 */
public enum ItemRpgItemCapability {
    MELEE_ATTACK("melee_attack"),
    RANGED_ATTACK("ranged_attack"),
    CHARGE_ATTACK("charge_attack"),
    EXTENDED_REACH("extended_reach"),
    SHIELD_DISRUPTION("shield_disruption"),
    SMASH_ATTACK("smash_attack"),
    PROJECTILE("projectile"),
    CROSSBOW_AMMUNITION("crossbow_ammunition"),
    DISPENSER_PROJECTILE("dispenser_projectile"),
    MINING("mining"),
    DIGGING("digging"),
    TILLING("tilling"),
    SHEARING("shearing"),
    BRUSHING("brushing"),
    FISHING("fishing"),
    IGNITION("ignition"),
    ENTITY_CONTROL("entity_control"),
    MOUNT_CONTROL("mount_control"),
    ENTITY_NAMING("entity_naming"),
    TIMEKEEPING("timekeeping"),
    ZOOM("zoom"),
    SIGNALING("signaling"),
    BUCKET_CONTAINER("bucket_container"),
    LIQUID_CONTAINER("liquid_container"),
    BLOCK_CONTENT_CONTAINER("block_content_container"),
    ENTITY_CONTAINER("entity_container"),
    PARTIAL_STACK_STORAGE("partial_stack_storage"),
    BLOCKING("blocking");

    public static final Codec<ItemRpgItemCapability> CODEC = Codec.STRING.comapFlatMap(
            ItemRpgItemCapability::decode,
            ItemRpgItemCapability::serializedName
    );

    private final String serializedName;

    ItemRpgItemCapability(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }

    private static DataResult<ItemRpgItemCapability> decode(String value) {
        for (ItemRpgItemCapability capability : values()) {
            if (capability.serializedName.equals(value)) {
                return DataResult.success(capability);
            }
        }
        return DataResult.error(() -> "Unknown ModuleRPG item capability: " + value);
    }
}
