package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Vanilla double plant with the same decorative/natural semantics as WildCropBlock. */
public final class TallWildCropBlock extends DoublePlantBlock {
    public static final MapCodec<TallWildCropBlock> CODEC = simpleCodec(TallWildCropBlock::new);

    public TallWildCropBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(WildCropBlock.NATURAL, false));
    }

    @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
            BlockGetter level, BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
        var offset = state.getOffset(level, pos);
        return Block.box(2, 0, 2, 14, 16, 14).move(offset.x, offset.y, offset.z);
    }

    @Override public MapCodec<TallWildCropBlock> codec() { return CODEC; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WildCropBlock.NATURAL);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return context.getLevel().isEmptyBlock(context.getClickedPos().above())
                ? super.getStateForPlacement(context) : null;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity entity, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return (state.getValue(HALF) == DoubleBlockHalf.UPPER || pos.getY() < level.getMaxBuildHeight() - 1)
                && super.canSurvive(state, level, pos);
    }

    @Override protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        BlockState updated = super.updateShape(state, direction, neighbor, level, pos, neighborPos);
        if (updated.is(this) && state.getValue(HALF) == DoubleBlockHalf.UPPER && direction == Direction.DOWN
                && neighbor.is(this)) return updated.setValue(WildCropBlock.NATURAL, neighbor.getValue(WildCropBlock.NATURAL));
        return updated;
    }

    @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        DoublePlantHarvest.beforePlayerBreak(level, pos, state, player);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override protected void onExplosionHit(BlockState state, Level level, BlockPos pos, Explosion explosion,
            BiConsumer<ItemStack, BlockPos> drops) {
        if (!DoublePlantHarvest.redirectExplosion(level, pos, state, explosion, drops))
            super.onExplosionHit(state, level, pos, explosion, drops);
    }
}
