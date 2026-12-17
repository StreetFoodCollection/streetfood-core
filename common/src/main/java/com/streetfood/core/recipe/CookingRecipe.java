package com.streetfood.core.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.streetfood.core.content.ModContent;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public final class CookingRecipe implements Recipe<MixingInput> {
    public enum Action implements StringRepresentable {
        COOK, STEAM, SIMMER, BOIL, BREW, REDUCE;

        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public enum WaterMode implements StringRepresentable {
        NONE, INGREDIENT, STEAM;

        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    private final Definition definition;
    private final MixingRecipe batch;

    private CookingRecipe(Definition definition) {
        this.definition = definition;
        if (definition.entries.stream().anyMatch(MixingRecipe.Entry::water)) {
            throw new IllegalArgumentException("Cooking water belongs in the dedicated water slot");
        }
        if (definition.vessel.stream().anyMatch(id -> !knownItem(id))
                || definition.remainders.entrySet().stream().anyMatch(
                    entry -> !knownItem(entry.getKey()) || !knownItem(entry.getValue()))) {
            throw new IllegalArgumentException("Unknown or empty cooking vessel or remainder");
        }
        batch = new MixingRecipe(definition.entries, definition.result, definition.ticks, false,
            new BowlRecipeRules(BowlRecipeRules.Action.MIX, definition.vessel, definition.remainders));
    }

    private static boolean knownItem(ResourceLocation id) {
        return BuiltInRegistries.ITEM.containsKey(id) && !id.equals(ResourceLocation.withDefaultNamespace("air"));
    }

    public MixingRecipe batch() { return batch; }
    public Action action() { return definition.action; }
    public WaterMode waterMode() { return definition.waterMode; }
    public int ticks() { return definition.ticks; }
    public ResourceLocation vessel() { return definition.vessel.orElse(null); }
    public ItemStack result() { return batch.output(1); }

    @Override public boolean matches(MixingInput input, Level level) {
        return input.size() <= 9 && batch.reserveOneBatch(input.stacks()).isPresent();
    }
    @Override public ItemStack assemble(MixingInput input, HolderLookup.Provider registries) { return result(); }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return result(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= batch.inputCount(); }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return ModContent.COOKING_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModContent.COOKING_TYPE.get(); }

    private record Definition(List<MixingRecipe.Entry> entries, ItemStack result, Action action, WaterMode waterMode,
                              int ticks, Optional<ResourceLocation> vessel, Map<ResourceLocation, ResourceLocation> remainders) {}

    public static final class Serializer implements RecipeSerializer<CookingRecipe> {
        private static final MapCodec<CookingRecipe> CODEC = RecordCodecBuilder.<Definition>mapCodec(i -> i.group(
            MixingRecipe.Entry.CODEC.listOf().fieldOf("ingredients").forGetter(Definition::entries),
            GrindingRecipe.STACK_CODEC.fieldOf("result").forGetter(Definition::result),
            StringRepresentable.fromEnum(Action::values).fieldOf("action").forGetter(Definition::action),
            StringRepresentable.fromEnum(WaterMode::values).fieldOf("water_mode").forGetter(Definition::waterMode),
            MixingRecipe.integer(1, 72000).fieldOf("cooking_ticks").forGetter(Definition::ticks),
            ResourceLocation.CODEC.optionalFieldOf("output_vessel").forGetter(Definition::vessel),
            Codec.unboundedMap(ResourceLocation.CODEC, ResourceLocation.CODEC)
                .optionalFieldOf("packaged_remainders", Map.of()).forGetter(Definition::remainders)
        ).apply(i, Definition::new)).flatXmap(definition -> {
            try {
                return DataResult.success(new CookingRecipe(definition));
            } catch (IllegalArgumentException error) {
                return DataResult.error(error::getMessage);
            }
        }, recipe -> DataResult.success(recipe.definition));

        @Override public MapCodec<CookingRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, CookingRecipe> streamCodec() {
            return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());
        }
    }
}
