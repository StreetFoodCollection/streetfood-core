package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class GrinderBlock extends BaseEntityBlock {
    public static final MapCodec<GrinderBlock> CODEC = simpleCodec(GrinderBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final EnumMap<Direction, VoxelShape> SHAPES = shapes();

    public GrinderBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }
    @Override public MapCodec<GrinderBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new GrinderBlockEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModContent.GRINDER_ENTITY.get(), GrinderBlockEntity::tick);
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPES.get(state.getValue(FACING)); }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide && !player.isSpectator() && level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder
                && grinder.load(stack) && !player.isCreative()) stack.shrink(1);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide && !player.isSpectator() && level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder) {
            if (grinder.state() == GrinderBlockEntity.State.RESULT_READY) {
                if (drawerHit(state,pos,hit)) grinder.retrieve(player,false);
            } else if (player.isShiftKeyDown()) grinder.retrieve(player,true);
            else grinder.turn();
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Drawer front (north model x=3..13, y=2..6), expanded 0.5 unit for usability. */
    public static boolean drawerHit(BlockState state, BlockPos pos, BlockHitResult hit) {
        Direction front=state.getValue(FACING);
        if(hit.getDirection()!=front)return false;
        double x=hit.getLocation().x-pos.getX(), y=hit.getLocation().y-pos.getY(), z=hit.getLocation().z-pos.getZ();
        double lateral=front.getAxis()==Direction.Axis.Z?x:z;
        double depth=front==Direction.NORTH?z:front==Direction.SOUTH?1-z:front==Direction.WEST?x:1-x;
        return lateral>=2.5/16&&lateral<=13.5/16&&y>=1.5/16&&y<=6.5/16&&depth>=-.05&&depth<=2.5/16;
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!state.is(replacement.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder) {
            for (ItemStack stack : grinder.drainForRemoval())
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
        super.onRemove(state, level, pos, replacement, moving);
    }

    private static EnumMap<Direction, VoxelShape> shapes() {
        VoxelShape north = Shapes.or(Block.box(1, 0, 1, 15, 8, 15), Block.box(3, 8, 3, 13, 12, 13),
                Block.box(2, 12, 2, 14, 16, 14), Block.box(6.5, 3.5, 0.5, 9.5, 4.5, 1));
        EnumMap<Direction, VoxelShape> result = new EnumMap<>(Direction.class);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            int turns = switch (facing) { case NORTH -> 0; case EAST -> 1; case SOUTH -> 2; default -> 3; };
            VoxelShape rotated = Shapes.empty();
            for (var box : north.toAabbs()) {
                double minX = box.minX, maxX = box.maxX, minZ = box.minZ, maxZ = box.maxZ;
                for (int i = 0; i < turns; i++) {
                    double oldMinX = minX, oldMaxX = maxX;
                    minX = 1 - maxZ; maxX = 1 - minZ; minZ = oldMinX; maxZ = oldMaxX;
                }
                rotated = Shapes.or(rotated, Shapes.box(minX, box.minY, minZ, maxX, box.maxY, maxZ));
            }
            result.put(facing, rotated);
        }
        return result;
    }
}
