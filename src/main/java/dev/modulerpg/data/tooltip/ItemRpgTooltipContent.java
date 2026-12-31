package dev.modulerpg.data.tooltip;

import dev.modulerpg.data.archetype.ItemRpgItemArchetype;
import dev.modulerpg.data.instance.ItemRpgInstanceComponents;
import dev.modulerpg.data.instance.ItemRpgInstanceState;
import dev.modulerpg.data.profile.ItemRpgDataMaps;
import dev.modulerpg.data.profile.ItemRpgProfile;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

/**
 * Builds the ModuleRPG-owned section appended to an item's normal Minecraft tooltip.
 *
 * <p>An item is considered ModuleRPG-related when it has an RPG archetype,
 * an RPG profile, or an Item Instance State component.</p>
 */
public final class ItemRpgTooltipContent {
    private static final String ROLE_TRANSLATION_PREFIX = "tooltip.modulerpg.role.";
    private static final String CAPABILITY_TRANSLATION_PREFIX = "tooltip.modulerpg.capability.";
    private static final String FAMILY_TRANSLATION_PREFIX = "tooltip.modulerpg.family.value.";

    private ItemRpgTooltipContent() {}

    /**
     * Creates only ModuleRPG-owned tooltip lines. An empty result means that the
     * stack is not associated with ModuleRPG and its vanilla tooltip is left alone.
     */
    public static List<Component> create(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return List.of();
        }

        var itemHolder = stack.getItem().builtInRegistryHolder();
        ItemRpgItemArchetype archetype = itemHolder.getData(ItemRpgDataMaps.ITEM_ARCHETYPE);
        ItemRpgProfile profile = itemHolder.getData(ItemRpgDataMaps.ITEM_PROFILE);
        ItemRpgInstanceState instanceState = stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get())
                ? stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get())
                : null;

        if (archetype == null && profile == null && instanceState == null) {
            return List.of();
        }

        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("tooltip.modulerpg.header")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));

        if (archetype != null) {
            String familyKey = FAMILY_TRANSLATION_PREFIX
                    + archetype.family().toString().replace(':', '.').replace('/', '.');
            lines.add(Component.translatable(
                    "tooltip.modulerpg.family",
                    Component.translatable(familyKey)
            ).withStyle(ChatFormatting.GRAY));

            if (!archetype.roles().isEmpty()) {
                lines.add(Component.translatable(
                        "tooltip.modulerpg.roles",
                        joinTranslations(archetype.roles().stream()
                                .map(role -> ROLE_TRANSLATION_PREFIX + role.serializedName())
                                .toList())
                ).withStyle(ChatFormatting.GRAY));
            }

            if (!archetype.capabilities().isEmpty()) {
                lines.add(Component.translatable(
                        "tooltip.modulerpg.capabilities",
                        joinTranslations(archetype.capabilities().stream()
                                .map(capability -> CAPABILITY_TRANSLATION_PREFIX + capability.serializedName())
                                .toList())
                ).withStyle(ChatFormatting.GRAY));
            }
        }

        if (profile != null) {
            lines.add(Component.translatable(
                    "tooltip.modulerpg.profile.base_damage",
                    formatNumber(profile.baseDamage())
            ).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable(
                    "tooltip.modulerpg.profile.attack_speed",
                    formatNumber(profile.attackSpeed())
            ).withStyle(ChatFormatting.GRAY));
        }

        if (instanceState != null) {
            lines.add(Component.translatable(
                    "tooltip.modulerpg.item_level",
                    instanceState.itemLevel()
            ).withStyle(ChatFormatting.GOLD));
        }

        return List.copyOf(lines);
    }

    private static Component joinTranslations(List<String> translationKeys) {
        MutableComponent result = Component.empty();
        for (int index = 0; index < translationKeys.size(); index++) {
            if (index > 0) {
                result.append(Component.literal(", "));
            }
            result.append(Component.translatable(translationKeys.get(index)));
        }
        return result;
    }

    private static String formatNumber(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
