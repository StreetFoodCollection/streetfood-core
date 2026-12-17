package com.streetfood.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.streetfood.core.StreetFoodCore;
import com.streetfood.core.content.GrinderBlock;
import com.streetfood.core.content.GrinderBlockEntity;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

/** Static body is rendered by Minecraft. Only the separate three-cuboid crank rotates. */
public final class GrinderRenderer implements BlockEntityRenderer<GrinderBlockEntity> {
    public static final ResourceLocation CRANK_MODEL = StreetFoodCore.id("block/grinder_crank");
    private final BlockRenderDispatcher dispatcher;
    private final Function<ResourceLocation, BakedModel> models;

    public GrinderRenderer(BlockEntityRendererProvider.Context context, Function<ResourceLocation, BakedModel> models) {
        dispatcher = context.getBlockRenderDispatcher();
        this.models = models; // Resolve from current manager on each render, including after F3+T.
    }

    @Override public void render(GrinderBlockEntity grinder, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        float facing = switch (grinder.getBlockState().getValue(GrinderBlock.FACING)) {
            case EAST -> -90; case SOUTH -> -180; case WEST -> -270; default -> 0;
        };
        pose.pushPose();
        pose.translate(0.5, 0, 0.5); // Model pivot (8,0,8) / 16.
        pose.mulPose(Axis.YP.rotationDegrees(facing));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(grinder.crankAngle(partialTick)));
        pose.translate(-0.5, 0, -0.5);
        dispatcher.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()),
                grinder.getBlockState(), ClientModels.resolve(CRANK_MODEL,CRANK_MODEL,models), 1, 1, 1, light, overlay);
        pose.popPose();
        var input = grinder.input();
        if (!input.isEmpty()) {
            // Local position (5.75,11,8): offset from the central shaft. Stable, no bobbing/spin.
            pose.translate(5.75 / 16.0 - 0.5, 11.0 / 16.0, 0);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.scale(0.2F, 0.2F, 0.2F);
            Minecraft.getInstance().getItemRenderer().renderStatic(input, ItemDisplayContext.FIXED,
                    light, overlay, pose, buffers, grinder.getLevel(), 0);
        }
        pose.popPose();
    }
}
