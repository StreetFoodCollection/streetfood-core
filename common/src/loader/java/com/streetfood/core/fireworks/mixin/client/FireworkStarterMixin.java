package com.streetfood.core.fireworks.mixin.client;

import com.streetfood.core.client.RegionalFireworkStarter;
import com.streetfood.core.fireworks.RegionalFireworkData;
import com.streetfood.core.fireworks.RegionalFireworkPattern;
import com.streetfood.core.fireworks.RegionalFireworks;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.FireworkParticles;
import net.minecraft.client.particle.NoRenderParticle;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FireworkParticles.Starter.class)
abstract class FireworkStarterMixin extends NoRenderParticle implements RegionalFireworkStarter {
    @Shadow private int life;
    @Shadow @Final private List<FireworkExplosion> explosions;
    @Unique private RegionalFireworkData streetfood$patterns;

    protected FireworkStarterMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Override
    public void streetfood$setPatterns(RegionalFireworkData patterns) {
        streetfood$patterns = patterns;
    }

    @Invoker("createParticle")
    public abstract void streetfood$spawnSpark(double x, double y, double z, double vx, double vy, double vz,
            IntList colors, IntList fade, boolean trail, boolean twinkle);

    @Inject(method = "createParticleBall", at = @At("HEAD"), cancellable = true)
    private void streetfood$emitPattern(double speed, int radius, IntList colors, IntList fade, boolean trail,
            boolean twinkle, CallbackInfo callback) {
        var pattern = streetfood$currentPattern();
        if (pattern.isEmpty()) {
            return;
        }

        var settings = Minecraft.getInstance().options.particles().get();
        int planeCount = switch (settings) {
            case ALL -> 3;
            case DECREASED -> 2;
            case MINIMAL -> 1;
        };
        // Same initial half-turn and plane separation as the native Creeper stencil.
        float yaw = random.nextFloat() * (float) Math.PI;
        for (int plane = 0; plane < planeCount; plane++) {
            double angle = yaw + (double) ((float) plane * (float) Math.PI) * 0.034;
            double sin = Math.sin(angle);
            double cos = Math.cos(angle);
            for (var point : pattern.get().points()) {
                double lateral = point.x() * 0.5;
                streetfood$spawnSpark(x, y, z, lateral * cos, point.y() * 0.5, lateral * sin,
                        point.color(), fade, trail, twinkle);
            }
        }
        callback.cancel();
    }

    @Override
    public Optional<RegionalFireworkPattern> streetfood$currentPattern() {
        int index = life / 2;
        if (streetfood$patterns == null || index >= explosions.size()
                || explosions.get(index).shape() != FireworkExplosion.Shape.SMALL_BALL) {
            return Optional.empty();
        }
        return streetfood$patterns.patternAt(index, explosions.size()).flatMap(RegionalFireworks::find);
    }
}
