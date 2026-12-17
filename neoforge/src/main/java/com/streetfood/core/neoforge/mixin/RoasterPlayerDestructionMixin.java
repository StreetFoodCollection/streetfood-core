package com.streetfood.core.neoforge.mixin;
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
    @WrapOperation(method="destroyBlock(Lnet/minecraft/core/BlockPos;)Z",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerPlayerGameMode;removeBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)Z"))
    private boolean streetfood_core$commit(ServerPlayerGameMode mode,BlockPos pos,net.minecraft.world.level.block.state.BlockState state,boolean harvest,Operation<Boolean> original){return RoasterPlayerDestruction.remove(player,pos,harvest,()->original.call(mode,pos,state,harvest));}
}
