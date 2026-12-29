package dev.modulerpg.data.instance;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.math.BigDecimal;

/**
 * Persistent RPG state attached to one ItemStack.
 *
 * <p>This first schema is deliberately small. Item level is stored as an
 * instance fact, but this type does not yet affect gameplay or combat.</p>
 */
public record ItemRpgInstanceState(int schemaVersion, int itemLevel) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    private static final Codec<Integer> STRICT_INTEGER = new Codec<>() {
        @Override
        public <T> DataResult<Pair<Integer, T>> decode(DynamicOps<T> ops, T input) {
            return ops.getNumberValue(input).flatMap(number -> {
                try {
                    int value = new BigDecimal(number.toString()).intValueExact();
                    return DataResult.success(Pair.of(value, input));
                } catch (NumberFormatException | ArithmeticException exception) {
                    return DataResult.error(() -> "Expected an exact 32-bit integer, got: " + number);
                }
            });
        }

        @Override
        public <T> DataResult<T> encode(Integer input, DynamicOps<T> ops, T prefix) {
            return DataResult.success(ops.createInt(input));
        }
    };

    public static final Codec<ItemRpgInstanceState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            STRICT_INTEGER
                    .comapFlatMap(
                            version -> version == CURRENT_SCHEMA_VERSION
                                    ? DataResult.success(version)
                                    : DataResult.error(() -> "Unsupported item instance state schema version: " + version),
                            version -> version
                    )
                    .fieldOf("schema_version")
                    .forGetter(ItemRpgInstanceState::schemaVersion),
            STRICT_INTEGER
                    .comapFlatMap(
                            level -> level >= 1
                                    ? DataResult.success(level)
                                    : DataResult.error(() -> "item_level must be positive"),
                            level -> level
                    )
                    .fieldOf("item_level")
                    .forGetter(ItemRpgInstanceState::itemLevel)
    ).apply(instance, ItemRpgInstanceState::new));

    /**
     * Network projection for the currently supported schema.
     *
     * <p>The schema version is implicit in this wire format. A future schema
     * change must version or replace this codec before changing its payload.</p>
     */
    public static final StreamCodec<ByteBuf, ItemRpgInstanceState> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    ItemRpgInstanceState::itemLevel,
                    ItemRpgInstanceState::atLevel
            );

    public ItemRpgInstanceState {
        if (schemaVersion != CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException(
                    "Unsupported item instance state schema version: " + schemaVersion
            );
        }
        if (itemLevel < 1) {
            throw new IllegalArgumentException("itemLevel must be positive");
        }
    }

    public static ItemRpgInstanceState atLevel(int itemLevel) {
        return new ItemRpgInstanceState(CURRENT_SCHEMA_VERSION, itemLevel);
    }
}
