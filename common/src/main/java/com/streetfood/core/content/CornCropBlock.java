package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;

/** Pitcher-style double plant with vanilla farmland growth and a lower-owned tall phase at age four. */
public final class CornCropBlock extends DoublePlantBlock implements BonemealableBlock {
    public static final MapCodec<CornCropBlock> CODEC = simpleCodec(CornCropBlock::new);
    public static final IntegerProperty AGE = BlockStateProperties.AGE_7;

    public CornCropBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER).setValue(AGE, 0));
    }

    @Override public MapCodec<CornCropBlock> codec() { return CODEC; }
    public int getAge(BlockState state) { return state.getValue(AGE); }
    public int getMaxAge() { return 7; }
    public boolean isMaxAge(BlockState state) { return getAge(state) == 7; }
    public BlockState getStateForAge(int age) { return defaultBlockState().setValue(AGE, age); }

    @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(ModContent.CORN_SEEDS.get());
    }

    @Override protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(Blocks.FARMLAND);
    }

    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        return defaultBlockState(); // Seedling is one block; upper space is checked only at the transition.
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state,
            net.minecraft.world.entity.LivingEntity entity, ItemStack stack) { }

    private int getBonemealAgeIncrease(Level level) {
        return net.minecraft.util.Mth.nextInt(level.random, 2, 5);
    }

    @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) { return true; }
    @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        growCrops(level, pos, state);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(AGE, HALF); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.box(1, 0, 1, 15, getAge(state) < 4 ? 2 + 4 * getAge(state) : 16, 15);
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockState lower = level.getBlockState(pos.below());
            return lower.is(this) && lower.getValue(HALF) == DoubleBlockHalf.LOWER && getAge(lower) >= 4;
        }
        return level.getRawBrightness(pos, 0) >= 8 && super.canSurvive(state, level, pos) && (getAge(state) < 4 ||
                pos.getY() < level.getMaxBuildHeight() - 1 && isUpper(level.getBlockState(pos.above())));
    }

    private boolean isUpper(BlockState state) {
        return state.is(this) && state.getValue(HALF) == DoubleBlockHalf.UPPER;
    }

    @Override protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (!state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER && direction == Direction.DOWN)
            return state.setValue(AGE, getAge(neighbor));
        return state;
    }

    private boolean room(LevelReader level, BlockPos pos) {
        return pos.getY() < level.getMaxBuildHeight() - 1
                && (level.isEmptyBlock(pos.above()) || isUpper(level.getBlockState(pos.above())));
    }

    private void advance(Level level, BlockPos pos, BlockState state, int amount) {
        if (level.isClientSide || state.getValue(HALF) != DoubleBlockHalf.LOWER || isMaxAge(state)) return;
        int age = Math.min(7, getAge(state) + amount);
        if (age >= 4 && !room(level, pos)) age = Math.min(age, 3);
        if (age <= getAge(state)) return;
        BlockState grown = state.setValue(AGE, age);
        // Both writes avoid intermediate neighbor-shape invalidation; each sends its client update.
        level.setBlock(pos, grown, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (age >= 4) level.setBlock(pos.above(), grown.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    @Override protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER && !isMaxAge(state);
    }

    @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(HALF) == DoubleBlockHalf.LOWER && level.getRawBrightness(pos, 0) >= 9
                && random.nextInt((int)(25.0F / farmlandGrowthSpeed(level, pos)) + 1) == 0) advance(level, pos, state, 1);
    }

    // NeoForge 21.1.266 changes CropBlock.getGrowthSpeed's first parameter from
    // Block to BlockState. Keep the vanilla 1.21.1 farmland/moisture/crowding formula
    // here instead of importing a loader or binding common to either signature.
    private float farmlandGrowthSpeed(BlockGetter level, BlockPos pos) {
        float speed = 1;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            BlockState soil = level.getBlockState(pos.below().offset(x, 0, z));
            if (soil.is(Blocks.FARMLAND)) {
                float contribution = soil.getValue(FarmBlock.MOISTURE) > 0 ? 3 : 1;
                speed += x == 0 && z == 0 ? contribution : contribution / 4;
            }
        }
        boolean row = level.getBlockState(pos.east()).is(this) || level.getBlockState(pos.west()).is(this);
        boolean column = level.getBlockState(pos.north()).is(this) || level.getBlockState(pos.south()).is(this);
        boolean diagonal = level.getBlockState(pos.north().east()).is(this) || level.getBlockState(pos.north().west()).is(this)
                || level.getBlockState(pos.south().east()).is(this) || level.getBlockState(pos.south().west()).is(this);
        return row && column || diagonal ? speed / 2 : speed;
    }

    public void growCrops(Level level, BlockPos pos, BlockState state) {
        if (isUpper(state)) { pos = pos.below(); state = level.getBlockState(pos); }
        if (state.is(this)) advance(level, pos, state, getBonemealAgeIncrease(level));
    }

    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        if (isUpper(state)) { pos = pos.below(); state = level.getBlockState(pos); }
        return state.is(this) && !isMaxAge(state) && (getAge(state) < 3 || room(level, pos));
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
