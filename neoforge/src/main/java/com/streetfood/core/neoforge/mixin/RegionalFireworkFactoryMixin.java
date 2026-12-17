package com.streetfood.core.neoforge.mixin;

import com.streetfood.core.client.RegionalFireworkStarter;
import net.minecraft.client.particle.FireworkParticles;
import net.minecraft.world.item.component.FireworkExplosion;
import net.neoforged.neoforge.client.FireworkShapeFactoryRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(FireworkParticles.Starter.class)
abstract class RegionalFireworkFactoryMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/neoforged/neoforge/client/FireworkShapeFactoryRegistry;get(Lnet/minecraft/world/item/component/FireworkExplosion$Shape;)Lnet/neoforged/neoforge/client/FireworkShapeFactoryRegistry$Factory;"))
    private FireworkShapeFactoryRegistry.Factory streetfood$regionalFactory(FireworkExplosion.Shape shape) {
        var starter = (RegionalFireworkStarter) this;
        return starter.streetfood$currentPattern().isPresent() ? null : FireworkShapeFactoryRegistry.get(shape);
    }
}
