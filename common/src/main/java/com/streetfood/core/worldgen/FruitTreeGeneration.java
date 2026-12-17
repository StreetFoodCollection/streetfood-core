package com.streetfood.core.worldgen;

import com.streetfood.core.StreetFoodCore;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Shared identifiers for species placement; distributions and weights live in datapack resources. */
public final class FruitTreeGeneration {
    public record Placement(TagKey<Biome> biomes, ResourceKey<PlacedFeature> feature) { }

    public static final List<Placement> PLACEMENTS = List.of(
        placement("lime", "jungle"), placement("lime", "savanna"),
        placement("lemon", "savanna"), placement("lemon", "forest"));

    private FruitTreeGeneration() { }

    private static Placement placement(String fruit, String region) {
        return new Placement(TagKey.create(Registries.BIOME, StreetFoodCore.id("has_" + fruit + "_tree/" + region)),
            ResourceKey.create(Registries.PLACED_FEATURE, StreetFoodCore.id(fruit + "_tree_" + region)));
    }
}
