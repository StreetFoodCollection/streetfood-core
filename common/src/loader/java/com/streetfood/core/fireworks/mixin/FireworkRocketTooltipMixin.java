package com.streetfood.core.fireworks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.streetfood.core.fireworks.RegionalFireworkTooltips;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Fireworks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FireworkRocketItem.class)
abstract class FireworkRocketTooltipMixin {
    @WrapOperation(method = "appendHoverText", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/component/Fireworks;addToTooltip(Lnet/minecraft/world/item/Item$TooltipContext;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V"))
    private void streetfood$regionalShapes(Fireworks fireworks, Item.TooltipContext context,
            Consumer<Component> output, TooltipFlag flag, Operation<Void> original, ItemStack stack) {
        original.call(fireworks, context, RegionalFireworkTooltips.rocket(stack, fireworks, output), flag);
    }
}
