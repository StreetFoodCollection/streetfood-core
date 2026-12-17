package com.streetfood.core.fireworks.mixin.client;

import com.streetfood.core.content.ModContent;
import com.streetfood.core.client.RegionalFireworkStarter;
import com.streetfood.core.fireworks.RegionalFireworks;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FireworkParticles;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(FireworkRocketEntity.class)
abstract class FireworkRocketEntityMixin {
    @Redirect(method = "handleEntityEvent", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;createFireworks(DDDDDDLjava/util/List;)V"))
    private void streetfood$dispatch(Level level, double x, double y, double z, double dx, double dy, double dz,
            List<FireworkExplosion> explosions) {
        var rocket = (FireworkRocketEntity) (Object) this;
        var patterns = rocket.getItem().get(ModContent.REGIONAL_FIREWORK.get());
        if (level instanceof ClientLevel client && patterns != null && !explosions.isEmpty()
                && patterns.patterns().size() == explosions.size()
                && patterns.patterns().stream().flatMap(java.util.Optional::stream)
                        .anyMatch(id -> RegionalFireworks.find(id).isPresent())) {
            var engine = Minecraft.getInstance().particleEngine;
            var starter = new FireworkParticles.Starter(client, x, y, z, dx, dy, dz, engine, explosions);
            ((RegionalFireworkStarter) starter).streetfood$setPatterns(patterns);
            engine.add(starter);
            return;
        }
        level.createFireworks(x, y, z, dx, dy, dz, explosions);
    }
}
