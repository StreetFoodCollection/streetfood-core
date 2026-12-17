package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class OilPressBlock extends BaseEntityBlock {
    public static final MapCodec<OilPressBlock> CODEC = simpleCodec(OilPressBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PLATE = IntegerProperty.create("plate", 0, 8);
    // Retained for worlds saved by earlier drafts. Rendering only uses FACING.
    public static final IntegerProperty LOAD = IntegerProperty.create("load", 0, 4);
    public static final IntegerProperty CRANK = IntegerProperty.create("crank", 0, 3);
    public static final EnumProperty<OilPressVessel> VESSEL = EnumProperty.create("vessel", OilPressVessel.class);
    public static final BooleanProperty READY = BooleanProperty.create("ready");

    private static final VoxelShape SHAPE = Shapes.or(
        Block.box(1, 0, 1, 15, 4, 15), Block.box(1, 14, 1, 15, 16, 15),
        Block.box(2, 4, 2, 4, 14, 5), Block.box(12, 4, 2, 14, 14, 5),
        Block.box(2, 4, 11, 4, 14, 14), Block.box(12, 4, 11, 14, 14, 14));

    public OilPressBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(PLATE, 0).setValue(READY, false)
            .setValue(LOAD, 0).setValue(CRANK, 0).setValue(VESSEL, OilPressVessel.NONE));
    }

    @Override public MapCodec<OilPressBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PLATE, READY, LOAD, CRANK, VESSEL);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new OilPressBlockEntity(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModContent.OIL_PRESS_ENTITY.get(), OilPressBlockEntity::tick);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        return hand == InteractionHand.MAIN_HAND ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
            : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSpectator() || !(level.getBlockEntity(pos) instanceof OilPressBlockEntity press)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!press.canUse(player)) return InteractionResult.PASS;
        player.openMenu(press);
        return InteractionResult.CONSUME;
    }

    @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        var drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof OilPressBlockEntity press
                && press.hasReadyOil()) {
            // Preserve the portion inside the dropped device. Harvest still requires a container.
            for (var stack : drops) {
                if (stack.is(ModContent.OIL_PRESS_ITEM.get())) {
                    BlockItem.setBlockEntityData(stack, press.getType(), press.carriedOil());
                    break;
                }
            }
        }
        return drops;
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!state.is(replacement.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof OilPressBlockEntity press) {
            var stacks = press.drainOnRemoval();
            if (level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) {
                for (var stack : stacks) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
        super.onRemove(state, level, pos, replacement, moving);
    }
}
