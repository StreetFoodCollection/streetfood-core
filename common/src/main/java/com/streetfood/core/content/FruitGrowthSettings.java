package com.streetfood.core.content;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Shared species settings. The leaf blockstate keeps the same four serialized ages for all species. */
public record FruitGrowthSettings(int ripeAge, int growthChanceDivisor, int yield) {
    public static final int MAX_AGE = 3;
    public static final FruitGrowthSettings DEFAULT = new FruitGrowthSettings(3, 4, 1);
    public static final Codec<FruitGrowthSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.intRange(1, MAX_AGE).fieldOf("ripe_age").forGetter(FruitGrowthSettings::ripeAge),
        Codec.intRange(1, Integer.MAX_VALUE).fieldOf("growth_chance_divisor").forGetter(FruitGrowthSettings::growthChanceDivisor),
        Codec.intRange(1, 64).fieldOf("yield").forGetter(FruitGrowthSettings::yield)
    ).apply(instance, FruitGrowthSettings::new));

    public FruitGrowthSettings {
        if (ripeAge < 1 || ripeAge > MAX_AGE || growthChanceDivisor < 1 || yield < 1 || yield > 64) {
            throw new IllegalArgumentException("Invalid fruit growth settings");
        }
    }
}
