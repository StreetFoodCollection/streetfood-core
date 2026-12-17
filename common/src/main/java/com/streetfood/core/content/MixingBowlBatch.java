package com.streetfood.core.content;

import com.streetfood.core.recipe.MixingRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;

/** Calculate ingredient and remainder placement before starting an atomic operation. */
public final class MixingBowlBatch {
    private MixingBowlBatch() { }

    public static Optional<List<MixingBowlIngredients.Entry>> reserve(MixingRecipe recipe, MixingBowlIngredients ingredients) {
        return reserve(recipe, ingredients, true);
    }

    static Optional<List<MixingBowlIngredients.Entry>> reserve(MixingRecipe recipe, MixingBowlIngredients ingredients,
                                                               boolean normalizeWater) {
        if (ingredients.recoveryPending()) return Optional.empty();
        var before = new ArrayList<MixingBowlIngredients.Entry>(MixingBowlIngredients.SLOT_COUNT);
        for (int i = 0; i < MixingBowlIngredients.SLOT_COUNT; i++) before.add(ingredients.get(i));
        var consumption = recipe.reserveOneBatch(before.stream().map(entry -> normalizeWater ? normalized(entry.stack()) : entry.stack()).toList());
        if (consumption.isEmpty()) return Optional.empty();
        var counts = consumption.orElseThrow();
        var after = new ArrayList<>(before);
        for (int i = 0; i < counts.length; i++) {
            var entry = before.get(i);
            ItemStack stack = entry.stack();
            if (counts[i] > 0) after.set(i,
                new MixingBowlIngredients.Entry(stack.copyWithCount(stack.getCount() - counts[i]), entry.vessel()));
        }
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] == 0 || before.get(i).internal()) continue;
            ItemStack stack = before.get(i).stack();
            var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
            var remainder = recipe.bowlRules().packagedRemainders().get(key);
            var kind = Items.AIR;
            if (remainder != null) {
                kind = BuiltInRegistries.ITEM.get(remainder);
                if (kind == Items.AIR) return Optional.empty();
            } else if (normalizeWater) {
                if (stack.is(Items.WATER_BUCKET) && !MixingRecipe.isWater(stack)) kind = Items.BUCKET;
                else if (isWaterPotion(stack)) kind = Items.GLASS_BOTTLE;
            }
            if (kind != Items.AIR && !placeRemainder(after, i, new ItemStack(kind, counts[i]))) return Optional.empty();
        }
        return Optional.of(List.copyOf(after));
    }

    static ItemStack normalized(ItemStack stack) {
        if (stack.is(Items.WATER_BUCKET) || isWaterPotion(stack)) {
            return MixingRecipe.waterUnit().copyWithCount(stack.getCount());
        }
        return stack;
    }

    static boolean isWaterPotion(ItemStack stack) {
        if (!stack.is(Items.POTION)) return false;
        var potion = stack.get(DataComponents.POTION_CONTENTS);
        return potion != null && potion.is(Potions.WATER) && potion.customEffects().isEmpty();
    }

    private static boolean placeRemainder(List<MixingBowlIngredients.Entry> slots, int original, ItemStack supply) {
        if (slots.get(original).stack().isEmpty()) put(slots, original, supply, ItemStack.EMPTY);
        for (int i = 0; i < slots.size() && !supply.isEmpty(); i++) {
            var owned = slots.get(i);
            ItemStack target = owned.stack();
            if (!owned.internal() && ItemStack.isSameItemSameComponents(target, supply)) put(slots, i, supply, target);
        }
        for (int i = 0; i < slots.size() && !supply.isEmpty(); i++) {
            if (slots.get(i).stack().isEmpty()) put(slots, i, supply, ItemStack.EMPTY);
        }
        return supply.isEmpty();
    }

    private static void put(List<MixingBowlIngredients.Entry> slots, int slot, ItemStack supply, ItemStack previous) {
        int moved = Math.min(supply.getCount(), supply.getMaxStackSize() - previous.getCount());
        slots.set(slot, new MixingBowlIngredients.Entry(supply.copyWithCount(previous.getCount() + moved), null));
        supply.shrink(moved);
    }
}
