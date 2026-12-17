package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class MixingBowlBlock extends BaseEntityBlock {
    public static final MapCodec<MixingBowlBlock> CODEC = simpleCodec(MixingBowlBlock::new);
    // Floor, four walls, four rim sections and the raised interior floor match the supplied model.
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(2, 0, 2, 14, 2, 14),
            Block.box(2, 2, 2, 14, 5, 4), Block.box(2, 2, 12, 14, 5, 14),
            Block.box(2, 2, 4, 4, 5, 12), Block.box(12, 2, 4, 14, 5, 12),
            Block.box(1, 5, 1, 15, 6, 3), Block.box(1, 5, 13, 15, 6, 15),
            Block.box(1, 5, 3, 3, 6, 13), Block.box(13, 5, 3, 15, 6, 13),
            Block.box(4, 2, 4, 12, 2.5, 12));

    public MixingBowlBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<MixingBowlBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MixingBowlBlockEntity(pos, state);
    }

    @Override public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModContent.MIXING_BOWL_ENTITY.get(), MixingBowlBlockEntity::tick);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Vanilla skips held-item block use while sneaking; native loader pre-use hooks route only this bowl. */
    public static InteractionResult shiftedInteraction(Level level, Player player, InteractionHand hand, BlockHitResult hit) {
        var state = level.getBlockState(hit.getBlockPos());
        if (!player.isShiftKeyDown() || player.isSpectator() || !(state.getBlock() instanceof MixingBowlBlock bowl)) return InteractionResult.PASS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.sidedSuccess(level.isClientSide);
        bowl.useWithoutItem(state,level,hit.getBlockPos(),player,hit);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand == InteractionHand.MAIN_HAND) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSpectator() || !(level.getBlockEntity(pos) instanceof MixingBowlBlockEntity bowl)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!bowl.canUseBowlGui(player)) return InteractionResult.PASS;
        player.openMenu(bowl);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!state.is(replacement.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof MixingBowlBlockEntity bowl) {
            bowl.ensureGui();
            var drops = bowl.drainForRemoval();
            if (level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS)) {
                for (ItemStack stack : drops) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
                }
            }
        }
        super.onRemove(state, level, pos, replacement, moving);
    }
}
