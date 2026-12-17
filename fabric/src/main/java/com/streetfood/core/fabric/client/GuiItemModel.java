package com.streetfood.core.fabric.client;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

final class GuiItemModel extends ForwardingBakedModel {
    private final Supplier<BakedModel> icon;

    GuiItemModel(BakedModel model, Supplier<BakedModel> icon) {
        super(model);
        this.icon = icon;
    }

    private BakedModel safeIcon(){var model=icon.get();return model==null||model==net.minecraft.client.Minecraft.getInstance().getModelManager().getMissingModel()?wrapped:model;}

    @Override
    public net.minecraft.client.renderer.block.model.ItemTransforms getTransforms() {
        var t=wrapped.getTransforms();
        return new net.minecraft.client.renderer.block.model.ItemTransforms(t.thirdPersonLeftHand,t.thirdPersonRightHand,
            t.firstPersonLeftHand,t.firstPersonRightHand,t.head,net.minecraft.client.renderer.block.model.ItemTransform.NO_TRANSFORM,t.ground,t.fixed);
    }

    @Override
    public boolean isVanillaAdapter() { return false; }

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<RandomSource> random, RenderContext context) {
        // Primary model's GUI transform is identity, matching the generated icon model.
        BakedModel selected = context.itemTransformationMode() == ItemDisplayContext.GUI ? safeIcon() : wrapped;
        ((FabricBakedModel) selected).emitItemQuads(stack, random, context);
    }
}
