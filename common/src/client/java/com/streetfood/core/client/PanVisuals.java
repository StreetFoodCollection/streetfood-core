package com.streetfood.core.client;
import com.streetfood.core.visual.PanOverlayMapping;
import net.minecraft.client.Minecraft;
/** IDs only. Native model-loading callbacks replace this mapping on every resource reload. */
public final class PanVisuals {
    public static volatile PanOverlayMapping mapping;
    private PanVisuals() {}
    public static PanOverlayMapping reload(){var next=PanOverlayMapping.load(Minecraft.getInstance().getResourceManager());mapping=next;return next;}
}
