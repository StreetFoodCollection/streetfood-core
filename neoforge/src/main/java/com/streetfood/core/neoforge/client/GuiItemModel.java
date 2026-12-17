package com.streetfood.core.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Supplier;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

final class GuiItemModel extends BakedModelWrapper<BakedModel> {
    private final Supplier<BakedModel> icon;

    GuiItemModel(BakedModel model, Supplier<BakedModel> icon) {
        super(model);
        this.icon = icon;
    }

    private BakedModel safeIcon(){var model=icon.get();return model==null||model==net.minecraft.client.Minecraft.getInstance().getModelManager().getMissingModel()?originalModel:model;}

    @Override
    public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
        return (context == ItemDisplayContext.GUI ? safeIcon() : originalModel).applyTransform(context, pose, leftHand);
    }
}
