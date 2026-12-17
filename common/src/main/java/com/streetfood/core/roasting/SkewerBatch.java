package com.streetfood.core.roasting;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.streetfood.core.content.ModContent;
import com.streetfood.core.recipe.*;
import java.util.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Immutable value snapshot, never a second inventory. One component travels with the owned skewer. */
public final class SkewerBatch {
    private final ResourceLocation recipe,visual;
    private final List<ItemStack> inputs;
    private final ItemStack result;
    private final int duration,progress,portions,remaining;
    private final boolean payloadValid;
    public SkewerBatch(ResourceLocation recipe,List<ItemStack> inputs,ItemStack result,int duration,int progress,int portions,int remaining,ResourceLocation visual){
        this.recipe=recipe;this.visual=visual;this.inputs=inputs.stream().map(ItemStack::copy).toList();this.result=result.copy();
        this.duration=duration;this.progress=progress;this.portions=portions;this.remaining=remaining;
        payloadValid=recipe!=null&&visual!=null&&duration>=1&&duration<=72000&&portions>=1&&portions<=64
                &&inputs.size()>=1&&inputs.size()<=8&&validResult(this.result)&&this.inputs.stream().allMatch(SkewerBatch::validInput);
    }
    /** Only trusted progress transitions share these private, never-exposed stack values. */
    private SkewerBatch(SkewerBatch previous,int progress,int remaining){
        recipe=previous.recipe;visual=previous.visual;inputs=previous.inputs;result=previous.result;
        duration=previous.duration;portions=previous.portions;this.progress=progress;this.remaining=remaining;payloadValid=previous.payloadValid;
    }
    public ResourceLocation recipe(){return recipe;}public ResourceLocation visual(){return visual;}
    public int duration(){return duration;}public int progress(){return progress;}public int portions(){return portions;}public int remaining(){return remaining;}
    public static boolean validResult(ItemStack stack){return stack.getCount()==1&&GrindingRecipe.validResult(stack)
            &&!stack.has(ModContent.SKEWER_BATCH.get())&&!stack.is(ModContent.LOADED_SKEWER.get())&&!stack.is(ModContent.ROASTED_SKEWER.get());}
    public static boolean validInput(ItemStack stack){return validResult(stack)&&!stack.is(ModContent.METAL_SKEWER.get());}
    public List<ItemStack> inputs(){return inputs.stream().map(ItemStack::copy).toList();}
    public ItemStack result(){return result.copy();}
    public boolean valid(){return payloadValid&&progress>=0&&progress<=duration&&remaining>=1&&remaining<=portions&&(progress==duration||remaining==portions);}
    public SkewerBatch advance(){return new SkewerBatch(this,Math.min(duration,progress+1),remaining);}
    public SkewerBatch slice(){return new SkewerBatch(this,progress,remaining-1);}
    private static final Codec<ItemStack> UNIT=new Codec<>(){
        public <T> DataResult<T> encode(ItemStack stack,DynamicOps<T> ops,T prefix){return GrindingRecipe.STACK_CODEC.encode(stack,ops,prefix);}
        public <T> DataResult<com.mojang.datafixers.util.Pair<ItemStack,T>> decode(DynamicOps<T> ops,T raw){return ops.getMap(raw).flatMap(fields->{T components=fields.get("components");if(components!=null){var map=ops.getMap(components).result();if(map.isEmpty()||map.get().get("streetfood_core:skewer_batch")!=null)return DataResult.error(()->"Nested skewer snapshot");}return GrindingRecipe.STACK_CODEC.decode(ops,raw).flatMap(p->p.getFirst().getCount()==1?DataResult.success(p):DataResult.error(()->"Snapshot units must be one"));});}
    };
    public static final Codec<ItemStack> RESULT_CODEC=UNIT.validate(s->validResult(s)?DataResult.success(s):DataResult.error(()->"Invalid or nested skewer result"));
    private static final Codec<ItemStack> INPUT_CODEC=UNIT.validate(s->validInput(s)?DataResult.success(s):DataResult.error(()->"Invalid snapshot meat unit"));
    public static final Codec<SkewerBatch> CODEC=RecordCodecBuilder.<SkewerBatch>create(i->i.group(
            MixingRecipe.integer(1,1).fieldOf("version").forGetter(b->1),
            ResourceLocation.CODEC.fieldOf("recipe").forGetter(SkewerBatch::recipe),
            INPUT_CODEC.listOf(1,8).fieldOf("inputs").forGetter(SkewerBatch::inputs),
            RESULT_CODEC.fieldOf("result").forGetter(SkewerBatch::result),
            MixingRecipe.integer(1,72000).fieldOf("duration").forGetter(SkewerBatch::duration),
            MixingRecipe.integer(0,72000).fieldOf("progress").forGetter(SkewerBatch::progress),
            MixingRecipe.integer(1,64).fieldOf("portions").forGetter(SkewerBatch::portions),
            MixingRecipe.integer(1,64).fieldOf("remaining").forGetter(SkewerBatch::remaining),
            ResourceLocation.CODEC.fieldOf("visual").forGetter(SkewerBatch::visual)).apply(i,(version,recipe,inputs,result,duration,progress,portions,remaining,visual)->new SkewerBatch(recipe,inputs,result,duration,progress,portions,remaining,visual)))
            .validate(b->b.valid()?DataResult.success(b):DataResult.error(()->"Invalid skewer snapshot"));
    public static final StreamCodec<RegistryFriendlyByteBuf,SkewerBatch> STREAM=ByteBufCodecs.fromCodecWithRegistries(CODEC);
    @Override public boolean equals(Object other){
        if(!(other instanceof SkewerBatch b)||!Objects.equals(recipe,b.recipe)||!Objects.equals(visual,b.visual)
                ||duration!=b.duration||progress!=b.progress||portions!=b.portions||remaining!=b.remaining
                ||!ItemStack.matches(result,b.result)||inputs.size()!=b.inputs.size())return false;
        for(int j=0;j<inputs.size();j++)if(!ItemStack.matches(inputs.get(j),b.inputs.get(j)))return false;return true;
    }
    @Override public int hashCode(){int h=Objects.hash(recipe,visual,duration,progress,portions,remaining,ItemStack.hashItemAndComponents(result));for(var s:inputs)h=31*h+ItemStack.hashItemAndComponents(s);return h;}
    public static SkewerBatch from(ItemStack stack){
        if(stack.getCount()!=1)return null;
        var b=stack.get(ModContent.SKEWER_BATCH.get());
        if(b==null||!b.valid())return null;
        return stack.is(b.progress==b.duration?ModContent.ROASTED_SKEWER.get():ModContent.LOADED_SKEWER.get())?b:null;
    }
    public ItemStack stackFrom(ItemStack owned){if(!valid())return ItemStack.EMPTY;var stack=owned.transmuteCopy(progress==duration?ModContent.ROASTED_SKEWER.get():ModContent.LOADED_SKEWER.get(),1);stack.set(ModContent.SKEWER_BATCH.get(),this);return stack;}
    public ItemStack stack(){if(!valid())return ItemStack.EMPTY;var stack=new ItemStack(progress==duration?ModContent.ROASTED_SKEWER.get():ModContent.LOADED_SKEWER.get());stack.set(ModContent.SKEWER_BATCH.get(),this);return stack;}
}
