package com.streetfood.core.content;

import net.minecraft.util.StringRepresentable;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum OilPressVessel implements StringRepresentable {
    NONE("none", () -> Items.AIR, () -> Items.AIR),
    BOTTLE("bottle", () -> Items.GLASS_BOTTLE, () -> ModContent.SUNFLOWER_OIL_BOTTLE.get()),
    BUCKET("bucket", () -> Items.BUCKET, () -> ModContent.SUNFLOWER_OIL_BUCKET.get());

    private final String id;

    private final Supplier<Item> container;
    private final Supplier<Item> product;

    OilPressVessel(String id, Supplier<Item> container, Supplier<Item> product) {
        this.id = id;
        this.container = container;
        this.product = product;
    }

    public ItemStack containerStack() { return new ItemStack(container.get()); }
    public ItemStack productStack() { return new ItemStack(product.get()); }

    static OilPressVessel of(ItemStack stack) {
        if (stack.is(BOTTLE.container.get())) return BOTTLE;
        if (stack.is(BUCKET.container.get())) return BUCKET;
        return NONE;
    }

    @Override public String getSerializedName() {
        return id;
    }
}
