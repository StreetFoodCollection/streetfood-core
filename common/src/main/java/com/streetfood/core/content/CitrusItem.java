package com.streetfood.core.content;

import java.util.function.Supplier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class CitrusItem extends Item {
    private final Supplier<Block> leaves;

    public CitrusItem(Properties properties, Supplier<Block> leaves) {
        super(properties);
        this.leaves = leaves;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var player = context.getPlayer();
        var oak = level.getBlockState(pos);
        if (player == null || player.isSpectator() || !oak.is(Blocks.OAK_LEAVES)
                || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide) {
            if (!level.setBlock(pos, leaves.get().withPropertiesOf(oak), Block.UPDATE_ALL)) {
                return InteractionResult.PASS;
            }
            if (!player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
