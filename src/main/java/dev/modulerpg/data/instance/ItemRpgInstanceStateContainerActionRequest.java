package dev.modulerpg.data.instance;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client intent to increment the state of a probe item in the currently open
 * non-player container. The client sends only a menu slot and an observed
 * level; the server resolves the actor, container, stack and resulting state.
 */
public record ItemRpgInstanceStateContainerActionRequest(int menuSlot, int expectedLevel)
        implements CustomPacketPayload {
    public static final Type<ItemRpgInstanceStateContainerActionRequest> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("modulerpg", "container_item_level_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ItemRpgInstanceStateContainerActionRequest> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    ItemRpgInstanceStateContainerActionRequest::menuSlot,
                    ByteBufCodecs.VAR_INT,
                    ItemRpgInstanceStateContainerActionRequest::expectedLevel,
                    ItemRpgInstanceStateContainerActionRequest::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
