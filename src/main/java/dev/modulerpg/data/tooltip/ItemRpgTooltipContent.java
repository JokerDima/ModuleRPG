package dev.modulerpg.data.tooltip;

import dev.modulerpg.data.archetype.ItemRpgItemArchetype;
import dev.modulerpg.data.archetype.ItemRpgItemEligibility;
import dev.modulerpg.data.instance.ItemRpgInstanceComponents;
import dev.modulerpg.data.instance.ItemRpgInstanceId;
import dev.modulerpg.data.instance.ItemRpgInstanceState;
import dev.modulerpg.data.profile.ItemRpgDataMaps;
import dev.modulerpg.data.profile.ItemRpgProfile;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

/**
 * Builds the ModuleRPG-only presentation for an individualized RPG item.
 *
 * <p>Data Maps classify potential gear, but only a concrete stack with an
 * Instance ID, Definition ID or transitional instance-state component is
 * treated as an RPG item.</p>
 */
public final class ItemRpgTooltipContent {
    private static final String ROLE_TRANSLATION_PREFIX = "tooltip.modulerpg.role.";
    private static final String CAPABILITY_TRANSLATION_PREFIX = "tooltip.modulerpg.capability.";
    private static final String FAMILY_TRANSLATION_PREFIX = "tooltip.modulerpg.family.value.";

    private ItemRpgTooltipContent() {}

    /** True when this concrete, eligible gear stack carries ModuleRPG instance-owned data. */
    public static boolean isModuleRpgItem(ItemStack stack) {
        // Gear eligibility is authoritative even when a UUID/Definition component
        // is injected by a command or another mod. Ammunition and consumables
        // must never become RPG tooltip items.
        if (!ItemRpgItemEligibility.isEligible(stack)) {
            return false;
        }

        // A server-created identity is an authoritative marker. Do not make
        // client rendering depend on optional Data Map sync having arrived.
        return stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())
                || stack.has(ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get())
                || stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get());
    }

    /**
     * Builds the selected presentation. VANILLA returns no replacement lines,
     * allowing the original Minecraft tooltip to remain untouched.
     */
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

    /** Default concise RPG view: item name, currently stored level and durability. */
    public static List<Component> createSummary(ItemStack stack) {
        if (!isModuleRpgItem(stack)) {
            return List.of();
        }

        List<Component> lines = new ArrayList<>();
        // getHoverName() is the single source for the displayed title. When the
        // affix/suffix naming layer is added, it will compose this component and
        // the RPG rarity style without duplicating vanilla item-name lines.
        lines.add(stack.getHoverName());
        lines.add(Component.translatable("tooltip.modulerpg.summary.header")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));

        ItemRpgInstanceState instanceState = readInstanceState(stack);
        if (instanceState != null) {
            lines.add(Component.translatable(
                    "tooltip.modulerpg.item_level",
                    instanceState.itemLevel()
            ).withStyle(ChatFormatting.GOLD));
        }

        addDurability(lines, stack);
        lines.add(Component.translatable("tooltip.modulerpg.controls")
                .withStyle(ChatFormatting.DARK_GRAY));

        return List.copyOf(lines);
    }

    /**
     * Detailed diagnostic view for the fields that exist today. Static
     * ItemRpgProfile values are explicitly labelled as source profile data,
     * not as effective combat values or the result of a Stat Resolver.
     */
    public static List<Component> createDetailed(ItemStack stack) {
        if (!isModuleRpgItem(stack)) {
            return List.of();
        }

        List<Component> lines = new ArrayList<>();
        lines.add(stack.getHoverName());
        lines.add(Component.translatable("tooltip.modulerpg.detail.header")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));

        var itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (itemId != null) {
            lines.add(Component.translatable(
                    "tooltip.modulerpg.detail.item_id",
                    itemId.toString()
            ).withStyle(ChatFormatting.DARK_GRAY));
        }

        if (stack.has(ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get())) {
            lines.add(Component.translatable(
                    "tooltip.modulerpg.detail.definition_id",
                    stack.get(ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get()).toString()
            ).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())) {
            ItemRpgInstanceId instanceId = stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get());
            lines.add(Component.translatable(
                    "tooltip.modulerpg.detail.instance_id",
                    instanceId.toString()
            ).withStyle(ChatFormatting.DARK_GRAY));
        }

        var itemHolder = stack.getItem().builtInRegistryHolder();
        ItemRpgItemArchetype archetype = itemHolder.getData(ItemRpgDataMaps.ITEM_ARCHETYPE);
        ItemRpgProfile profile = itemHolder.getData(ItemRpgDataMaps.ITEM_PROFILE);

        if (archetype != null) {
            lines.add(Component.translatable("tooltip.modulerpg.detail.archetype_source")
                    .withStyle(ChatFormatting.GRAY));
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

        if (ItemRpgItemEligibility.isPlayerWearableArmor(stack)) {
            lines.add(Component.translatable("tooltip.modulerpg.detail.armor_source")
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable(
                    "tooltip.modulerpg.roles",
                    Component.translatable("tooltip.modulerpg.role.armor")
            ).withStyle(ChatFormatting.GRAY));
        }

        if (profile != null) {
            lines.add(Component.translatable("tooltip.modulerpg.detail.profile_source")
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("tooltip.modulerpg.detail.profile_note")
                    .withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.translatable(
                    "tooltip.modulerpg.profile.base_damage",
                    formatNumber(profile.baseDamage())
            ).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable(
                    "tooltip.modulerpg.profile.attack_speed",
                    formatNumber(profile.attackSpeed())
            ).withStyle(ChatFormatting.GRAY));
        }

        ItemRpgInstanceState instanceState = readInstanceState(stack);
        if (instanceState != null) {
            lines.add(Component.translatable("tooltip.modulerpg.detail.instance_state_source")
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable(
                    "tooltip.modulerpg.item_level",
                    instanceState.itemLevel()
            ).withStyle(ChatFormatting.GOLD));
        }

        if (stack.getMaxDamage() > 0) {
            lines.add(Component.translatable("tooltip.modulerpg.detail.durability_source")
                    .withStyle(ChatFormatting.GRAY));
            addDurability(lines, stack);
        }

        return List.copyOf(lines);
    }

    private static ItemRpgInstanceState readInstanceState(ItemStack stack) {
        return stack.has(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get())
                ? stack.get(ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get())
                : null;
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
