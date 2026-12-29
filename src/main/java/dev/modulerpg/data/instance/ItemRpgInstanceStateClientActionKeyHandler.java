package dev.modulerpg.data.instance;

import dev.modulerpg.ModuleRPG;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Sends development smoke-test intents from key presses, including while a container screen is open. */
@EventBusSubscriber(modid = ModuleRPG.MODID, value = Dist.CLIENT)
public final class ItemRpgInstanceStateClientActionKeyHandler {
    private static final String ENABLE_PROPERTY = "modulerpg.enableNetworkSmokeTests";

    private ItemRpgInstanceStateClientActionKeyHandler() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean(ENABLE_PROPERTY)) {
            return;
        }

        while (ItemRpgInstanceStateClientActionKeyMappings.REQUEST_PROBE.consumeClick()) {
            ItemRpgInstanceStateClientActionCommand.sendRequest(false, false);
        }
        while (ItemRpgInstanceStateClientActionKeyMappings.REQUEST_STALE_PROBE.consumeClick()) {
            ItemRpgInstanceStateClientActionCommand.sendRequest(true, false);
        }
        while (ItemRpgInstanceStateClientActionKeyMappings.REQUEST_INVALID_SLOT_PROBE.consumeClick()) {
            ItemRpgInstanceStateClientActionCommand.sendRequest(false, true);
        }
    }
}
