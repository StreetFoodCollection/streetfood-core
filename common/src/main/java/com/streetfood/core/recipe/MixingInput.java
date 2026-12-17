package com.streetfood.core.recipe;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

public record MixingInput(List<ItemStack> stacks) implements RecipeInput {
    public MixingInput {
        stacks = stacks.stream().map(ItemStack::copy).toList();
    }

    @Override
    public ItemStack getItem(int index) { return stacks.get(index); }

    @Override
    public int size() { return stacks.size(); }
}
