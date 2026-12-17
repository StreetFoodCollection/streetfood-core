package com.streetfood.core.recipe;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.datafixers.util.Pair;
import com.streetfood.core.content.ModContent;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** Exact integer batches, with allocation rather than greedy matching of overlapping tags. */
public final class MixingRecipe implements Recipe<MixingInput> {
    public static Codec<Integer> integer(int min, int max) {
        return new Codec<>() {
            public <T> DataResult<T> encode(Integer n, DynamicOps<T> ops, T prefix) { return Codec.INT.encode(n, ops, prefix); }
            public <T> DataResult<Pair<Integer,T>> decode(DynamicOps<T> ops,T raw) {
                return ops.getNumberValue(raw).flatMap(n -> {
                    double d=n.doubleValue();
                    return Double.isFinite(d)&&d>=min&&d<=max&&d==Math.rint(d)
                        ? DataResult.success(Pair.of((int)d,ops.empty())) : DataResult.error(()->"Expected bounded integral value");
                });
            }
        };
    }
    public record Entry(Ingredient ingredient, int count, boolean water) {
        public Entry(Ingredient ingredient,int count) { this(ingredient,count,false); }
        public Entry { if (ingredient==null || count<1 || count>16) throw new IllegalArgumentException("Invalid mixing entry"); }
        public boolean test(ItemStack s) { return water ? isWater(s) : !isWater(s)&&ingredient.test(s); }
        public static final Codec<Entry> CODEC=RecordCodecBuilder.<EntryData>create(i->i.group(
            Ingredient.CODEC_NONEMPTY.optionalFieldOf("ingredient").forGetter(EntryData::ingredient),
            Codec.STRING.optionalFieldOf("fluid").forGetter(EntryData::fluid),
            integer(1,16).optionalFieldOf("count",1).forGetter(EntryData::count)).apply(i,EntryData::new))
            .flatXmap(d -> d.ingredient.isPresent()==d.fluid.isPresent() || (d.fluid.isPresent()&&!d.fluid.get().equals("minecraft:water"))
                ? DataResult.error(()->"Choose item ingredient OR minecraft:water")
                : DataResult.success(new Entry(d.ingredient.orElse(Ingredient.EMPTY),d.count,d.fluid.isPresent())),
                e->DataResult.success(new EntryData(e.water?Optional.empty():Optional.of(e.ingredient),e.water?Optional.of("minecraft:water"):Optional.empty(),e.count)));
    }
    private record EntryData(Optional<Ingredient> ingredient,Optional<String> fluid,int count) {}
    private final List<Entry> entries;
    private final ItemStack result;
    private final int duration;
    private final boolean intermediate;
    private final BowlRecipeRules bowlRules;
    private volatile int[] minimumCompletionKinds;
    public MixingRecipe(List<Entry> entries,ItemStack result) { this(entries,result,0,false); }
    public MixingRecipe(List<Entry> entries,ItemStack result,int duration,boolean intermediate) {
        this(entries, result, duration, intermediate, BowlRecipeRules.DEFAULT);
    }
    public MixingRecipe(List<Entry> entries, ItemStack result, int duration, boolean intermediate, BowlRecipeRules bowlRules) {
        long total=entries.stream().mapToLong(Entry::count).sum();
        if(total<1||total>16||!GrindingRecipe.validResult(result)||duration<0||duration>72000||(intermediate&&result.getCount()>16))
            throw new IllegalArgumentException("Invalid mixing size/result/duration");
        this.entries=List.copyOf(entries);this.result=result.copy();this.duration=duration;this.intermediate=intermediate;
        this.bowlRules=bowlRules;
    }
    public static ItemStack waterUnit() {
        var stack=new ItemStack(Items.WATER_BUCKET);var tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("streetfood_core_water_unit",true);
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));return stack;
    }
    public static boolean isWater(ItemStack s) {
        var data=s.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        return s.is(Items.WATER_BUCKET)&&data!=null&&data.copyTag().getBoolean("streetfood_core_water_unit");
    }
    public List<Entry> entries() { return entries; }
    public BowlRecipeRules bowlRules() { return bowlRules; }
    public int duration() { return duration; }
    public boolean intermediate() { return intermediate; }
    public boolean accepts(ItemStack s) { return entries.stream().anyMatch(e->e.test(s)); }
    public int inputCount() { return entries.stream().mapToInt(Entry::count).sum(); }
    public ItemStack output(int multiplier) {
        long count=(long)result.getCount()*multiplier;
        return count<1||count>result.getMaxStackSize()||(intermediate&&count>16)?ItemStack.EMPTY:result.copyWithCount((int)count);
    }
    /**
     * Reserves one batch across the GUI ingredient slots. Every occupied slot
     * must match an ingredient, but matching excess stays in its original slot.
     */
    public Optional<int[]> reserveOneBatch(List<ItemStack> stacks) {
        if (stacks.size() > 9) throw new IllegalArgumentException("Bowl has nine ingredient slots");
        for (var stack : stacks) {
            if (!stack.isEmpty() && !accepts(stack)) return Optional.empty();
        }
        var units = new ArrayList<Entry>();
        for (var entry : entries) {
            for (int unit = 0; unit < entry.count; unit++) units.add(entry);
        }
        int[] used = new int[stacks.size()];
        return reserve(units, stacks, used, 0, 0, new HashSet<>()) ? Optional.of(used) : Optional.empty();
    }

    private static boolean reserve(List<Entry> units, List<ItemStack> stacks, int[] used,
                                   int index, long assigned, Set<Long> visited) {
        if (index == units.size()) return true;
        // Five bits per slot hold 0–16 reserved units. Their sum gives index.
        if (!visited.add(assigned)) return false;
        Entry entry = units.get(index);
        for (int slot = 0; slot < stacks.size(); slot++) {
            ItemStack stack = stacks.get(slot);
            if (used[slot] >= stack.getCount() || !entry.test(stack)) continue;
            used[slot]++;
            if (reserve(units, stacks, used, index + 1, assigned + (1L << (5 * slot)), visited)) return true;
            used[slot]--;
        }
        return false;
    }

    public boolean feasible(List<ItemStack> units,int multiplier,boolean exact) {
        if(multiplier<1||multiplier>16)return false;
        int total=inputCount()*multiplier;
        if(total>16||total<units.size()||(exact&&total!=units.size())||output(multiplier).isEmpty())return false;
        List<Entry> slots=new ArrayList<>();
        for(Entry e:entries)for(int j=0;j<e.count*multiplier;j++)slots.add(e);
        int[] masks=new int[units.size()];
        for(int j=0;j<units.size();j++) {
            if(units.get(j).getCount()!=1)return false;
            for(int k=0;k<slots.size();k++)if(slots.get(k).test(units.get(j)))masks[j]|=1<<k;
            if(masks[j]==0)return false;
        }
        return allocate(masks,0,0,new HashSet<>());
    }
    /** A completion must fit the kind limit too, not just allocate currently present units. */
    public boolean feasibleCompletion(List<ItemStack> units,int multiplier,int maxKinds) {
        if(!feasible(units,multiplier,false))return false;
        Set<Object> present=new HashSet<>();
        int covered=0;
        for(ItemStack unit:units){
            present.add(isWater(unit)?"minecraft:water":unit.getItem());
            covered|=entryMask(unit);
        }
        int budget=maxKinds-present.size();
        if(budget<0)return false;
        int missing=((1<<entries.size())-1)&~covered;
        return completionKinds()[missing]<=budget;
    }

    private int entryMask(ItemStack stack) {
        int mask=0;
        for(int j=0;j<entries.size();j++)if(entries.get(j).test(stack))mask|=1<<j;
        return mask;
    }

    /**
     * Exact finite set-cover DP over at most 16 entry predicates, not over item combinations.
     * Equivalent item/tag choices collapse into one coverage mask. Downward closure costs
     * O(16*2^16), partition DP at most O(3^16), memory O(2^16), once per recipe instance.
     * New recipe instances on reload rebuild tag coverage. Existing-unit allocation is checked
     * separately: once selected kinds cover every predicate, all still-free slots are fillable.
     */
    private int[] completionKinds() {
        int[] cached=minimumCompletionKinds;
        if(cached!=null)return cached;
        int states=1<<entries.size();
        boolean[] oneKind=new boolean[states];
        Set<Item> seen=new HashSet<>();
        for(Entry entry:entries)if(!entry.water())for(ItemStack candidate:entry.ingredient().getItems())
            if(seen.add(candidate.getItem()))oneKind[entryMask(candidate)]=true;
        oneKind[entryMask(waterUnit())]=true;
        for(int bit=1;bit<states;bit<<=1)for(int mask=0;mask<states;mask++)
            if((mask&bit)==0)oneKind[mask]|=oneKind[mask|bit];
        int[] minimum=new int[states];Arrays.fill(minimum,17);minimum[0]=0;
        for(int mask=1;mask<states;mask++){
            if(oneKind[mask]){minimum[mask]=1;continue;}
            int first=Integer.lowestOneBit(mask);
            for(int subset=mask;subset!=0;subset=(subset-1)&mask)
                if((subset&first)!=0&&oneKind[subset])minimum[mask]=Math.min(minimum[mask],1+minimum[mask^subset]);
        }
        minimumCompletionKinds=minimum;
        return minimum;
    }

    private boolean allocate(int[] masks,int index,int used,Set<Long> failed) {
        if(index==masks.length)return true;
        long key=((long)index<<32)|used;if(failed.contains(key))return false;
        int available=masks[index]&~used;
        while(available!=0){int bit=Integer.lowestOneBit(available);available^=bit;if(allocate(masks,index+1,used|bit,failed))return true;}
        failed.add(key);return false;
    }
    public static List<RecipeHolder<MixingRecipe>> recipes(ServerLevel level) {
        return level.getRecipeManager().getAllRecipesFor(ModContent.MIXING_TYPE.get()).stream().sorted(Comparator.comparing(h->h.id().toString())).toList();
    }
    @Override public boolean matches(MixingInput input,Level level) { return input.size()%inputCount()==0&&feasible(input.stacks(),input.size()/inputCount(),true); }
    @Override public ItemStack assemble(MixingInput input,HolderLookup.Provider r) { return output(input.size()/inputCount()); }
    @Override public ItemStack getResultItem(HolderLookup.Provider r) { return result.copy(); }
    @Override public boolean canCraftInDimensions(int w,int h) { return w*h>=inputCount(); }
    @Override public boolean isSpecial() { return true; }
    @Override public NonNullList<Ingredient> getIngredients() { var out=NonNullList.<Ingredient>create();for(Entry e:entries)for(int j=0;j<e.count;j++)out.add(e.water?Ingredient.of(Items.WATER_BUCKET):e.ingredient);return out; }
    @Override public RecipeSerializer<?> getSerializer() { return ModContent.MIXING_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModContent.MIXING_TYPE.get(); }
    public static final class Serializer implements RecipeSerializer<MixingRecipe> {
        private record Data(List<Entry> entries,ItemStack result,int duration,boolean intermediate,BowlRecipeRules bowlRules) {}
        private static final MapCodec<MixingRecipe> CODEC=RecordCodecBuilder.<Data>mapCodec(i->i.group(
            Entry.CODEC.listOf().fieldOf("ingredients").forGetter(r->r.entries),
            GrindingRecipe.STACK_CODEC.fieldOf("result").forGetter(r->r.result),
            integer(0,72000).optionalFieldOf("processing_ticks",0).forGetter(r->r.duration),
            Codec.BOOL.optionalFieldOf("intermediate",false).forGetter(r->r.intermediate),
            BowlRecipeRules.CODEC.optionalFieldOf("bowl", BowlRecipeRules.DEFAULT).forGetter(r->r.bowlRules)).apply(i,Data::new)).flatXmap(d->{
                try{return DataResult.success(new MixingRecipe(d.entries,d.result,d.duration,d.intermediate,d.bowlRules));}
                catch(IllegalArgumentException error){return DataResult.error(error::getMessage);}
            },r->DataResult.success(new Data(r.entries,r.result,r.duration,r.intermediate,r.bowlRules)));
        private static final StreamCodec<io.netty.buffer.ByteBuf, BowlRecipeRules> RULES_STREAM =
            net.minecraft.network.codec.ByteBufCodecs.fromCodec(BowlRecipeRules.CODEC);
        private static final StreamCodec<RegistryFriendlyByteBuf,MixingRecipe> STREAM=StreamCodec.of((b,r)->{
            b.writeVarInt(r.entries.size());for(Entry e:r.entries){b.writeBoolean(e.water);Ingredient.CONTENTS_STREAM_CODEC.encode(b,e.ingredient);b.writeVarInt(e.count);}
            ItemStack.STREAM_CODEC.encode(b,r.result);b.writeVarInt(r.duration);b.writeBoolean(r.intermediate);RULES_STREAM.encode(b,r.bowlRules);
        },b->{int n=b.readVarInt();if(n<1||n>16)throw new IllegalArgumentException("Entry count");List<Entry> e=new ArrayList<>();for(int j=0;j<n;j++){boolean w=b.readBoolean();e.add(new Entry(Ingredient.CONTENTS_STREAM_CODEC.decode(b),b.readVarInt(),w));}return new MixingRecipe(e,ItemStack.STREAM_CODEC.decode(b),b.readVarInt(),b.readBoolean(),RULES_STREAM.decode(b));});
        public MapCodec<MixingRecipe> codec(){return CODEC;}
        public StreamCodec<RegistryFriendlyByteBuf,MixingRecipe> streamCodec(){return STREAM;}
    }
}
