package com.streetfood.core.client;
import com.streetfood.core.visual.VisualModelFallback;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
/** The loader adapter supplies native lookup; the missing sentinel is from the current manager. */
public final class ClientModels {
    public static BakedModel resolve(ResourceLocation requested,ResourceLocation fallback,Function<ResourceLocation,BakedModel> lookup){return VisualModelFallback.resolve(requested,fallback,lookup,Minecraft.getInstance().getModelManager().getMissingModel());}
}
