package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class HibiscusCropBlock extends CropBlock {
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 4);
    public static final MapCodec<HibiscusCropBlock> CODEC = simpleCodec(HibiscusCropBlock::new);

    public HibiscusCropBlock(Properties properties) { super(properties); }

    @Override public MapCodec<HibiscusCropBlock> codec() { return CODEC; }
    @Override public IntegerProperty getAgeProperty() { return AGE; }
    @Override public int getMaxAge() { return 4; }
    @Override protected ItemLike getBaseSeedId() { return ModContent.HIBISCUS_SEEDS.get(); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (isMaxAge(state)) {
            return harvest(level, pos, player)
                    ? ItemInteractionResult.sidedSuccess(level.isClientSide)
                    : ItemInteractionResult.FAIL;
        }
        // Consume a second interaction without applying a held item after regrowth.
        return stack.is(Items.BONE_MEAL) ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        return isMaxAge(state) && harvest(level, pos, player)
                ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
    }

    private boolean harvest(Level level, BlockPos pos, Player player) {
        if (player.isSpectator()) return false;
        if (level.isClientSide) return true;
        BlockState current = level.getBlockState(pos);
        if (!current.is(this) || !isMaxAge(current) || !level.setBlock(pos, getStateForAge(2), Block.UPDATE_CLIENTS)) {
            return false;
        }
        if (!player.isCreative()) {
            // Vanilla block drops honor doTileDrops. The reset occurs before any drops are spawned.
            Block.popResource(level, pos, new ItemStack(ModContent.HIBISCUS.get(), 1 + level.random.nextInt(3)));
        }
        return true;
    }
}
