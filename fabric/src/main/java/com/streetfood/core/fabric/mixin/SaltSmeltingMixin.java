package com.streetfood.core.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.streetfood.core.content.SaltFurnace;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractFurnaceBlockEntity.class)
abstract class SaltSmeltingMixin {
    @WrapOperation(method = "serverTick", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;canBurn(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/item/crafting/RecipeHolder;Lnet/minecraft/core/NonNullList;I)Z"), require = 2)
    private static boolean streetfood$checkBatchCapacity(RegistryAccess registries, RecipeHolder<?> recipe,
                                                        NonNullList<ItemStack> items, int limit,
                                                        Operation<Boolean> original,
                                                        @Local(argsOnly = true) AbstractFurnaceBlockEntity furnace) {
        if (!original.call(registries, recipe, items, limit)) {
            return false;
        }
        if (!SaltFurnace.matches(furnace, recipe, items.get(0))) {
            return true;
        }
        ItemStack result = recipe.value().getResultItem(registries);
        ItemStack output = items.get(2);
        return output.getCount() + result.getCount()
                <= Math.min(limit, output.isEmpty() ? result.getMaxStackSize() : output.getMaxStackSize());
    }

    @WrapOperation(method = "serverTick", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;burn(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/item/crafting/RecipeHolder;Lnet/minecraft/core/NonNullList;I)Z"))
    private static boolean streetfood$completeBatch(RegistryAccess registries, RecipeHolder<?> recipe,
                                                    NonNullList<ItemStack> items, int limit,
                                                    Operation<Boolean> original,
                                                    @Local(argsOnly = true) AbstractFurnaceBlockEntity furnace) {
        boolean salt = SaltFurnace.matches(furnace, recipe, items.get(0));
        boolean occupied = salt && !items.get(2).isEmpty();
        boolean completed = original.call(registries, recipe, items, limit);
        if (salt && completed) {
            if (occupied) {
                // Vanilla 1.21.1 increments an existing output by one.
                items.get(2).grow(recipe.value().getResultItem(registries).getCount() - 1);
            }
            ((SaltFurnace) furnace).streetfood$leaveSaltBucket();
        }
        return completed;
    }
}
