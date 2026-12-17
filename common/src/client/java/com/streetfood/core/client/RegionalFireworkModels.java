package com.streetfood.core.client;

import java.util.Objects;
import java.util.function.Function;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;

public final class RegionalFireworkModels {
    private static Function<ResourceLocation, BakedModel> lookup = id -> null;

    private RegionalFireworkModels() {}

    public static void setLookup(Function<ResourceLocation, BakedModel> loaderLookup) {
        lookup = Objects.requireNonNull(loaderLookup);
    }

    public static BakedModel get(ResourceLocation id) {
        return lookup.apply(id);
    }
}
