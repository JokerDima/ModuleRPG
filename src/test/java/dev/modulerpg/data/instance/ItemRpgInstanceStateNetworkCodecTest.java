package dev.modulerpg.data.instance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import net.minecraft.network.codec.ByteBufCodecs;
import org.junit.jupiter.api.Test;

final class ItemRpgInstanceStateNetworkCodecTest {
    @Test
    void streamCodecRoundTripsCurrentSchemaPayload() {
        var buffer = Unpooled.buffer();
        try {
            ItemRpgInstanceState expected = ItemRpgInstanceState.atLevel(37);
            ItemRpgInstanceState.STREAM_CODEC.encode(buffer, expected);
            ItemRpgInstanceState actual = ItemRpgInstanceState.STREAM_CODEC.decode(buffer);
            assertEquals(expected, actual);
        } finally {
            buffer.release();
        }
    }

    @Test
    void streamCodecRejectsNonPositiveLevel() {
        var buffer = Unpooled.buffer();
        try {
            ByteBufCodecs.VAR_INT.encode(buffer, 0);
            assertThrows(IllegalArgumentException.class,
                    () -> ItemRpgInstanceState.STREAM_CODEC.decode(buffer));
        } finally {
            buffer.release();
        }
    }
}
