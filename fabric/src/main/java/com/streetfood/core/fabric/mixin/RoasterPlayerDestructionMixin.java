package com.streetfood.core.fabric.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.streetfood.core.roasting.RoasterPlayerDestruction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(ServerPlayerGameMode.class)
public abstract class RoasterPlayerDestructionMixin {
    @Shadow @Final protected ServerPlayer player;
    @WrapMethod(method="destroyBlock(Lnet/minecraft/core/BlockPos;)Z")
    private boolean streetfood_core$player(BlockPos pos,Operation<Boolean> original){return RoasterPlayerDestruction.destroy(player,pos,()->original.call(pos));}
    @WrapOperation(method="destroyBlock(Lnet/minecraft/core/BlockPos;)Z",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private boolean streetfood_core$commit(ServerLevel level,BlockPos pos,boolean moving,Operation<Boolean> original){return RoasterPlayerDestruction.remove(player,pos,player.hasCorrectToolForDrops(level.getBlockState(pos)),()->original.call(level,pos,moving));}
}
