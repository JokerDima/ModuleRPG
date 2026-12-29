package dev.modulerpg.data.instance;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * Public server-authoritative entry point for Item Instance State mutations.
 *
 * <p>All gameplay integrations must call this facade rather than the
 * package-private mutation and inventory primitives. It rejects calls that
 * are not executing on the owning Minecraft server thread.</p>
 */
public final class ItemRpgInstanceStateServerService {
    private ItemRpgInstanceStateServerService() {}

    /**
     * Adjusts one item in a player's inventory on the authoritative server thread.
     *
     * @param player server player whose inventory is being changed
     * @param sourceSlot inventory slot containing the source stack
     * @param delta signed level adjustment
     * @return the transaction result; invalid actor/thread calls are rejected
     */
    public static ItemRpgInstanceStateInventoryTransactionResult adjustPlayerInventoryItemLevel(
            ServerPlayer player,
            int sourceSlot,
            int delta
    ) {
        if (player == null) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.INVALID_PLAYER);
        }

        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.INVALID_PLAYER);
        }
        var server = serverLevel.getServer();
        if (!server.isSameThread()) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.NOT_SERVER_THREAD);
        }

        return ItemRpgInstanceStateInventoryTransactionService.adjustItemLevel(
                player.getInventory(),
                sourceSlot,
                delta
        );
    }

    /**
     * Applies the development action to a slot in the player's currently open
     * non-player container. The server resolves the menu, backing Container and
     * backing slot; none of those objects are accepted from the client.
     *
     * <p>The observed level is an optimistic concurrency check only. The
     * resulting level is always computed by the server.</p>
     */
    public static ItemRpgInstanceStateInventoryTransactionResult adjustOpenContainerItemLevel(
            ServerPlayer player,
            int menuSlot,
            int expectedLevel
    ) {
        if (player == null) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.INVALID_PLAYER);
        }

        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.INVALID_PLAYER);
        }
        var server = serverLevel.getServer();
        if (!server.isSameThread()) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.NOT_SERVER_THREAD);
        }

        AbstractContainerMenu menu = player.containerMenu;
        if (menu == null || menu == player.inventoryMenu || !menu.stillValid(player)) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.INVALID_MENU);
        }
        if (menuSlot < 0 || menuSlot >= menu.slots.size()) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.INVALID_MENU_SLOT);
        }

        Slot slot = menu.getSlot(menuSlot);
        if (slot.container == player.getInventory()) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.PLAYER_INVENTORY_SLOT);
        }
        if (!slot.hasItem()) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.EMPTY_SOURCE);
        }

        var component = ItemRpgInstanceComponents.ITEM_INSTANCE_STATE.get();
        if (!slot.getItem().has(component)) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.MISSING_STATE);
        }
        if (slot.getItem().get(component).itemLevel() != expectedLevel) {
            return rejected(ItemRpgInstanceStateInventoryTransactionResult.Reason.STALE_STATE);
        }

        return ItemRpgInstanceStateInventoryTransactionService.adjustItemLevel(
                slot.container,
                slot.getContainerSlot(),
                1
        );
    }

    private static ItemRpgInstanceStateInventoryTransactionResult.Rejected rejected(
            ItemRpgInstanceStateInventoryTransactionResult.Reason reason
    ) {
        return new ItemRpgInstanceStateInventoryTransactionResult.Rejected(reason);
    }
}
