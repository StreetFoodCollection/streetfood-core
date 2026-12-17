package com.streetfood.core.fabric.mixin;

import com.streetfood.core.content.KitchenKnifeItem;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric lacks a native anvil-update event; stop only enchanting this knife, including Creative bypass. */
@Mixin(AnvilMenu.class)
public abstract class KitchenKnifeAnvilMixin {
    @Shadow @Final private DataSlot cost;
    @Inject(method="createResult",at=@At("HEAD"),cancellable=true)
    private void streetfood_core$rejectKnifeEnchantment(CallbackInfo ci){
        var menu=(AnvilMenu)(Object)this;
        if(KitchenKnifeItem.blocksAnvilEnchanting(menu.getSlot(0).getItem(),menu.getSlot(1).getItem())){
            menu.getSlot(2).set(ItemStack.EMPTY);cost.set(0);menu.broadcastChanges();ci.cancel();
        }
    }
}
