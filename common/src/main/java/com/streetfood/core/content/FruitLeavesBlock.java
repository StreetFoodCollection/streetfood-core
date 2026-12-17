package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Renewable fruit stored in individual vanilla-compatible leaf block states. */
public final class FruitLeavesBlock extends LeavesBlock implements BonemealableBlock {
    public static final IntegerProperty FRUIT_AGE = IntegerProperty.create("fruit_age", 0, FruitGrowthSettings.MAX_AGE);
    public static final MapCodec<FruitLeavesBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        BuiltInRegistries.ITEM.byNameCodec().fieldOf("fruit").forGetter(block -> block.fruit.get()),
        FruitGrowthSettings.CODEC.optionalFieldOf("growth", FruitGrowthSettings.DEFAULT).forGetter(block -> block.growth),
        propertiesCodec()
    ).apply(instance, (fruit, growth, properties) -> new FruitLeavesBlock(() -> fruit, growth, properties)));

    private final Supplier<Item> fruit;

    private final FruitGrowthSettings growth;

    public FruitLeavesBlock(Supplier<Item> fruit, FruitGrowthSettings growth, Properties properties) {
        super(properties);
        this.fruit = fruit;
        this.growth = growth;
        registerDefaultState(defaultBlockState().setValue(FRUIT_AGE, 0));
    }

    @Override
    public MapCodec<FruitLeavesBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FRUIT_AGE);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return super.isRandomlyTicking(state) || state.getValue(FRUIT_AGE) < growth.ripeAge();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (decaying(state)) {
            super.randomTick(state, level, pos, random);
            return;
        }
        int age = state.getValue(FRUIT_AGE);
        if (age < growth.ripeAge() && random.nextInt(growth.growthChanceDivisor()) == 0) {
            performBonemeal(level, random, pos, state);
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return !decaying(state) && state.getValue(FRUIT_AGE) < growth.ripeAge();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) == state && isValidBonemealTarget(level, pos, state)) {
            int age = state.getValue(FRUIT_AGE);
            // Age 2 remains an unripe intermediate for leaves loaded from older worlds.
            int nextAge = growth.ripeAge() == 3 && age == 1 ? 3 : age + 1;
            level.setBlock(pos, state.setValue(FRUIT_AGE, nextAge), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSpectator() || state.getValue(FRUIT_AGE) < growth.ripeAge() || decaying(state)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            // Read the live state so a second request cannot harvest a stale ripe block state.
            if (!level.getBlockState(pos).equals(state)
                    || !level.setBlock(pos, state.setValue(FRUIT_AGE, 0), Block.UPDATE_CLIENTS)) {
                return InteractionResult.PASS;
            }
            var harvested = new ItemStack(fruit.get(), growth.yield());
            while (!harvested.isEmpty()) {
                popResource(server, pos, harvested.split(harvested.getMaxStackSize()));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
