package com.streetfood.core.client;

import com.streetfood.core.visual.BowlVisualMapping;
import net.minecraft.client.Minecraft;

/** Updated at native model registration on every resource reload; stores IDs, never baked models. */
public final class BowlVisuals {
    public static volatile BowlVisualMapping mapping;
    private BowlVisuals() {}
    public static BowlVisualMapping reload() {
        UncontainedSprites.reload(Minecraft.getInstance().getResourceManager());
        var next=BowlVisualMapping.load(Minecraft.getInstance().getResourceManager());
        mapping=next;return next;
    }
}
