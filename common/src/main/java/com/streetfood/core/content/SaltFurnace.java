package com.streetfood.core.content;

import com.streetfood.core.recipe.SaltSmeltingRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public interface SaltFurnace {
    static boolean matches(AbstractFurnaceBlockEntity furnace, RecipeHolder<?> recipe, ItemStack input) {
        return recipe != null && SaltSmeltingRecipe.ID.equals(recipe.id())
                && recipe.value() instanceof SaltSmeltingRecipe && input.is(Items.WATER_BUCKET)
                && input.getCount() == 1 && furnace.getType() == BlockEntityType.FURNACE
                && furnace.getBlockState().is(Blocks.FURNACE);
    }

    void streetfood$leaveSaltBucket();
}
