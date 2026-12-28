package dev.modulerpg.data.profile;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Minimal data-driven RPG profile for a registered item.
 *
 * <p>This M0 prototype only loads and publishes the profile. It does not modify
 * vanilla item attributes or combat behavior.</p>
 */
public record ItemRpgProfile(double baseDamage, double attackSpeed) {
    public ItemRpgProfile {
        if (!Double.isFinite(baseDamage) || baseDamage < 0.0) {
            throw new IllegalArgumentException("baseDamage must be finite and non-negative");
        }
        if (!Double.isFinite(attackSpeed) || attackSpeed <= 0.0) {
            throw new IllegalArgumentException("attackSpeed must be finite and positive");
        }
    }

    private static final Codec<Double> NON_NEGATIVE_FINITE = Codec.DOUBLE.validate(value ->
            Double.isFinite(value) && value >= 0.0
                    ? DataResult.success(value)
                    : DataResult.error(() -> "Expected a finite non-negative number"));

    private static final Codec<Double> POSITIVE_FINITE = Codec.DOUBLE.validate(value ->
            Double.isFinite(value) && value > 0.0
                    ? DataResult.success(value)
                    : DataResult.error(() -> "Expected a finite positive number"));

    public static final Codec<ItemRpgProfile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            NON_NEGATIVE_FINITE.fieldOf("base_damage").forGetter(ItemRpgProfile::baseDamage),
            POSITIVE_FINITE.fieldOf("attack_speed").forGetter(ItemRpgProfile::attackSpeed)
    ).apply(instance, ItemRpgProfile::new));
}
