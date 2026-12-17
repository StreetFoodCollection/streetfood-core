package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

public final class PineappleCropBlock extends CropBlock {
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 5);
    public static final MapCodec<PineappleCropBlock> CODEC = simpleCodec(PineappleCropBlock::new);

    public PineappleCropBlock(Properties properties) { super(properties); }
    @Override public MapCodec<PineappleCropBlock> codec() { return CODEC; }
    @Override public IntegerProperty getAgeProperty() { return AGE; }
    @Override public int getMaxAge() { return 5; }
    @Override protected ItemLike getBaseSeedId() { return ModContent.PINEAPPLE_SEEDLING.get(); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(AGE); }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (isMaxAge(state)) {
            harvest(state, level, pos, player);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        // Do not eat/use another item or retry the off-hand after a harvest packet.
        // Growing crops still allow normal bonemeal use.
        return stack.is(net.minecraft.world.item.Items.BONE_MEAL)
                ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        harvest(state, level, pos, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void harvest(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.isClientSide || player.isSpectator()) return;
        BlockState current = level.getBlockState(pos);
        if (!current.is(this) || !isMaxAge(current)) return;
        // Commit regrowth before handing out fruit; a second packet sees age 3.
        level.setBlock(pos, current.setValue(AGE, 3), 2);
        ItemStack fruit = new ItemStack(ModContent.PINEAPPLE.get());
        int before = player.getInventory().countItem(fruit.getItem());
        player.getInventory().add(fruit);
        int inserted = player.getInventory().countItem(ModContent.PINEAPPLE.get()) - before;
        if (inserted == 0) net.minecraft.world.Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(ModContent.PINEAPPLE.get()));
    }
}
