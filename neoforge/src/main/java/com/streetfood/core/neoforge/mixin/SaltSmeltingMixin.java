package com.streetfood.core.neoforge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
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
            "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;burn(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/item/crafting/RecipeHolder;Lnet/minecraft/core/NonNullList;ILnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;)Z"))
    private static boolean streetfood$completeBatch(RegistryAccess registries, RecipeHolder<?> recipe,
                                                    NonNullList<ItemStack> items, int limit,
                                                    AbstractFurnaceBlockEntity furnace, Operation<Boolean> original) {
        boolean salt = SaltFurnace.matches(furnace, recipe, items.get(0));
        boolean completed = original.call(registries, recipe, items, limit, furnace);
        if (salt && completed) {
            ((SaltFurnace) furnace).streetfood$leaveSaltBucket();
        }
        return completed;
    }
}
