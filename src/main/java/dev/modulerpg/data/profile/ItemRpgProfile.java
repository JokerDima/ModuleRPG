package dev.modulerpg.data.profile;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Minimal data-driven RPG profile for a registered item.
 *
 * <p>This M0 prototype only loads and publishes the profile. It does not modify
 * vanilla item attributes or combat behavior.</p>
 */
public record ItemRpgProfile(double baseDamage, double attackSpeed) {
    public static final Codec<ItemRpgProfile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.fieldOf("base_damage").forGetter(ItemRpgProfile::baseDamage),
            Codec.DOUBLE.fieldOf("attack_speed").forGetter(ItemRpgProfile::attackSpeed)
    ).apply(instance, ItemRpgProfile::new));
}
