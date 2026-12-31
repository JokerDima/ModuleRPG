package dev.modulerpg.data.instance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Stable UUIDv7 identity of one individualized RPG item instance.
 *
 * <p>UUIDv7 is constructed according to RFC 9562 because the Java 25 UUID API
 * exposes UUIDv3/v4 factories, but no UUIDv7 factory. The timestamp occupies
 * the high 48 bits; the remaining 74 non-version/non-variant bits are random.
 * Strict monotonic ordering within one millisecond is deliberately not used.</p>
 */
public record ItemRpgInstanceId(UUID value) {
    private static final long MAX_TIMESTAMP = 0xFFFF_FFFF_FFFFL;
    private static final long RANDOM_62_MASK = 0x3FFF_FFFF_FFFF_FFFFL;
    private static final SecureRandom RANDOM = new SecureRandom();

    public static final Codec<ItemRpgInstanceId> CODEC =
            Codec.STRING.comapFlatMap(ItemRpgInstanceId::decode, ItemRpgInstanceId::toString);

    public static final StreamCodec<ByteBuf, ItemRpgInstanceId> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8,
                    ItemRpgInstanceId::toString,
                    ItemRpgInstanceId::parse
            );

    public ItemRpgInstanceId {
        if (value == null) {
            throw new NullPointerException("value");
        }
        if (value.version() != 7 || value.variant() != 2) {
            throw new IllegalArgumentException("Item instance IDs must be IETF-variant UUIDv7 values");
        }
    }

    /** Creates a new UUIDv7 using the current Unix epoch millisecond timestamp. */
    public static ItemRpgInstanceId create() {
        return createAt(System.currentTimeMillis(), RANDOM);
    }

    static ItemRpgInstanceId createAt(long unixTimeMillis, SecureRandom random) {
        if (unixTimeMillis < 0 || unixTimeMillis > MAX_TIMESTAMP) {
            throw new IllegalArgumentException("UUIDv7 timestamp must fit in an unsigned 48-bit value");
        }
        if (random == null) {
            throw new NullPointerException("random");
        }

        long mostSignificantBits = (unixTimeMillis << 16)
                | 0x7000L
                | random.nextInt(1 << 12);
        long leastSignificantBits = 0x8000_0000_0000_0000L
                | (random.nextLong() & RANDOM_62_MASK);

        return new ItemRpgInstanceId(new UUID(mostSignificantBits, leastSignificantBits));
    }

    /** Returns the embedded Unix epoch timestamp, in milliseconds. */
    public long timestampMillis() {
        return value.getMostSignificantBits() >>> 16;
    }

    /** Parses canonical UUID text and rejects every version other than UUIDv7. */
    public static ItemRpgInstanceId parse(String text) {
        if (text == null) {
            throw new NullPointerException("text");
        }

        String normalized = text.toLowerCase(Locale.ROOT);
        UUID parsed = UUID.fromString(normalized);
        if (!parsed.toString().equals(normalized)) {
            throw new IllegalArgumentException("Item instance ID must use canonical UUID text");
        }
        return new ItemRpgInstanceId(parsed);
    }

    private static DataResult<ItemRpgInstanceId> decode(String text) {
        try {
            return DataResult.success(parse(text));
        } catch (IllegalArgumentException | NullPointerException exception) {
            return DataResult.error(() -> "Invalid ModuleRPG item instance ID: " + text);
        }
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
