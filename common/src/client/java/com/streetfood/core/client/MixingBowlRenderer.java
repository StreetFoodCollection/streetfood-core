package com.streetfood.core.client;

import com.mojang.blaze3d.vertex.PoseStack;

import com.streetfood.core.StreetFoodCore;
import com.streetfood.core.content.MixingBowlBlockEntity;
import com.streetfood.core.content.ModContent;
import com.streetfood.core.recipe.MixingRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.function.Function;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Renders one full-cavity content surface in the bowl’s local coordinates. */
public final class MixingBowlRenderer implements BlockEntityRenderer<MixingBowlBlockEntity> {
    public static final ResourceLocation CHILI_MODEL = StreetFoodCore.id("block/bowl_chili");
    public static final ResourceLocation ONION_MODEL = StreetFoodCore.id("block/bowl_onion");
    public static final ResourceLocation SALAD_MODEL = StreetFoodCore.id("block/salad_contents");
    public static final ResourceLocation MIXED_MODEL = StreetFoodCore.id("block/bowl_contents/mixed");
    public static final ResourceLocation SPOON_ICON = StreetFoodCore.id("item/wooden_spoon_icon");
    private final BlockRenderDispatcher dispatcher;
    private final Function<ResourceLocation, BakedModel> models;

    public MixingBowlRenderer(BlockEntityRendererProvider.Context context, Function<ResourceLocation, BakedModel> models) {
        this.dispatcher = context.getBlockRenderDispatcher();
        this.models = models;
    }

    @Override
    public void render(MixingBowlBlockEntity bowl, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        var mapping = BowlVisuals.mapping;
        if (mapping == null) return;

        ItemStack product = bowl.result();
        ResourceLocation model;
        if (!product.isEmpty()) {
            model = modelFor(product, mapping);
        } else {
            var ingredients = bowl.contents();
            if (ingredients.isEmpty()) return;
            ItemStack first = ingredients.getFirst();
            if (ingredients.stream().allMatch(stack -> stack.is(first.getItem())
                    && MixingRecipe.isWater(stack) == MixingRecipe.isWater(first))) {
                model = modelFor(first, mapping);
            } else if (ingredients.stream().allMatch(stack -> stack.is(ModContent.CHILI.get())
                    || stack.is(ModContent.ONION.get()))) {
                model = SALAD_MODEL;
            } else {
                model = MIXED_MODEL;
            }
        }

        dispatcher.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()),
            bowl.getBlockState(), ClientModels.resolve(model, mapping.fallback(), models), 1, 1, 1, light, overlay);
    }

    private static ResourceLocation modelFor(ItemStack stack, com.streetfood.core.visual.BowlVisualMapping mapping) {
        return MixingRecipe.isWater(stack) ? mapping.water() : mapping.model(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }
}
