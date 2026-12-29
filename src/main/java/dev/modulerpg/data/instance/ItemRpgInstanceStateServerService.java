package dev.modulerpg.data.instance;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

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

    private static ItemRpgInstanceStateInventoryTransactionResult.Rejected rejected(
            ItemRpgInstanceStateInventoryTransactionResult.Reason reason
    ) {
        return new ItemRpgInstanceStateInventoryTransactionResult.Rejected(reason);
    }
}
