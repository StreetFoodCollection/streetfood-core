package com.streetfood.core.recipe;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.streetfood.core.content.ModContent;
import com.streetfood.core.roasting.SkewerBatch;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

public record RoastingRecipe(Ingredient ingredient,int inputCount,ItemStack result,int portions,int duration,ResourceLocation visual) implements Recipe<CraftingInput> {
    public RoastingRecipe {if(inputCount<1||inputCount>8||!SkewerBatch.validResult(result)||portions<1||portions>64||duration<1||duration>72000||ingredient==null||visual==null)throw new IllegalArgumentException("Invalid roasting bounds");result=result.copy();}
    @Override public ItemStack result(){return result.copy();}
    public static Optional<RecipeHolder<RoastingRecipe>> select(CraftingInput input,Level level){return level.getRecipeManager().getAllRecipesFor(ModContent.ROASTING_TYPE.get()).stream().filter(r->r.value().matches(input,level)).min(Comparator.comparing(r->r.id().toString()));}
    private enum Kind { EMPTY, ROD, MEAT, INVALID }
    private Kind kind(ItemStack stack){
        if(stack.isEmpty())return Kind.EMPTY;
        if(!GrindingRecipe.validResult(stack)||stack.has(ModContent.SKEWER_BATCH.get()))return Kind.INVALID;
        // A metal skewer is always the tool slot, never meat even when an addon tag includes it.
        if(stack.is(ModContent.METAL_SKEWER.get()))return Kind.ROD;
        return !stack.is(ModContent.LOADED_SKEWER.get())&&!stack.is(ModContent.ROASTED_SKEWER.get())&&ingredient.test(stack)?Kind.MEAT:Kind.INVALID;
    }
    private boolean validGrid(CraftingInput input){
        if(!SkewerBatch.validResult(result))return false;
        int rods=0,meat=0;for(int j=0;j<input.size();j++)switch(kind(input.getItem(j))){case ROD->rods++;case MEAT->meat++;case INVALID->{return false;}default->{}}
        return rods==1&&meat==inputCount;
    }
    public ItemStack snapshot(ResourceLocation id,CraftingInput input){
        if(id==null||!validGrid(input))return ItemStack.EMPTY;
        var meat=new ArrayList<ItemStack>();ItemStack rod=ItemStack.EMPTY;
        for(int j=0;j<input.size();j++){var stack=input.getItem(j);switch(kind(stack)){case MEAT->meat.add(stack.copyWithCount(1));case ROD->rod=stack;default->{}}}
        var batch=new SkewerBatch(id,meat,result,duration,0,portions,portions,visual);
        if(!batch.valid())return ItemStack.EMPTY;
        var assembled=batch.stackFrom(rod);
        return SkewerBatch.from(assembled)!=null?assembled:ItemStack.EMPTY;
    }
    @Override public boolean matches(CraftingInput input,Level level){return validGrid(input);}
    @Override public ItemStack assemble(CraftingInput input,HolderLookup.Provider registry){return ItemStack.EMPTY;}
    @Override public ItemStack getResultItem(HolderLookup.Provider registry){return result.copy();}
    @Override public boolean canCraftInDimensions(int w,int h){return w*h>=inputCount+1;}
    @Override public boolean isSpecial(){return true;}
    @Override public RecipeType<?> getType(){return ModContent.ROASTING_TYPE.get();}
    @Override public RecipeSerializer<?> getSerializer(){return ModContent.ROASTING_SERIALIZER.get();}
    public static final class Serializer implements RecipeSerializer<RoastingRecipe> {
        private static final Codec<Ingredient> INGREDIENT=new Codec<>(){
            public <T> DataResult<T> encode(Ingredient value,DynamicOps<T> ops,T prefix){return Ingredient.CODEC_NONEMPTY.encode(value,ops,prefix);}
            public <T> DataResult<com.mojang.datafixers.util.Pair<Ingredient,T>> decode(DynamicOps<T> ops,T raw){return ops.getMap(raw).flatMap(m->{var keys=m.entries().map(e->ops.getStringValue(e.getFirst()).result().orElse("")).toList();return keys.size()==1&&(keys.contains("item")||keys.contains("tag"))?Ingredient.CODEC_NONEMPTY.decode(ops,raw):DataResult.error(()->"Expected exactly one item or tag");});}
        };
        private static final MapCodec<RoastingRecipe> CODEC=RecordCodecBuilder.mapCodec(i->i.group(INGREDIENT.fieldOf("ingredient").forGetter(RoastingRecipe::ingredient),MixingRecipe.integer(1,8).fieldOf("input_count").forGetter(RoastingRecipe::inputCount),SkewerBatch.RESULT_CODEC.fieldOf("result").forGetter(RoastingRecipe::result),MixingRecipe.integer(1,64).fieldOf("portions").forGetter(RoastingRecipe::portions),MixingRecipe.integer(1,72000).fieldOf("cooking_time").forGetter(RoastingRecipe::duration),ResourceLocation.CODEC.fieldOf("visual").forGetter(RoastingRecipe::visual)).apply(i,RoastingRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf,RoastingRecipe> STREAM=StreamCodec.of((b,r)->{Ingredient.CONTENTS_STREAM_CODEC.encode(b,r.ingredient);b.writeVarInt(r.inputCount);ItemStack.STREAM_CODEC.encode(b,r.result);b.writeVarInt(r.portions);b.writeVarInt(r.duration);b.writeResourceLocation(r.visual);},b->new RoastingRecipe(Ingredient.CONTENTS_STREAM_CODEC.decode(b),b.readVarInt(),ItemStack.STREAM_CODEC.decode(b),b.readVarInt(),b.readVarInt(),b.readResourceLocation()));
        public MapCodec<RoastingRecipe> codec(){return CODEC;}public StreamCodec<RegistryFriendlyByteBuf,RoastingRecipe> streamCodec(){return STREAM;}
    }
}
