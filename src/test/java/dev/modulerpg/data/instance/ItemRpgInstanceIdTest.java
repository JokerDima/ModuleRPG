package dev.modulerpg.data.instance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import java.security.SecureRandom;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ItemRpgInstanceIdTest {
    @Test
    void generatedIdentityUsesUuidV7AndIetfVariant() {
        ItemRpgInstanceId id = ItemRpgInstanceId.create();

        assertEquals(7, id.value().version());
        assertEquals(2, id.value().variant());
        assertTrue(id.timestampMillis() > 0);
    }

    @Test
    void timestampIsEncodedInTheMostSignificantFortyEightBits() {
        long timestamp = 0x0123_4567_89ABL;
        ItemRpgInstanceId id = ItemRpgInstanceId.createAt(timestamp, new SecureRandom());

        assertEquals(timestamp, id.timestampMillis());
        assertEquals(7, id.value().version());
        assertEquals(2, id.value().variant());
    }

    @Test
    void idsFromTheSameMillisecondRemainDistinctWithoutASequenceCounter() {
        long timestamp = 1_800_000_000_000L;

        ItemRpgInstanceId first = ItemRpgInstanceId.createAt(timestamp, new SecureRandom());
        ItemRpgInstanceId second = ItemRpgInstanceId.createAt(timestamp, new SecureRandom());

        assertNotEquals(first, second);
    }

    @Test
    void codecRoundTripsCanonicalUuidV7Text() {
        ItemRpgInstanceId original = ItemRpgInstanceId.create();
        var encoded = ItemRpgInstanceId.CODEC.encodeStart(JsonOps.INSTANCE, original)
                .result()
                .orElseThrow();
        ItemRpgInstanceId decoded = ItemRpgInstanceId.CODEC.parse(JsonOps.INSTANCE, encoded)
                .result()
                .orElseThrow();

        assertEquals(original, decoded);
    }

    @Test
    void codecRejectsUuidV4() {
        var encoded = new JsonPrimitive(UUID.randomUUID().toString());

        assertTrue(ItemRpgInstanceId.CODEC.parse(JsonOps.INSTANCE, encoded).error().isPresent());
    }

    @Test
    void constructorRejectsUuidV4() {
        assertThrows(IllegalArgumentException.class, () -> new ItemRpgInstanceId(UUID.randomUUID()));
    }

    @Test
    void generatorRejectsTimestampsOutsideUnsignedFortyEightBits() {
        assertThrows(IllegalArgumentException.class,
                () -> ItemRpgInstanceId.createAt(-1, new SecureRandom()));
        assertThrows(IllegalArgumentException.class,
                () -> ItemRpgInstanceId.createAt(0x1_0000_0000_0000L, new SecureRandom()));
    }
}
