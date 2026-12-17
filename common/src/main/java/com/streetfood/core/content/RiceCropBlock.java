package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The lower block always contains a water source and owns all harvest loot. */
public final class RiceCropBlock extends Block implements BonemealableBlock {
    public static final MapCodec<RiceCropBlock> CODEC = simpleCodec(RiceCropBlock::new);
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;

    public RiceCropBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AGE, 0));
    }

    @Override public MapCodec<RiceCropBlock> codec() { return CODEC; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return canPlant(context.getLevel(), context.getClickedPos()) ? defaultBlockState() : null;
    }

    public static boolean canPlant(LevelReader level, BlockPos pos) {
        BlockState water = level.getBlockState(pos);
        return water.is(Blocks.WATER) && water.getFluidState().isSource()
                && level.getBlockState(pos.below()).is(Blocks.DIRT) && hasUpperSpace(level, pos);
    }

    private static boolean hasUpperSpace(LevelReader level, BlockPos pos) {
        return !level.isOutsideBuildHeight(pos.above()) && level.isEmptyBlock(pos.above());
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(Blocks.DIRT)
                && (state.getValue(AGE) < 2 || level.getBlockState(pos.above()).is(ModContent.RICE_CROP_UPPER.get()));
    }

    @Override protected FluidState getFluidState(BlockState state) {
        return Fluids.WATER.getSource(false);
    }

    @Override protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return state.canSurvive(level, pos) ? state : Blocks.WATER.defaultBlockState();
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return box(1, 0, 1, 15, 6 + 3 * state.getValue(AGE), 15);
    }

    @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(ModContent.RICE.get());
    }

    @Override protected void onExplosionHit(BlockState state, Level level, BlockPos pos, Explosion explosion,
            BiConsumer<ItemStack, BlockPos> drops) {
        super.onExplosionHit(state, level, pos, explosion, drops);
        if (level.isEmptyBlock(pos)) level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
    }

    @Override protected boolean isRandomlyTicking(BlockState state) { return state.getValue(AGE) < 3; }

    @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getRawBrightness(pos, 0) >= 9 && random.nextInt(8) == 0) advance(level, pos, state);
    }

    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        int age = state.getValue(AGE);
        return age < 3 && (age != 1 || hasUpperSpace(level, pos));
    }

    @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        advance(level, pos, state);
    }

    private void advance(ServerLevel level, BlockPos pos, BlockState state) {
        if (!isValidBonemealTarget(level, pos, state)) return;
        int age = state.getValue(AGE) + 1;
        if (age == 2) {
            // Install the pair before running neighbor shape updates.
            int flags = UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE;
            if (level.setBlock(pos, state.setValue(AGE, age), flags)
                    && !level.setBlock(pos.above(), ModContent.RICE_CROP_UPPER.get().defaultBlockState(), UPDATE_ALL)) {
                level.setBlock(pos, state, flags);
            }
        } else {
            level.setBlock(pos, state.setValue(AGE, age), UPDATE_ALL);
        }
    }
}
