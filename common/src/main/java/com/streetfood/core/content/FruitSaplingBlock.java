package com.streetfood.core.content;

import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;

/** Species select their configured tree feature and otherwise use vanilla sapling behavior. */
public final class FruitSaplingBlock extends SaplingBlock {
    public FruitSaplingBlock(ResourceLocation tree, Properties properties) {
        this(new TreeGrower(tree.toString(), Optional.empty(),
            Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, tree)), Optional.empty()), properties);
    }

    public FruitSaplingBlock(TreeGrower grower, Properties properties) {
        super(grower, properties);
    }
}
