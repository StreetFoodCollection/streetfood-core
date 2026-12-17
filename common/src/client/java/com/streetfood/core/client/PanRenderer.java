package com.streetfood.core.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.streetfood.core.content.*;
import java.util.function.Function;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
/** Exactly one representative food surface, regardless of output stack count. */
public final class PanRenderer implements BlockEntityRenderer<PanBlockEntity> {
    private final net.minecraft.client.renderer.block.BlockRenderDispatcher dispatcher;
    private final Function<ResourceLocation,BakedModel> models;
    public PanRenderer(BlockEntityRendererProvider.Context context,Function<ResourceLocation,BakedModel> models){this.dispatcher=context.getBlockRenderDispatcher();this.models=models;}
    @Override public void render(PanBlockEntity pan,float partialTick,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var mapping=PanVisuals.mapping;if(pan.state()==PanBlockEntity.State.EMPTY)return;
        var fallback=com.streetfood.core.StreetFoodCore.id("block/pan/fallback");
        var model=mapping==null?fallback:mapping.model(pan.recipeId(),pan.visualPhase());
        pose.pushPose();try{pose.translate(.5,0,.5);pose.mulPose(Axis.YP.rotationDegrees(-90*PanBlock.turns(pan.getBlockState().getValue(PanBlock.FACING))));pose.translate(-.5 + 2/16.0 + PanBlock.CLEARANCE_SHIFT_X,0,-.5 + 1.5/16.0); // Preserve the existing overlay coordinate contract.
        dispatcher.getModelRenderer().renderModel(pose.last(),buffers.getBuffer(RenderType.cutout()),pan.getBlockState(),ClientModels.resolve(model,fallback,models),1,1,1,light,overlay);
        }finally{pose.popPose();}
    }
}
