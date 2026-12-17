package com.streetfood.core.heat;

import java.util.function.Function;
import java.util.function.ToIntFunction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** The two native furnace/item-stack hooks; no recipe or device framework. */
public final class StoveFuel {
    private static ToIntFunction<ItemStack> burn=stack->AbstractFurnaceBlockEntity.getFuel().getOrDefault(stack.getItem(),0);
    private static Function<ItemStack,ItemStack> remainder=stack->stack.getItem().hasCraftingRemainingItem()
            ?new ItemStack(stack.getItem().getCraftingRemainingItem()):ItemStack.EMPTY;
    private StoveFuel() {}
    public static void configure(ToIntFunction<ItemStack> burnTime,Function<ItemStack,ItemStack> craftingRemainder){
        burn=java.util.Objects.requireNonNull(burnTime);remainder=java.util.Objects.requireNonNull(craftingRemainder);
    }
    public static int ticks(ItemStack stack){return stack.isEmpty()?0:Math.max(0,burn.applyAsInt(stack.copyWithCount(1)));}
    public static ItemStack remainder(ItemStack unit){return remainder.apply(unit).copy();}
}
