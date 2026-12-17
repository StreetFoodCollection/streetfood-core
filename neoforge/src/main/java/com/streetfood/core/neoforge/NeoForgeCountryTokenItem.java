package com.streetfood.core.neoforge;

import com.streetfood.core.content.CountryTokenBlock;
import com.streetfood.core.content.CountryTokenItem;
import net.minecraft.world.item.ItemStack;

public final class NeoForgeCountryTokenItem extends CountryTokenItem {
    public NeoForgeCountryTokenItem(CountryTokenBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return craftingRemainder(stack);
    }
}
