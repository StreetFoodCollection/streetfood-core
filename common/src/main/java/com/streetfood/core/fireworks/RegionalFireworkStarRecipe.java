package com.streetfood.core.fireworks;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.streetfood.core.content.CountryTokenItem;
import com.streetfood.core.content.ModContent;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public final class RegionalFireworkStarRecipe extends CustomRecipe {
    private final ResourceLocation token;
    private final ResourceLocation pattern;

    public RegionalFireworkStarRecipe(ResourceLocation token, ResourceLocation pattern) {
        super(CraftingBookCategory.MISC);
        this.token = token;
        this.pattern = pattern;
    }

    public Item tokenItem() {
        return BuiltInRegistries.ITEM.get(token);
    }

    public ItemStack star(boolean trail, boolean twinkle) {
        return tokenItem() instanceof CountryTokenItem
                ? RegionalFireworks.createStar(pattern, trail, twinkle) : ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return modifiers(input) != null && RegionalFireworks.find(pattern).isPresent();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        var modifiers = modifiers(input);
        return modifiers == null ? ItemStack.EMPTY : star(modifiers.trail(), modifiers.twinkle());
    }

    private Modifiers modifiers(CraftingInput input) {
        var tokenItem = tokenItem();
        if (!(tokenItem instanceof CountryTokenItem)) {
            return null;
        }
        boolean foundToken = false;
        boolean powder = false;
        boolean trail = false;
        boolean twinkle = false;
        for (var stack : input.items()) {
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(tokenItem) && !foundToken) {
                foundToken = true;
            } else if (stack.is(Items.GUNPOWDER) && !powder) {
                powder = true;
            } else if (stack.is(Items.DIAMOND) && !trail) {
                trail = true;
            } else if (stack.is(Items.GLOWSTONE_DUST) && !twinkle) {
                twinkle = true;
            } else {
                return null;
            }
        }
        return foundToken && powder ? new Modifiers(trail, twinkle) : null;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        // This recipe uses the token as an ingredient. Other recipes retain its native remainder.
        return NonNullList.withSize(input.size(), ItemStack.EMPTY);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModContent.REGIONAL_FIREWORK_STAR.get();
    }

    private record Modifiers(boolean trail, boolean twinkle) {}

    public static final class Serializer implements RecipeSerializer<RegionalFireworkStarRecipe> {
        private static final MapCodec<RegionalFireworkStarRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
                instance.group(ResourceLocation.CODEC.fieldOf("token").forGetter(recipe -> recipe.token),
                        ResourceLocation.CODEC.fieldOf("pattern").forGetter(recipe -> recipe.pattern))
                        .apply(instance, RegionalFireworkStarRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, RegionalFireworkStarRecipe> STREAM =
                StreamCodec.composite(ResourceLocation.STREAM_CODEC, recipe -> recipe.token,
                        ResourceLocation.STREAM_CODEC, recipe -> recipe.pattern, RegionalFireworkStarRecipe::new);

        @Override
        public MapCodec<RegionalFireworkStarRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, RegionalFireworkStarRecipe> streamCodec() {
            return STREAM;
        }
    }
}
