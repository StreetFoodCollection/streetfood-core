package com.streetfood.core.content;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

final class OilPressItem extends BlockItem {
    OilPressItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override public InteractionResult place(BlockPlaceContext context) {
        var result = super.place(context);
        var player = context.getPlayer();
        if (!context.getLevel().isClientSide && result.consumesAction() && player != null && player.isCreative()) {
            // Creative retains the device item but cannot repeatedly place its saved portion.
            context.getItemInHand().remove(DataComponents.BLOCK_ENTITY_DATA);
        }
        return result;
    }
}
