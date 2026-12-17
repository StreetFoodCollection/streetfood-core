package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class RiceCropUpperBlock extends Block implements BonemealableBlock {
    public static final MapCodec<RiceCropUpperBlock> CODEC = simpleCodec(RiceCropUpperBlock::new);
    public static final IntegerProperty AGE = IntegerProperty.create("age", 2, 3);

    public RiceCropUpperBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AGE, 2));
    }

    @Override public MapCodec<RiceCropUpperBlock> codec() { return CODEC; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    private boolean hasLower(BlockState state) {
        return state.is(ModContent.RICE_CROP.get()) && state.getValue(RiceCropBlock.AGE) >= 2;
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return hasLower(level.getBlockState(pos.below()));
    }

    @Override protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction != Direction.DOWN) return state;
        return hasLower(neighbor) ? state.setValue(AGE, neighbor.getValue(RiceCropBlock.AGE)) : Blocks.AIR.defaultBlockState();
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return box(1, 0, 1, 15, 16, 15);
    }

    @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(ModContent.RICE.get());
    }

    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        BlockState lower = level.getBlockState(pos.below());
        return hasLower(lower) && lower.getValue(RiceCropBlock.AGE) < 3;
    }

    @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        if (!isValidBonemealTarget(level, pos, state)) return;
        BlockPos lowerPos = pos.below();
        BlockState lower = level.getBlockState(lowerPos);
        ((RiceCropBlock) lower.getBlock()).performBonemeal(level, random, lowerPos, lower);
    }

    @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos lowerPos = pos.below();
        BlockState lower = level.getBlockState(lowerPos);
        if (!level.isClientSide && hasLower(lower)) {
            // Leave the clicked half for the normal break callback. Claim the lower before emitting loot.
            if (level.setBlock(lowerPos, Blocks.WATER.defaultBlockState(), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE)) {
                level.scheduleTick(lowerPos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
                if (!player.isCreative()) Block.dropResources(lower, level, lowerPos, null, player, player.getMainHandItem());
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override protected void onExplosionHit(BlockState state, Level level, BlockPos pos, Explosion explosion,
            BiConsumer<ItemStack, BlockPos> drops) {
        BlockState lower = level.getBlockState(pos.below());
        if (explosion.getBlockInteraction() != Explosion.BlockInteraction.TRIGGER_BLOCK && hasLower(lower)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
            lower.onExplosionHit(level, pos.below(), explosion, drops);
        } else {
            super.onExplosionHit(state, level, pos, explosion, drops);
        }
    }
}
