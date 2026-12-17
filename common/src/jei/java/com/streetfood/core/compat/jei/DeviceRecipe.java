package com.streetfood.core.compat.jei;

import com.streetfood.core.content.GrinderBlockEntity;
import com.streetfood.core.content.ModContent;
import com.streetfood.core.content.OilPressBlockEntity;
import com.streetfood.core.content.OilPressVessel;
import com.streetfood.core.recipe.CookingRecipe;
import com.streetfood.core.recipe.MixingRecipe;
import com.streetfood.core.recipe.RoastingRecipe;
import com.streetfood.core.roasting.SkewerBatch;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;

record DeviceRecipe(ResourceLocation id, List<Slot> inputs, List<Slot> requirements,
                    Slot output, List<Component> details, Skewers skewers) {
    record Slot(List<ItemStack> stacks, List<Component> notes) {
        Slot(ItemStack stack) { this(List.of(stack), List.of()); }
        Slot(List<ItemStack> stacks, Component note) { this(stacks, List.of(note)); }
    }

    record Skewers(List<ItemStack> loaded, List<ItemStack> roasted) {}

    static <I extends RecipeInput, R extends Recipe<I>> List<DeviceRecipe> project(
            RecipeManager manager, RecipeType<R> type, Function<RecipeHolder<R>, DeviceRecipe> projection) {
        return manager.getAllRecipesFor(type).stream().map(projection).toList();
    }

    static Slot counted(Ingredient ingredient, int count) {
        return new Slot(Arrays.stream(ingredient.getItems()).map(stack -> stack.copyWithCount(count)).toList(), List.of());
    }

    static DeviceRecipe single(ResourceLocation id, Ingredient ingredient, ItemStack result, Component... details) {
        return new DeviceRecipe(id, List.of(counted(ingredient, 1)), List.of(), new Slot(result), List.of(details), null);
    }

    static Component label(String key, Object... args) {
        return Component.translatable("jei.streetfood_core." + key, args);
    }

    static Component time(String key, int ticks) {
        return label(key, BigDecimal.valueOf(ticks).divide(BigDecimal.valueOf(20)).stripTrailingZeros().toPlainString(), ticks);
    }

    private static List<ItemStack> water(int count) {
        return List.of(new ItemStack(Items.WATER_BUCKET, count),
            PotionContents.createItemStack(Items.POTION, Potions.WATER).copyWithCount(count));
    }

    static DeviceRecipe mixing(ResourceLocation id, MixingRecipe recipe) {
        var details = new ArrayList<Component>();
        details.add(Component.translatable("container.streetfood_core.mixing_bowl.action." + recipe.bowlRules().action().getSerializedName()));
        details.add(recipe.duration() == 0 ? label("instant") : time("loaded_time", recipe.duration()));
        if (recipe.intermediate()) details.add(label("intermediate"));
        return batch(id, recipe, List.of(), new ArrayList<>(), details);
    }

    static DeviceRecipe cooking(ResourceLocation id, CookingRecipe recipe) {
        var inputs = new ArrayList<Slot>();
        var requirements = new ArrayList<Slot>();
        switch (recipe.waterMode()) {
            case NONE -> { }
            case INGREDIENT -> inputs.add(new Slot(water(1), label("water_consumed")));
            case STEAM -> requirements.add(new Slot(water(1), label("water_retained")));
        }
        var details = new ArrayList<Component>();
        details.add(Component.translatable("container.streetfood_core.cooking_pot.action." + recipe.action().getSerializedName()));
        details.add(time("heated_time", recipe.ticks()));
        details.add(label("stove"));
        details.add(label("water." + recipe.waterMode().getSerializedName()));
        return batch(id, recipe.batch(), inputs, requirements, details);
    }

    private static DeviceRecipe batch(ResourceLocation id, MixingRecipe recipe, List<Slot> extraInputs,
                                      List<Slot> requirements, List<Component> details) {
        var inputs = new ArrayList<Slot>();
        for (var entry : recipe.entries()) {
            if (entry.water()) {
                var sources = water(entry.count());
                var notes = new ArrayList<Component>();
                notes.add(label("mixing_water", entry.count()));
                var bucketRemainder = remainder(recipe, Items.WATER_BUCKET, Items.BUCKET);
                var bottleRemainder = remainder(recipe, Items.POTION, Items.GLASS_BOTTLE);
                if (bucketRemainder != null) notes.add(bucketRemainder);
                if (bottleRemainder != null) notes.add(bottleRemainder);
                inputs.add(new Slot(sources, notes));
            } else {
                var slot = counted(entry.ingredient(), entry.count());
                var notes = slot.stacks().stream().map(ItemStack::getItem).distinct()
                    .map(item -> remainder(recipe, item, Items.AIR))
                    .filter(java.util.Objects::nonNull).toList();
                inputs.add(new Slot(slot.stacks(), notes));
            }
        }
        inputs.addAll(extraInputs);
        var result = recipe.output(1);
        recipe.bowlRules().outputVessel().ifPresent(vessel -> {
            requirements.add(new Slot(List.of(new ItemStack(BuiltInRegistries.ITEM.get(vessel))),
                label("vessel")));
            details.add(label("packaging"));
        });
        return new DeviceRecipe(id, inputs, requirements, new Slot(result), details, null);
    }

    private static Component remainder(MixingRecipe recipe, Item input,
                                       Item fallback) {
        var remainderId = recipe.bowlRules().packagedRemainders().get(BuiltInRegistries.ITEM.getKey(input));
        var item = remainderId == null ? fallback : BuiltInRegistries.ITEM.get(remainderId);
        return item == Items.AIR ? null : label("remainder", input.getDescription(), item.getDescription());
    }

    static DeviceRecipe oil(ResourceLocation id, OilPressVessel vessel) {
        return new DeviceRecipe(id, List.of(new Slot(new ItemStack(Items.SUNFLOWER, OilPressBlockEntity.BATCH)),
            new Slot(vessel.containerStack())), List.of(), new Slot(vessel.productStack()),
            List.of(label("automatic"), time("loaded_time", OilPressBlockEntity.DURATION)), null);
    }

    static Component turns(int turns) {
        return label("turns", turns, GrinderBlockEntity.TURN_TICKS);
    }

    static DeviceRecipe roasting(RecipeHolder<RoastingRecipe> holder, List<RecipeHolder<RoastingRecipe>> recipes,
                                 boolean hasLoadingRecipe) {
        var recipe = holder.value();
        var rod = new ItemStack(ModContent.METAL_SKEWER.get());
        var meat = counted(recipe.ingredient(), 1);
        var loaded = new ArrayList<ItemStack>();
        var roasted = new ArrayList<ItemStack>();
        if (hasLoadingRecipe) {
            for (var candidate : meat.stacks()) {
                var grid = new ArrayList<ItemStack>();
                grid.add(rod);
                for (int i = 0; i < recipe.inputCount(); i++) grid.add(candidate.copyWithCount(1));
                var input = CraftingInput.of(grid.size(), 1, grid);
                if (recipes.stream().filter(other -> other.id().toString().compareTo(holder.id().toString()) < 0)
                        .anyMatch(other -> !other.value().snapshot(other.id(), input).isEmpty())) continue;
                var snapshot = recipe.snapshot(holder.id(), input);
                var batch = SkewerBatch.from(snapshot);
                if (batch == null) continue;
                loaded.add(snapshot);
                roasted.add(new SkewerBatch(batch.recipe(), batch.inputs(), batch.result(), batch.duration(),
                    batch.duration(), batch.portions(), batch.remaining(), batch.visual()).stackFrom(snapshot));
            }
        }
        var inputs = new ArrayList<Slot>();
        inputs.add(new Slot(List.of(rod), label("skewer")));
        for (int i = 0; i < recipe.inputCount(); i++) inputs.add(meat);
        var details = new ArrayList<>(List.of(label("load_skewer"), time("heated_time", recipe.duration()),
            label("roaster_fuel"), label("portions", recipe.portions())));
        if (loaded.isEmpty() || loaded.size() != meat.stacks().size()) {
            loaded.clear();
            roasted.clear();
            details.add(label("no_preview"));
        }
        return new DeviceRecipe(holder.id(), inputs,
            List.of(new Slot(List.of(new ItemStack(ModContent.KITCHEN_KNIFE.get())), label("knife"))),
            new Slot(List.of(recipe.result()), label("slice")), details, new Skewers(loaded, roasted));
    }
}
