package com.streetfood.core.fireworks;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.Fireworks;

/** Positions correspond to the native fireworks explosion list, including vanilla entries. */
public record RegionalFireworkData(List<Optional<ResourceLocation>> patterns) {
    private static final Codec<Optional<ResourceLocation>> SLOT_CODEC =
            ResourceLocation.CODEC.optionalFieldOf("pattern").codec();

    public static final Codec<RegionalFireworkData> CODEC = SLOT_CODEC
            .listOf(1, Fireworks.MAX_EXPLOSIONS)
            .xmap(RegionalFireworkData::new, RegionalFireworkData::patterns);
    public static final StreamCodec<RegistryFriendlyByteBuf, RegionalFireworkData> STREAM =
            ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public RegionalFireworkData {
        patterns = List.copyOf(patterns);
        if (patterns.isEmpty() || patterns.size() > Fireworks.MAX_EXPLOSIONS) {
            throw new IllegalArgumentException("Invalid regional firework slot count: " + patterns.size());
        }
    }

    public Optional<ResourceLocation> patternAt(int index, int explosionCount) {
        return patterns.size() == explosionCount && index >= 0 && index < explosionCount
                ? patterns.get(index) : Optional.empty();
    }
}
