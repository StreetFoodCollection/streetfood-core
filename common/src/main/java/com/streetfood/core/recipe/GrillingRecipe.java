package com.streetfood.core.recipe;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.streetfood.core.content.ModContent;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** One exact input unit; output is one item. JSON and sync use native ingredients/stacks. */
public final class GrillingRecipe implements Recipe<SingleRecipeInput> {
    private final Ingredient ingredient;
    private final ItemStack result;
    private final int duration;
    public GrillingRecipe(Ingredient ingredient,ItemStack result,int duration){
        if(ingredient==null||!GrindingRecipe.validResult(result)||result.getCount()!=1||duration<1||duration>72000)throw new IllegalArgumentException("Invalid grilling result/duration");
        this.ingredient=ingredient;this.result=result.copy();this.duration=duration;
    }
    public int duration(){return duration;}
    public static Optional<RecipeHolder<GrillingRecipe>> select(Level level,ItemStack offered){
        if(offered.isEmpty())return Optional.empty();
        var input=new SingleRecipeInput(offered.copyWithCount(1));
        return level.getRecipeManager().getAllRecipesFor(ModContent.GRILLING_TYPE.get()).stream()
                .filter(h->h.value().matches(input,level)).min(Comparator.comparing(h->h.id().toString()));
    }
    @Override public boolean matches(SingleRecipeInput input,Level level){return input.item().getCount()==1&&ingredient.test(input.item());}
    @Override public ItemStack assemble(SingleRecipeInput input,HolderLookup.Provider registries){return result.copy();}
    @Override public ItemStack getResultItem(HolderLookup.Provider registries){return result.copy();}
    @Override public boolean canCraftInDimensions(int width,int height){return width*height>=1;}
    @Override public boolean isSpecial(){return true;}
    @Override public NonNullList<Ingredient> getIngredients(){return NonNullList.of(Ingredient.EMPTY,ingredient);}
    @Override public RecipeSerializer<?> getSerializer(){return ModContent.GRILLING_SERIALIZER.get();}
    @Override public RecipeType<?> getType(){return ModContent.GRILLING_TYPE.get();}
    public static final class Serializer implements RecipeSerializer<GrillingRecipe> {
        private static final MapCodec<GrillingRecipe> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(r->r.ingredient),
                GrindingRecipe.STACK_CODEC.fieldOf("result").forGetter(r->r.result),
                MixingRecipe.integer(1,72000).fieldOf("cooking_ticks").forGetter(r->r.duration)).apply(i,GrillingRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf,GrillingRecipe> STREAM=StreamCodec.of((b,r)->{
            Ingredient.CONTENTS_STREAM_CODEC.encode(b,r.ingredient);ItemStack.STREAM_CODEC.encode(b,r.result);b.writeVarInt(r.duration);
        },b->new GrillingRecipe(Ingredient.CONTENTS_STREAM_CODEC.decode(b),ItemStack.STREAM_CODEC.decode(b),b.readVarInt()));
        @Override public MapCodec<GrillingRecipe> codec(){return CODEC;}
        @Override public StreamCodec<RegistryFriendlyByteBuf,GrillingRecipe> streamCodec(){return STREAM;}
    }
}
