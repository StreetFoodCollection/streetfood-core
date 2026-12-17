package com.streetfood.core.content;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/** Shared block item for loader implementations of the native crafting remainder hook. */
public abstract class CountryTokenItem extends BlockItem {
    protected CountryTokenItem(CountryTokenBlock block, Properties properties) {
        super(block, properties.stacksTo(64));
    }

    protected final ItemStack craftingRemainder(ItemStack ingredient) {
        return ingredient.copyWithCount(1);
    }
}
