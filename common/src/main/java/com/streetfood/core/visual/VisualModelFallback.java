package com.streetfood.core.visual;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
/** Resolve afresh every frame/reload. Native missing model remains the final visible fallback. */
public final class VisualModelFallback {
    public static <T> T resolve(ResourceLocation requested,ResourceLocation fallback,Function<ResourceLocation,T> lookup,T missing){
        Objects.requireNonNull(missing,"Native missing model");
        T model=lookup.apply(requested);
        if(model!=null&&model!=missing)return model;
        if(!requested.equals(fallback)){model=lookup.apply(fallback);if(model!=null&&model!=missing)return model;}
        return missing;
    }
}
