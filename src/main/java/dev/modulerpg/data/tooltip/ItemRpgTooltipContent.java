package dev.modulerpg.data.tooltip;

import dev.modulerpg.data.archetype.ItemRpgItemEligibility;
import dev.modulerpg.data.instance.ItemRpgInstanceComponents;
import dev.modulerpg.data.instance.ItemRpgInstanceState;
import dev.modulerpg.data.instance.ItemRpgOrdinaryRarity;
import dev.modulerpg.data.profile.ItemRpgDataMaps;
import dev.modulerpg.data.profile.ItemRpgProfile;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Builds the player-facing presentation for an individualized RPG gear item. */
public final class ItemRpgTooltipContent {
    private ItemRpgTooltipContent() {}

    /** Only eligible gear carrying instance-owned ModuleRPG data gets the RPG tooltip. */
    public static boolean isModuleRpgItem(ItemStack stack) {
        if (!ItemRpgItemEligibility.isEligible(stack)) {
            return false;
        }
        return stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())
                || stack.has(ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get())
                || stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get());
    }

    /** VANILLA returns no replacement lines, leaving Minecraft's tooltip untouched. */
    public static List<Component> create(ItemStack stack, ItemRpgTooltipMode mode) {
        if (!isModuleRpgItem(stack) || mode == null || mode == ItemRpgTooltipMode.VANILLA) {
            return List.of();
        }
        return switch (mode) {
            case SUMMARY -> createSummary(stack);
            case DETAILED -> createDetailed(stack);
            case VANILLA -> List.of();
        };
    }

    /** Concise view: name, profile combat values, item level and durability. */
    public static List<Component> createSummary(ItemStack stack) {
        if (!isModuleRpgItem(stack)) {
            return List.of();
        }

        List<Component> lines = new ArrayList<>();
        lines.add(styledItemName(stack));
        addProfileValues(lines, stack);
        addItemLevel(lines, stack);
        addRarity(lines, stack);
        addDurability(lines, stack);
        addControlsHint(lines);
        return List.copyOf(lines);
    }

    /**
     * Expanded player-facing view. It deliberately omits internal identifiers,
     * classification metadata and data-source diagnostics.
     */
    public static List<Component> createDetailed(ItemStack stack) {
        if (!isModuleRpgItem(stack)) {
            return List.of();
        }

        List<Component> lines = new ArrayList<>();
        lines.add(stack.getHoverName());
        lines.add(Component.translatable("tooltip.modulerpg.detail.header")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));

        ItemRpgProfile profile = stack.getItem().builtInRegistryHolder()
                .getData(ItemRpgDataMaps.ITEM_PROFILE);
        if (profile != null) {
            lines.add(Component.translatable("tooltip.modulerpg.detail.profile_note")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        addProfileValues(lines, stack);
        addItemLevel(lines, stack);
        addRarity(lines, stack);
        addDurability(lines, stack);
        addControlsHint(lines);
        return List.copyOf(lines);
    }

    private static void addControlsHint(List<Component> lines) {
        lines.add(Component.translatable("tooltip.modulerpg.controls")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    private static void addProfileValues(List<Component> lines, ItemStack stack) {
        ItemRpgProfile profile = stack.getItem().builtInRegistryHolder()
                .getData(ItemRpgDataMaps.ITEM_PROFILE);
        if (profile == null) {
            return;
        }
        lines.add(Component.translatable(
                "tooltip.modulerpg.profile.base_damage",
                formatNumber(profile.baseDamage())
        ).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(
                "tooltip.modulerpg.profile.attack_speed",
                formatNumber(profile.attackSpeed())
        ).withStyle(ChatFormatting.GRAY));
    }

    private static void addItemLevel(List<Component> lines, ItemStack stack) {
        if (stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get())) {
            ItemRpgInstanceState state = stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get());
            lines.add(Component.translatable(
                    "tooltip.modulerpg.item_level",
                    state.itemLevel()
            ).withStyle(ChatFormatting.GOLD));
        }
    }

    private static void addRarity(List<Component> lines, ItemStack stack) {
        if (!stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get())) {
            return;
        }
        ItemRpgOrdinaryRarity rarity = stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get())
                .ordinaryRarity();
        ChatFormatting color = rarityColor(rarity);
        lines.add(Component.translatable(
                "tooltip.modulerpg.rarity",
                Component.translatable("tooltip.modulerpg.rarity.value." + rarity.serializedName())
        ).withStyle(color));
    }

    private static Component styledItemName(ItemStack stack) {
        if (!stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get())) {
            return stack.getHoverName();
        }
        ItemRpgOrdinaryRarity rarity = stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get())
                .ordinaryRarity();
        return stack.getHoverName().copy().withStyle(rarityColor(rarity));
    }

    private static ChatFormatting rarityColor(ItemRpgOrdinaryRarity rarity) {
        return switch (rarity) {
            case COMMON -> ChatFormatting.GRAY;
            case UNCOMMON -> ChatFormatting.GREEN;
            case RARE -> ChatFormatting.BLUE;
            case MYTHIC -> ChatFormatting.DARK_PURPLE;
            case LEGENDARY -> ChatFormatting.GOLD;
        };
    }

    private static void addDurability(List<Component> lines, ItemStack stack) {
        int maximum = stack.getMaxDamage();
        if (maximum <= 0) {
            return;
        }
        int remaining = Math.max(0, maximum - stack.getDamageValue());
        lines.add(Component.translatable(
                "tooltip.modulerpg.durability",
                remaining,
                maximum
        ).withStyle(ChatFormatting.GRAY));
    }

    private static String formatNumber(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
