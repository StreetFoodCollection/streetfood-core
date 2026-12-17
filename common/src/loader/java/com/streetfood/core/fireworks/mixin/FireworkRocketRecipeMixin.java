package com.streetfood.core.fireworks.mixin;

import com.streetfood.core.content.ModContent;
import com.streetfood.core.fireworks.RegionalFireworkData;
import com.streetfood.core.fireworks.RegionalFireworks;
import java.util.ArrayList;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.FireworkRocketRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FireworkRocketRecipe.class)
abstract class FireworkRocketRecipeMixin {
    @Inject(method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("RETURN"))
    private void streetfood$associatePatterns(CraftingInput input, HolderLookup.Provider registries,
            CallbackInfoReturnable<ItemStack> callback) {
        var result = callback.getReturnValue();
        var fireworks = result.get(DataComponents.FIREWORKS);
        if (!result.is(Items.FIREWORK_ROCKET) || fireworks == null || fireworks.explosions().isEmpty()) {
            return;
        }

        // Match native row-major selection, including ordinary stars and gaps in the grid.
        var patterns = new ArrayList<Optional<ResourceLocation>>(fireworks.explosions().size());
        for (var stack : input.items()) {
            if (stack.is(Items.FIREWORK_STAR) && stack.has(DataComponents.FIREWORK_EXPLOSION)) {
                int index = patterns.size();
                if (index >= fireworks.explosions().size()
                        || !fireworks.explosions().get(index).equals(stack.get(DataComponents.FIREWORK_EXPLOSION))) {
                    return;
                }
                patterns.add(RegionalFireworks.starPatternId(stack));
            }
        }
        if (patterns.size() == fireworks.explosions().size() && patterns.stream().anyMatch(Optional::isPresent)) {
            result.set(ModContent.REGIONAL_FIREWORK.get(), new RegionalFireworkData(patterns));
        }
    }
}
