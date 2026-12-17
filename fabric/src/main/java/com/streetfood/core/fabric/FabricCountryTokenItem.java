package com.streetfood.core.fabric;

import com.streetfood.core.content.CountryTokenBlock;
import com.streetfood.core.content.CountryTokenItem;
import net.fabricmc.fabric.api.item.v1.FabricItem;
import net.minecraft.world.item.ItemStack;

public final class FabricCountryTokenItem extends CountryTokenItem implements FabricItem {
    public FabricCountryTokenItem(CountryTokenBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public ItemStack getRecipeRemainder(ItemStack stack) {
        return craftingRemainder(stack);
    }
}
