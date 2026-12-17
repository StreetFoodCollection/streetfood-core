package com.streetfood.core.client;
import com.streetfood.core.visual.RoasterVisualMapping;
import net.minecraft.client.Minecraft;
public final class RoasterVisuals {
    public static volatile RoasterVisualMapping mapping=new RoasterVisualMapping(java.util.Map.of());
    public static RoasterVisualMapping reload(){return mapping=RoasterVisualMapping.load(Minecraft.getInstance().getResourceManager());}
}
