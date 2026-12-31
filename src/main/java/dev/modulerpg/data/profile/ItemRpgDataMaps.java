package dev.modulerpg.data.profile;

import dev.modulerpg.ModuleRPG;
import dev.modulerpg.data.archetype.ItemRpgItemArchetype;
import dev.modulerpg.data.definition.RpgDefinitionId;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Data Map types owned by the ModuleRPG item-data domain.
 */
public final class ItemRpgDataMaps {
    public static final DataMapType<Item, ItemRpgProfile> ITEM_PROFILE = DataMapType.builder(
            Identifier.fromNamespaceAndPath(ModuleRPG.MODID, "item_profile"),
            Registries.ITEM,
            ItemRpgProfile.CODEC
    ).synced(ItemRpgProfile.CODEC, false).build();

    public static final DataMapType<Item, ItemRpgItemArchetype> ITEM_ARCHETYPE = DataMapType.builder(
            Identifier.fromNamespaceAndPath(ModuleRPG.MODID, "item_archetype"),
            Registries.ITEM,
            ItemRpgItemArchetype.CODEC
    ).synced(ItemRpgItemArchetype.CODEC, false).build();

    /** Explicit stable mapping; never derive an RPG Definition ID from a Minecraft Item ID. */
    public static final DataMapType<Item, RpgDefinitionId> ITEM_DEFINITION = DataMapType.builder(
            Identifier.fromNamespaceAndPath(ModuleRPG.MODID, "item_definition"),
            Registries.ITEM,
            RpgDefinitionId.CODEC
    ).build();

    private ItemRpgDataMaps() {}

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(ITEM_PROFILE);
        event.register(ITEM_ARCHETYPE);
        event.register(ITEM_DEFINITION);
    }
}
