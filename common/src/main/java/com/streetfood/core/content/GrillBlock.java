package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class GrillBlock extends BaseEntityBlock {
    public static final MapCodec<GrillBlock> CODEC = simpleCodec(GrillBlock::new);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SHAPE = grateShape();

    public GrillBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override protected MapCodec<GrillBlock> codec() {
        return CODEC;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return withStoveHeat(defaultBlockState(), context.getLevel().getBlockState(context.getClickedPos().below()));
    }

    static BlockState withStoveHeat(BlockState state, BlockState support) {
        return state.setValue(LIT, support.getBlock() instanceof StoveBlock && support.getValue(StoveBlock.LIT));
    }

    @Override protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState support = level.getBlockState(below);
        return support.getBlock() instanceof StoveBlock || support.isFaceSturdy(level, below, Direction.UP);
    }

    @Override protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                                LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN) {
            if (!state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
            return withStoveHeat(state, neighbor);
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GrillBlockEntity(pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                           BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModContent.GRILL_ENTITY.get(), GrillBlockEntity::tick);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                        Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return ItemInteractionResult.sidedSuccess(level.isClientSide);
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide && !player.isSpectator()
                && level.getBlockEntity(pos) instanceof GrillBlockEntity grill
                && grill.insert(quadrant(hit), stack) && !player.isCreative()) {
            stack.shrink(1);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide && !player.isSpectator() && level.getBlockEntity(pos) instanceof GrillBlockEntity grill) {
            ItemStack owned = grill.retrieve(quadrant(hit));
            if (!owned.isEmpty()) MixingBowlBlockEntity.give(player, owned);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!state.is(replacement.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof GrillBlockEntity grill) {
            for (ItemStack stack : grill.drainForRemoval()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
        super.onRemove(state, level, pos, replacement, moving);
    }

    private static int quadrant(BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        return (hit.getLocation().x - pos.getX() >= .5 ? 1 : 0)
                + (hit.getLocation().z - pos.getZ() >= .5 ? 2 : 0);
    }

    private static VoxelShape grateShape() {
        VoxelShape shape = Shapes.or(box(0, -2, 0, 16, 3, 1), box(0, -2, 15, 16, 3, 16),
                box(0, -2, 1, 1, 3, 15), box(15, -2, 1, 16, 3, 15), box(1, 0, 1, 15, .5, 15));
        for (int x = 2; x <= 14; x += 2) shape = Shapes.or(shape, box(x, 1, 1, x + 1, 2, 15));
        return shape;
    }
}
