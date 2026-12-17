package com.streetfood.core.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.streetfood.core.content.ModContent;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** One item, one validated output and a bounded amount of manual work. */
public final class GrindingRecipe implements Recipe<SingleRecipeInput> {
    public static final int MAX_TURNS = 64;
    // 1.21.1 ItemStack.CODEC defaults even an invalid explicit count to 1 via orElse(1).
    // Validate the raw count before delegating component/item/max-stack validation to Minecraft.
    public static final Codec<ItemStack> STACK_CODEC = new Codec<>() {
        @Override public <T> DataResult<T> encode(ItemStack stack, DynamicOps<T> ops, T prefix) {
            return validResult(stack) ? ItemStack.STRICT_CODEC.encode(stack, ops, prefix)
                    : DataResult.error(() -> "Empty or oversized grinding stack");
        }
        @Override public <T> DataResult<Pair<ItemStack, T>> decode(DynamicOps<T> ops, T value) {
            return ops.getMap(value).flatMap(fields -> {
                T raw = fields.get("count");
                DataResult<Number> count = raw == null ? DataResult.success(1) : ops.getNumberValue(raw);
                return count.flatMap(number -> {
                    double n = number.doubleValue();
                    if (n < 1 || n > 99 || n != Math.rint(n)) return DataResult.error(() -> "Invalid explicit grinding stack count");
                    return ItemStack.STRICT_CODEC.decode(ops, value).flatMap(pair -> validResult(pair.getFirst())
                            ? DataResult.success(pair) : DataResult.error(() -> "Empty or oversized grinding stack"));
                });
            });
        }
    };
    private static final Codec<Integer> TURNS_CODEC = new Codec<>() {
        @Override public <T> DataResult<T> encode(Integer turns, DynamicOps<T> ops, T prefix) {
            return Codec.intRange(1, MAX_TURNS).encode(turns, ops, prefix);
        }
        @Override public <T> DataResult<Pair<Integer, T>> decode(DynamicOps<T> ops, T value) {
            return ops.getNumberValue(value).flatMap(number -> {
                double n = number.doubleValue();
                return n >= 1 && n <= MAX_TURNS && n == Math.rint(n)
                        ? DataResult.success(Pair.of((int) n, ops.empty()))
                        : DataResult.error(() -> "Grinding turns must be an integer in 1..64");
            });
        }
    };
    private final Ingredient ingredient;
    private final ItemStack result;
    private final int turns;

    public GrindingRecipe(Ingredient ingredient, ItemStack result, int turns) {
        if (!validResult(result) || turns < 1 || turns > MAX_TURNS)
            throw new IllegalArgumentException("Invalid grinding ingredient/result/turns");
        // A bound item tag may be empty. Native ingredient network encoding then becomes EMPTY;
        // keep that harmless unmatchable recipe syncable. Explicit [] is rejected by JSON CODEC_NONEMPTY.
        this.ingredient = java.util.Objects.requireNonNull(ingredient);
        this.result = result.copy();
        this.turns = turns;
    }

    public static boolean validResult(ItemStack result) {
        return !result.isEmpty() && result.getCount() <= result.getMaxStackSize();
    }

    public int turns() { return turns; }
    public ItemStack result() { return result.copy(); }

    /** Full namespaced ID ordering gives deterministic precedence across addon/datapack recipes. */
    public static Optional<RecipeHolder<GrindingRecipe>> select(ServerLevel level, ItemStack stack) {
        SingleRecipeInput input = new SingleRecipeInput(stack.copyWithCount(1));
        return level.getRecipeManager().getAllRecipesFor(ModContent.GRINDING_TYPE.get()).stream()
                .filter(holder -> holder.value().matches(input, level))
                .min(Comparator.comparing(holder -> holder.id().toString()));
    }

    @Override public boolean matches(SingleRecipeInput input, Level level) {
        return input.getItem(0).getCount() == 1 && ingredient.test(input.getItem(0));
    }
    @Override public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) { return result(); }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return result(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= 1; }
    @Override public boolean isSpecial() { return true; }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.of(Ingredient.EMPTY, ingredient); }
    @Override public RecipeSerializer<?> getSerializer() { return ModContent.GRINDING_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModContent.GRINDING_TYPE.get(); }

    public static final class Serializer implements RecipeSerializer<GrindingRecipe> {
        private static final MapCodec<GrindingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(recipe -> recipe.ingredient),
                STACK_CODEC.fieldOf("result").forGetter(recipe -> recipe.result),
                TURNS_CODEC.fieldOf("turns").forGetter(GrindingRecipe::turns)).apply(instance, GrindingRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, GrindingRecipe> STREAM = StreamCodec.of(
                (buffer, recipe) -> {
                    Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.ingredient);
                    ItemStack.STREAM_CODEC.encode(buffer, recipe.result);
                    buffer.writeVarInt(recipe.turns);
                }, buffer -> new GrindingRecipe(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer),
                        ItemStack.STREAM_CODEC.decode(buffer), buffer.readVarInt()));
        @Override public MapCodec<GrindingRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, GrindingRecipe> streamCodec() { return STREAM; }
    }
}
