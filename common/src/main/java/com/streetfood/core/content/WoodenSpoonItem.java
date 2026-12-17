package com.streetfood.core.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Native client mining gate and authoritative ServerPlayerGameMode destruction gate, in both modes. */
public final class WoodenSpoonItem extends Item {
    public WoodenSpoonItem(Properties properties) { super(properties); }

    @Override public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !(state.getBlock() instanceof MixingBowlBlock) && super.canAttackBlock(state, level, pos, player);
    }
}
