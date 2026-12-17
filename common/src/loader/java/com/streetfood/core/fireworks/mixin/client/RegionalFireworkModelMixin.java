package com.streetfood.core.fireworks.mixin.client;

import com.streetfood.core.client.RegionalFireworkModels;
import com.streetfood.core.fireworks.RegionalFireworks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemRenderer.class)
abstract class RegionalFireworkModelMixin {
    @Inject(method = "getModel", at = @At("RETURN"), cancellable = true)
    private void streetfood$starModel(ItemStack stack, Level level, LivingEntity entity, int seed,
            CallbackInfoReturnable<BakedModel> callback) {
        if (!stack.is(Items.FIREWORK_STAR)) {
            return;
        }
        RegionalFireworks.starPatternId(stack).flatMap(RegionalFireworks::find)
                .flatMap(pattern -> pattern.starModel()).ifPresent(id -> {
                    var models = Minecraft.getInstance().getModelManager();
                    var model = RegionalFireworkModels.get(id);
                    if (model != null && model != models.getMissingModel()) {
                        callback.setReturnValue(model);
                    }
                });
    }
}
