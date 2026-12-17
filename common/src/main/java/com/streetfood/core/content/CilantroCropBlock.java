package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public final class CilantroCropBlock extends CropBlock {
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 4);
    public static final MapCodec<CilantroCropBlock> CODEC = simpleCodec(CilantroCropBlock::new);

    public CilantroCropBlock(Properties properties) { super(properties); }
    @Override public MapCodec<CilantroCropBlock> codec() { return CODEC; }
    @Override public IntegerProperty getAgeProperty() { return AGE; }
    @Override public int getMaxAge() { return 4; }
    @Override protected ItemLike getBaseSeedId() { return ModContent.CILANTRO_SEEDS.get(); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(AGE); }
}
