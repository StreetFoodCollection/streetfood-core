package com.streetfood.core.neoforge.mixin;

import com.streetfood.core.client.MixingBowlScreen;
import com.streetfood.core.client.CookingPotScreen;
import com.streetfood.core.client.UncontainedSprites;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractContainerScreen.class)
abstract class MixingBowlSlotSpriteMixin {
    // Only replace the item art. Vanilla still draws decorations and tooltips from the real stack.
    @Redirect(method = "renderSlotContents", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;renderItem(Lnet/minecraft/world/item/ItemStack;III)V"))
    private void streetfood$renderBowlSprite(GuiGraphics graphics, ItemStack stack, int x, int y, int seed,
                                           GuiGraphics slotGraphics, ItemStack contents, Slot slot, String count) {
        if (((Object) this instanceof MixingBowlScreen bowl && bowl.getMenu().isUncontainedSlot(slot.index))
                || ((Object) this instanceof CookingPotScreen pot && pot.getMenu().isUncontainedSlot(slot.index))) {
            var texture = UncontainedSprites.texture(stack);
            if (texture != null) {
                graphics.blit(texture, x, y, 0, 0, 16, 16, 16, 16);
                return;
            }
        }
        graphics.renderItem(stack, x, y, seed);
    }

    @Redirect(method = "renderSlotContents", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V"))
    private void streetfood$renderBowlCount(GuiGraphics graphics, Font font, ItemStack stack, int x, int y,
                                          String label, GuiGraphics slotGraphics, ItemStack contents, Slot slot, String count) {
        // The read-only buffer uses a one-item display stack and a separately synchronized quantity.
        if (slot.index == 9 && !stack.isEmpty()) {
            int amount = switch ((Object) this) {
                case MixingBowlScreen bowl -> bowl.getMenu().amount();
                case CookingPotScreen pot -> pot.getMenu().amount();
                default -> 0;
            };
            if (amount > 1) label = Integer.toString(amount);
        }
        graphics.renderItemDecorations(font, stack, x, y, label);
    }
}
