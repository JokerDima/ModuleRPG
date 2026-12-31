package dev.modulerpg.data.instance;

import dev.modulerpg.ModuleRPG;
import dev.modulerpg.data.definition.ItemDefinitionReloadListener;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Prediction;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Converts eligible crafting outputs into independent RPG Item Instances on the server. */
public final class ItemRpgCraftingEventHandler {
    private ItemRpgCraftingEventHandler() {}

    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(player.level() instanceof ServerLevel level)
                || level.isClientSide()
                || !level.getServer().isSameThread()) {
            return;
        }

        ItemStack craftedOutput = event.getCrafting();
        // On CraftingMenu quick-move the vanilla result stack may already be
        // consumed by the transfer before ItemCraftedEvent is posted. The
        // quick-move mixin handles that path before insertion.
        if (craftedOutput == null || craftedOutput.isEmpty()) {
            return;
        }

        ItemRpgItemGenerationService.Result result = ItemRpgItemGenerationService.prepareCrafted(
                level,
                craftedOutput,
                ItemDefinitionReloadListener.getResult(level.getServer().getServerResources().managers())
                        .catalog()
        );

        if (result instanceof ItemRpgItemGenerationService.Skipped) {
            return;
        }
        if (result instanceof ItemRpgItemGenerationService.Rejected rejected) {
            var itemId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(craftedOutput.getItem());
            ModuleRPG.LOGGER.warn(
                    "[ModuleRPG] Crafted eligible item {} was left vanilla: generation rejected ({})",
                    itemId,
                    rejected.reason()
            );
            return;
        }

        ItemRpgItemGenerationService.Prepared prepared =
                (ItemRpgItemGenerationService.Prepared) result;
        ItemStack first = prepared.instances().getFirst();

        // The crafting output stack is already being handed to the player. Keep
        // its ordinary item components and apply only the generated instance data.
        craftedOutput.set(
                ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get(),
                first.get(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())
        );
        craftedOutput.set(
                ItemRpgInstanceComponents.ITEM_DEFINITION_ID.get(),
                prepared.definitionId()
        );
        craftedOutput.set(
                ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get(),
                ItemRpgInstanceState.craftedBaseline()
        );
        craftedOutput.set(DataComponents.MAX_STACK_SIZE, 1);
        craftedOutput.setCount(1);

        // Recipes normally produce one piece of gear. If a custom recipe yields
        // several, preserve every output as its own count-one instance.
        for (int index = 1; index < prepared.instances().size(); index++) {
            ItemStack extra = prepared.instances().get(index);
            player.getInventory().add(extra);
            if (!extra.isEmpty()) {
                player.drop(extra, false, Prediction.SERVER_ONLY);
            }
        }

        ModuleRPG.LOGGER.debug(
                "[ModuleRPG] Crafted RPG gear {} as {} independent instance(s), Definition {}",
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(craftedOutput.getItem()),
                prepared.instances().size(),
                prepared.definitionId()
        );
    }
}
