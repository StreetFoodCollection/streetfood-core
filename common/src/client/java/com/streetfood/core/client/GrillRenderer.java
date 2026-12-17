package com.streetfood.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.streetfood.core.content.GrillBlockEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class GrillRenderer implements BlockEntityRenderer<GrillBlockEntity> {
    private static final float ITEM_SCALE = 0.375F;
    private static final float GRATE_TOP = 2 / 16.0F;
    private static final float SURFACE_CLEARANCE = 0.001F;
    private static final Direction[] DIRECTIONS = Direction.values();
    private final Map<BakedModel, Float> supportDepths = new WeakHashMap<>();
    private final ItemRenderer itemRenderer;

    public GrillRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(GrillBlockEntity grill, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        int seed = (int) grill.getBlockPos().asLong();
        // Match GrillBlock's hit order: west/east within the north row, then the south row.
        for (int slot = 0; slot < 4; slot++) {
            ItemStack stack = grill.item(slot);
            if (stack.isEmpty()) continue;

            float x = slot % 2 == 0 ? 0.25F : 0.75F;
            float z = slot < 2 ? 0.25F : 0.75F;
            BakedModel model = itemRenderer.getModel(stack, grill.getLevel(), null, seed + slot);
            float height = GRATE_TOP + SURFACE_CLEARANCE + ITEM_SCALE * supportDepths.computeIfAbsent(model,
                    GrillRenderer::supportDepth);
            pose.pushPose();
            try {
                pose.translate(x, height, z);
                pose.mulPose(Axis.XP.rotationDegrees(90.0F));
                pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
                itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers,
                        grill.getLevel(), seed + slot);
            } finally {
                pose.popPose();
            }
        }
    }

    private static float supportDepth(BakedModel model) {
        // ItemRenderer applies FIXED and centers the model before our 90-degree X rotation,
        // which turns positive model Z into downward world Y.
        var fixed = new PoseStack();
        model.getTransforms().getTransform(ItemDisplayContext.FIXED).apply(false, fixed);
        fixed.translate(-0.5F, -0.5F, -0.5F);
        Matrix4f transform = fixed.last().pose();
        RandomSource random = RandomSource.create(42);
        var position = new Vector3f();
        float depth = maxDepth(model, null, random, transform, position, Float.NEGATIVE_INFINITY);
        for (Direction direction : DIRECTIONS) {
            depth = maxDepth(model, direction, random, transform, position, depth);
        }
        // Custom item renderers may expose no baked quads. Use generated-item depth in that case.
        return Float.isFinite(depth) ? depth : 0.5F / 16;
    }

    private static float maxDepth(BakedModel model, Direction face, RandomSource random, Matrix4f transform,
                                  Vector3f position, float depth) {
        random.setSeed(42);
        for (BakedQuad quad : model.getQuads(null, face, random)) {
            int[] vertices = quad.getVertices();
            int stride = vertices.length / 4;
            for (int index = 0; index < vertices.length; index += stride) {
                transform.transformPosition(position.set(Float.intBitsToFloat(vertices[index]),
                        Float.intBitsToFloat(vertices[index + 1]), Float.intBitsToFloat(vertices[index + 2])));
                depth = Math.max(depth, position.z);
            }
        }
        return depth;
    }
}
