package com.streetfood.core.worldgen;

import com.streetfood.core.StreetFoodCore;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Registry references only; all patch/placement settings are shared datapack data. */
public final class WildCropGeneration {
    public static final GenerationStep.Decoration STEP = GenerationStep.Decoration.VEGETAL_DECORATION;
    public static final TagKey<Biome> RICE_BIOMES = TagKey.create(Registries.BIOME, StreetFoodCore.id("has_wild_rice"));
    public static final ResourceKey<PlacedFeature> RICE_PATCH =
            ResourceKey.create(Registries.PLACED_FEATURE, StreetFoodCore.id("wild_rice_patch"));
    public static final List<Distribution> DISTRIBUTIONS = List.of(distribution("chili"), distribution("onion"),
            distribution("corn"), distribution("pineapple"), distribution("garlic"), distribution("cilantro"), distribution("hibiscus"));

    private WildCropGeneration() { }

    public record Distribution(TagKey<Biome> primary, TagKey<Biome> secondary,
            ResourceKey<PlacedFeature> primaryFeature, ResourceKey<PlacedFeature> secondaryFeature) { }

    private static Distribution distribution(String crop) {
        return new Distribution(
                TagKey.create(Registries.BIOME, StreetFoodCore.id("has_wild_" + crop + "/primary")),
                TagKey.create(Registries.BIOME, StreetFoodCore.id("has_wild_" + crop + "/secondary")),
                ResourceKey.create(Registries.PLACED_FEATURE, StreetFoodCore.id("wild_" + crop + "_primary")),
                ResourceKey.create(Registries.PLACED_FEATURE, StreetFoodCore.id("wild_" + crop + "_secondary")));
    }
}
