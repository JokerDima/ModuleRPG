package dev.modulerpg.data.instance;

import com.mojang.blaze3d.platform.InputConstants;
import dev.modulerpg.ModuleRPG;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;

/** Sends development smoke-test intents directly from keyboard input, including while a screen is open. */
@EventBusSubscriber(modid = ModuleRPG.MODID, value = Dist.CLIENT)
public final class ItemRpgInstanceStateClientActionKeyHandler {
    private static final String ENABLE_PROPERTY = "modulerpg.enableNetworkSmokeTests";

    private ItemRpgInstanceStateClientActionKeyHandler() {}

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        if (!Boolean.getBoolean(ENABLE_PROPERTY) || event.getAction() != InputConstants.PRESS) {
            return;
        }

        var keyEvent = event.getKeyEvent();
        if (ItemRpgInstanceStateClientActionKeyMappings.REQUEST_PROBE.matches(keyEvent)) {
            ItemRpgInstanceStateClientActionCommand.sendRequest(false, false);
        } else if (ItemRpgInstanceStateClientActionKeyMappings.REQUEST_STALE_PROBE.matches(keyEvent)) {
            ItemRpgInstanceStateClientActionCommand.sendRequest(true, false);
        } else if (ItemRpgInstanceStateClientActionKeyMappings.REQUEST_INVALID_SLOT_PROBE.matches(keyEvent)) {
            ItemRpgInstanceStateClientActionCommand.sendRequest(false, true);
        }
    }
}
