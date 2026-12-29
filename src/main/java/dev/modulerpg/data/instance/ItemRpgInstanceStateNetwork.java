package dev.modulerpg.data.instance;

import dev.modulerpg.ModuleRPG;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Registration and server handling for validated Item Instance State actions. */
public final class ItemRpgInstanceStateNetwork {
    private ItemRpgInstanceStateNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(
                ItemRpgInstanceStateContainerActionRequest.TYPE,
                ItemRpgInstanceStateContainerActionRequest.STREAM_CODEC,
                ItemRpgInstanceStateNetwork::handleContainerAction
        );
    }

    private static void handleContainerAction(
            ItemRpgInstanceStateContainerActionRequest request,
            IPayloadContext context
    ) {
        if (!Boolean.getBoolean("modulerpg.enableNetworkSmokeTests")) {
            return;
        }
        if (!(context.player() instanceof ServerPlayer player)) {
            ModuleRPG.LOGGER.warn("[ModuleRPG] Rejected container action without a ServerPlayer sender");
            return;
        }

        ItemRpgInstanceStateInventoryTransactionResult result =
                ItemRpgInstanceStateServerService.adjustOpenContainerItemLevel(
                        player,
                        request.menuSlot(),
                        request.expectedLevel()
                );

        if (result instanceof ItemRpgInstanceStateInventoryTransactionResult.Applied applied) {
            ModuleRPG.LOGGER.info(
                    "[ModuleRPG] Container action applied for {}: menuSlot={}, containerSlot={}, level {} -> {}",
                    player.getName().getString(),
                    request.menuSlot(),
                    applied.sourceSlot(),
                    applied.previousState().itemLevel(),
                    applied.newState().itemLevel()
            );
        } else {
            var rejected = (ItemRpgInstanceStateInventoryTransactionResult.Rejected) result;
            ModuleRPG.LOGGER.info(
                    "[ModuleRPG] Container action rejected for {}: menuSlot={}, expectedLevel={}, reason={}",
                    player.getName().getString(),
                    request.menuSlot(),
                    request.expectedLevel(),
                    rejected.reason()
            );
        }
    }
}
