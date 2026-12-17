package com.streetfood.core.neoforge.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.streetfood.core.roasting.RoasterDestruction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(Level.class)
public abstract class RoasterDestructionMixin {
    @WrapMethod(method="destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z")
    private boolean streetfood_core$ownedRemoval(BlockPos pos,boolean drop,Entity source,int depth,Operation<Boolean> original){
        return RoasterDestruction.destroy((Level)(Object)this,pos,drop,()->original.call(pos,drop,source,depth));
    }
}
