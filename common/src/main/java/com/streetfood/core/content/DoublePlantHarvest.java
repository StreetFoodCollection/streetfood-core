package com.streetfood.core.content;

import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** The two corn plants share lower-owned loot. Keep tool/explosion context when the top is hit. */
final class DoublePlantHarvest {
    private DoublePlantHarvest() { }

    private static BlockState lower(Level level, BlockPos pos, BlockState state) {
        if (state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) != DoubleBlockHalf.UPPER) return null;
        BlockState below = level.getBlockState(pos.below());
        return below.is(state.getBlock()) && below.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? below : null;
    }

    static void beforePlayerBreak(Level level, BlockPos pos, BlockState state, Player player) {
        if (level.isClientSide) return;
        BlockState below = lower(level, pos, state);
        if (below == null) return;
        if (!player.isCreative()) Block.dropResources(below, level, pos.below(), null, player, player.getMainHandItem());
        // The game mode removes the clicked upper block next. Keep it in place until then,
        // so its normal destroy callback still runs; do not recursively harvest its neighbor.
        level.setBlock(pos.below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    static boolean redirectExplosion(Level level, BlockPos pos, BlockState state, Explosion explosion,
            BiConsumer<ItemStack, BlockPos> drops) {
        if (explosion.getBlockInteraction() == Explosion.BlockInteraction.TRIGGER_BLOCK) return false;
        BlockState below = lower(level, pos, state);
        if (below == null) return false;
        // Skip intermediate shape updates: Level.setBlock strips SUPPRESS_DROPS before
        // propagating shapes, so that flag alone would harvest the lower block prematurely.
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        // Delegate once while the canonical lower state still exists, retaining decay radius/source.
        below.onExplosionHit(level, pos.below(), explosion, drops);
        return true;
    }
}
