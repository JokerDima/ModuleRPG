package dev.modulerpg.data.instance;

import com.mojang.blaze3d.platform.InputConstants;
import dev.modulerpg.ModuleRPG;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

/** Development-only keyboard triggers for container action network smoke tests. */
@EventBusSubscriber(modid = ModuleRPG.MODID, value = Dist.CLIENT)
public final class ItemRpgInstanceStateClientActionKeyMappings {
    private static final String ENABLE_PROPERTY = "modulerpg.enableNetworkSmokeTests";

    public static final KeyMapping REQUEST_PROBE = new KeyMapping(
            "key.modulerpg.requestprobe",
            InputConstants.KEY_F8,
            KeyMapping.Category.MISC
    );
    public static final KeyMapping REQUEST_STALE_PROBE = new KeyMapping(
            "key.modulerpg.requestprobe_stale",
            InputConstants.KEY_F9,
            KeyMapping.Category.MISC
    );
    public static final KeyMapping REQUEST_INVALID_SLOT_PROBE = new KeyMapping(
            "key.modulerpg.requestprobe_invalid_slot",
            InputConstants.KEY_F10,
            KeyMapping.Category.MISC
    );

    private ItemRpgInstanceStateClientActionKeyMappings() {}

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        if (!Boolean.getBoolean(ENABLE_PROPERTY)) {
            return;
        }

        event.register(REQUEST_PROBE);
        event.register(REQUEST_STALE_PROBE);
        event.register(REQUEST_INVALID_SLOT_PROBE);
    }
}
