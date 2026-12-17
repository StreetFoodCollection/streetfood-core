package com.streetfood.core.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.streetfood.core.content.VerticalRoasterBlockEntity;
import com.streetfood.core.visual.RoasterVisualMapping;
import java.util.function.Function;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
/** Lower renderer spans two blocks. */
public final class RoasterRenderer implements BlockEntityRenderer<VerticalRoasterBlockEntity> {
    private final net.minecraft.client.renderer.block.BlockRenderDispatcher dispatcher;private final Function<ResourceLocation,BakedModel> models;
    public RoasterRenderer(BlockEntityRendererProvider.Context context,Function<ResourceLocation,BakedModel> models){dispatcher=context.getBlockRenderDispatcher();this.models=models;}
    @Override public boolean shouldRenderOffScreen(VerticalRoasterBlockEntity entity){return true;}
    @Override public void render(VerticalRoasterBlockEntity entity,float partialTick,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(!entity.renderPresent())return;
        pose.pushPose();try{pose.translate(.5,.5,.5);
        pose.mulPose(Axis.YP.rotationDegrees(entity.renderAngle(partialTick)));
        pose.translate(-.5,0,-.5);
        draw(entity,RoasterVisualMapping.ROD,pose,buffers,light,overlay);
        if(entity.renderPhase()>=0)draw(entity,RoasterVisuals.mapping.model(entity.renderVisual(),entity.renderPhase(),entity.renderBucket()),pose,buffers,light,overlay);
        }finally{pose.popPose();}
    }
    private void draw(VerticalRoasterBlockEntity entity,ResourceLocation model,PoseStack pose,MultiBufferSource buffers,int light,int overlay){dispatcher.getModelRenderer().renderModel(pose.last(),buffers.getBuffer(RenderType.cutout()),entity.getBlockState(),ClientModels.resolve(model,model.equals(RoasterVisualMapping.ROD)?model:RoasterVisualMapping.fallback().model(entity.renderPhase(),entity.renderBucket()),models),1,1,1,light,overlay);}
}
