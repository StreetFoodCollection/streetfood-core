package com.streetfood.core.fabric.mixin;

import com.streetfood.core.content.FruitLeavesBlock;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemBlockRenderTypes.class)
abstract class CitrusLeavesRenderLayerMixin {
    @Inject(method = "getChunkRenderType", at = @At("HEAD"), cancellable = true)
    private static void streetfood$citrusCutout(BlockState state, CallbackInfoReturnable<RenderType> result) {
        // The vanilla Fast leaf layer is opaque, but the fruit overlay always needs alpha testing.
        if (state.getBlock() instanceof FruitLeavesBlock) result.setReturnValue(RenderType.cutoutMipped());
    }
}
