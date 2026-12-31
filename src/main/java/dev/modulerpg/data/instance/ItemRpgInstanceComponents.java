package dev.modulerpg.data.instance;

import dev.modulerpg.ModuleRPG;
import dev.modulerpg.data.definition.RpgDefinitionId;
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

    /** Provisional M0 state retained for compatibility with the earlier test surface. */
    public static final Supplier<DataComponentType<ItemRpgInstanceState>> ITEM_INSTANCE_STATE =
            COMPONENTS.registerComponentType(
                    "item_instance_state",
                    builder -> builder
                            .persistent(ItemRpgInstanceState.CODEC)
                            .networkSynchronized(ItemRpgInstanceState.STREAM_CODEC)
            );

    /** Stable UUIDv7 identity of one individualized RPG item. */
    public static final Supplier<DataComponentType<ItemRpgInstanceId>> ITEM_INSTANCE_ID =
            COMPONENTS.registerComponentType(
                    "item_instance_id",
                    builder -> builder
                            .persistent(ItemRpgInstanceId.CODEC)
                            .networkSynchronized(ItemRpgInstanceId.STREAM_CODEC)
            );

    /** RPG Definition assigned to this concrete ItemStack instance. */
    public static final Supplier<DataComponentType<RpgDefinitionId>> ITEM_DEFINITION_ID =
            COMPONENTS.registerComponentType(
                    "item_definition_id",
                    builder -> builder
                            .persistent(RpgDefinitionId.CODEC)
                            .networkSynchronized(RpgDefinitionId.STREAM_CODEC)
            );

    private ItemRpgInstanceComponents() {}

    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
    }
}
