package com.streetfood.core.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.BlobFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;

/** Selects fruit leaves within a vanilla oak crown and keeps them in vanilla's leaf-distance pass. */
public final class CitrusFoliagePlacer extends BlobFoliagePlacer {
    public static final MapCodec<CitrusFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
        CitrusFoliagePlacer.<CitrusFoliagePlacer>blobParts(instance).and(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("fruit_leaves").forGetter(placer -> placer.fruitLeaves)
        ).apply(instance, CitrusFoliagePlacer::new));

    public static Supplier<FoliagePlacerType<?>> type;
    private final Block fruitLeaves;

    private CitrusFoliagePlacer(IntProvider radius, IntProvider offset, int height, Block fruitLeaves) {
        super(radius, offset, height);
        this.fruitLeaves = fruitLeaves;
    }

    @Override
    protected FoliagePlacerType<?> type() {
        return type.get();
    }

    @Override
    protected void createFoliage(LevelSimulatedReader level, FoliageSetter setter, RandomSource random,
            TreeConfiguration config, int trunkHeight, FoliageAttachment attachment, int height, int radius,
            int offset) {
        var canopy = new ArrayList<Leaf>();
        var trackingSetter = new FoliageSetter() {
            @Override
            public void set(BlockPos pos, BlockState state) {
                setter.set(pos, state);
                canopy.add(new Leaf(pos.immutable(), state));
            }

            @Override
            public boolean isSet(BlockPos pos) {
                return setter.isSet(pos);
            }
        };
        super.createFoliage(level, trackingSetter, random, config, trunkHeight, attachment, height, radius, offset);
        int count = Math.min(canopy.size(), 4 + random.nextInt(5));
        for (int i = 0; i < count; i++) {
            int index = random.nextInt(canopy.size());
            var leaf = canopy.get(index);
            setter.set(leaf.pos(), fruitLeaves.withPropertiesOf(leaf.state()));
            canopy.set(index, canopy.getLast());
            canopy.removeLast();
        }
    }

    private record Leaf(BlockPos pos, BlockState state) { }
}
