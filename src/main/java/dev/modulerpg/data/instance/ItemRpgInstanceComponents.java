package dev.modulerpg.data.instance;

import dev.modulerpg.ModuleRPG;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Persistent and network-synchronized ItemStack data components owned by ModuleRPG.
 */
public final class ItemRpgInstanceComponents {
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ModuleRPG.MODID);

    public static final Supplier<DataComponentType<ItemRpgInstanceState>> ITEM_INSTANCE_STATE =
            COMPONENTS.registerComponentType(
                    "item_instance_state",
                    builder -> builder
                            .persistent(ItemRpgInstanceState.CODEC)
                            .networkSynchronized(ItemRpgInstanceState.STREAM_CODEC)
            );

    private ItemRpgInstanceComponents() {}

    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
    }
}
