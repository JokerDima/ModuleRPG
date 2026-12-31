package dev.modulerpg.mixin;

import dev.modulerpg.ModuleRPG;
import dev.modulerpg.data.definition.ItemDefinitionReloadListener;
import dev.modulerpg.data.instance.ItemRpgInstanceComponents;
import dev.modulerpg.data.instance.ItemRpgItemGenerationService;
import dev.modulerpg.data.instance.ItemRpgInstanceId;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Prediction;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Individualizes the crafting result before vanilla quick-move transfers it
 * into the inventory. ItemCraftedEvent is fired after the transfer and its
 * stack can be a detached/empty source stack on this path, so mutating that
 * event payload is too late to affect the item already inserted.
 */
@Mixin(CraftingMenu.class)
abstract class CraftingMenuQuickMoveMixin {
    /** CraftingMenu's player-inventory range is the 27 main slots plus 9 hotbar slots. */
    @Unique
    private static final int MODULERPG$PLAYER_INVENTORY_SLOTS = 36;

    @Unique
    private boolean modulerpg$pendingShiftCraft;

    @Unique
    private ItemStack modulerpg$originalResult = ItemStack.EMPTY;

    @Unique
    private ItemRpgInstanceId modulerpg$preparedInstanceId;

    @Unique
    private List<ItemStack> modulerpg$extraInstances = List.of();

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void modulerpg$prepareShiftCraft(
            Player player,
            int slotIndex,
            CallbackInfoReturnable<ItemStack> callback
    ) {
        this.modulerpg$clearPending();

        // Slot zero is the crafting result slot in both the 2x2 and 3x3 menus.
        if (slotIndex != 0
                || !(player instanceof ServerPlayer serverPlayer)
                || !(serverPlayer.level() instanceof ServerLevel level)
                || level.isClientSide()
                || !level.getServer().isSameThread()) {
            return;
        }

        CraftingMenu menu = (CraftingMenu) (Object) this;
        Slot resultSlot = menu.getResultSlot();
        ItemStack output = resultSlot.getItem();
        if (output.isEmpty()) {
            return;
        }

        ItemRpgItemGenerationService.Result result = ItemRpgItemGenerationService.prepareCrafted(
                level,
                output,
                ItemDefinitionReloadListener.getResult(level.getServer().getServerResources().managers())
                        .catalog()
        );
        if (!(result instanceof ItemRpgItemGenerationService.Prepared prepared)) {
            return;
        }

        Inventory inventory = serverPlayer.getInventory();
        if (modulerpg$countEmptyCraftingInventorySlots(inventory) < prepared.instances().size()) {
            // Individualized items cannot stack. Do not let vanilla quick-move
            // take the plain output when there is insufficient room for every unit.
            callback.setReturnValue(ItemStack.EMPTY);
            return;
        }

        ItemStack first = prepared.instances().getFirst().copy();
        this.modulerpg$originalResult = output.copy();
        this.modulerpg$preparedInstanceId =
                first.get(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get());
        this.modulerpg$extraInstances = prepared.instances().stream()
                .skip(1)
                .map(ItemStack::copy)
                .toList();
        this.modulerpg$pendingShiftCraft = true;

        // Vanilla now transfers an already-individualized count-one result.
        resultSlot.set(first);
    }

    @Inject(method = "quickMoveStack", at = @At("RETURN"))
    private void modulerpg$finishShiftCraft(
            Player player,
            int slotIndex,
            CallbackInfoReturnable<ItemStack> callback
    ) {
        if (!this.modulerpg$pendingShiftCraft) {
            return;
        }

        try {
            ItemStack moved = callback.getReturnValue();
            boolean committed = moved != null
                    && !moved.isEmpty()
                    && moved.has(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())
                    && this.modulerpg$preparedInstanceId.equals(
                            moved.get(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())
                    );

            if (committed && player instanceof ServerPlayer serverPlayer) {
                for (ItemStack extra : this.modulerpg$extraInstances) {
                    ItemStack remaining = extra.copy();
                    serverPlayer.getInventory().add(remaining);
                    if (!remaining.isEmpty()) {
                        serverPlayer.drop(remaining, false, Prediction.SERVER_ONLY);
                    }
                }
                ModuleRPG.LOGGER.debug(
                        "[ModuleRPG] Shift-crafted RPG gear {} as {} independent instance(s)",
                        net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(moved.getItem()),
                        this.modulerpg$extraInstances.size() + 1
                );
            } else {
                // A failed quick-move must not consume the recipe or leave an
                // uncommitted identity attached to its still-visible result.
                CraftingMenu menu = (CraftingMenu) (Object) this;
                ItemStack current = menu.getResultSlot().getItem();
                if (current.has(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())
                        && this.modulerpg$preparedInstanceId.equals(
                                current.get(ItemRpgInstanceComponents.ITEM_INSTANCE_ID.get())
                        )) {
                    menu.getResultSlot().set(this.modulerpg$originalResult.copy());
                }
            }
        } finally {
            this.modulerpg$clearPending();
        }
    }

    @Unique
    private static int modulerpg$countEmptyCraftingInventorySlots(Inventory inventory) {
        int empty = 0;
        for (int slot = 0; slot < MODULERPG$PLAYER_INVENTORY_SLOTS; slot++) {
            if (inventory.getItem(slot).isEmpty()) {
                empty++;
            }
        }
        return empty;
    }

    @Unique
    private void modulerpg$clearPending() {
        this.modulerpg$pendingShiftCraft = false;
        this.modulerpg$originalResult = ItemStack.EMPTY;
        this.modulerpg$preparedInstanceId = null;
        this.modulerpg$extraInstances = List.of();
    }
}
