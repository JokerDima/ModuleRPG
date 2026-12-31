package dev.modulerpg.data.archetype;

import dev.modulerpg.data.profile.ItemRpgDataMaps;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Central allowlist for items that may become individualized ModuleRPG gear.
 *
 * <p>Only weapons, tools, shields/defensive equipment and wearable player armor
 * are eligible. Ammunition, thrown consumables and other utility items remain
 * ordinary stackable Minecraft items, even if they have an archetype entry.</p>
 */
public final class ItemRpgItemEligibility {
    private ItemRpgItemEligibility() {}

    public static boolean isEligible(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }

        ItemRpgItemArchetype archetype =
                stack.getItem().builtInRegistryHolder().getData(ItemRpgDataMaps.ITEM_ARCHETYPE);
        if (archetype != null && (
                archetype.hasRole(ItemRpgItemRole.MELEE_WEAPON)
                        || archetype.hasRole(ItemRpgItemRole.RANGED_WEAPON)
                        || archetype.hasRole(ItemRpgItemRole.TOOL)
                        || archetype.hasRole(ItemRpgItemRole.DEFENSE)
        )) {
            return true;
        }

        return isPlayerWearableArmor(stack);
    }

    /** True for the four player armor slots; horse/wolf/body equipment is excluded. */
    public static boolean isPlayerWearableArmor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable == null) {
            return false;
        }

        return switch (equippable.slot()) {
            case HEAD, CHEST, LEGS, FEET -> true;
            default -> false;
        };
    }
}
