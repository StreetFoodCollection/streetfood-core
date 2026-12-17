package com.streetfood.core.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.streetfood.core.StreetFoodCore;
import com.streetfood.core.content.ModContent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import net.minecraft.world.item.crafting.SmeltingRecipe;

public final class SaltSmeltingRecipe extends SmeltingRecipe {
    public static final ResourceLocation ID = StreetFoodCore.id("salt");

    public SaltSmeltingRecipe(String group, CookingBookCategory category, Ingredient ingredient,
                             ItemStack result, float experience, int cookingTime) {
        super(group, category, ingredient, result, experience, cookingTime);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModContent.SALT_SMELTING_SERIALIZER.get();
    }

    /** Keep native smelting and network sync while allowing a counted result on Fabric. */
    public static final class Serializer extends SimpleCookingSerializer<SaltSmeltingRecipe> {
        private static final MapCodec<SaltSmeltingRecipe> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
                Codec.STRING.optionalFieldOf("group", "").forGetter(recipe -> recipe.group),
                CookingBookCategory.CODEC.optionalFieldOf("category", CookingBookCategory.MISC).forGetter(recipe -> recipe.category),
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(recipe -> recipe.ingredient),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.result),
                Codec.FLOAT.optionalFieldOf("experience", 0.0F).forGetter(recipe -> recipe.experience),
                Codec.INT.optionalFieldOf("cookingtime", 200).forGetter(recipe -> recipe.cookingTime)
        ).apply(builder, SaltSmeltingRecipe::new));

        public Serializer() {
            super(SaltSmeltingRecipe::new, 200);
        }

        @Override
        public MapCodec<SaltSmeltingRecipe> codec() {
            return CODEC;
        }
    }
}
