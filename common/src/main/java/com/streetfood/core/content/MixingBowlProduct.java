package com.streetfood.core.content;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** A product portion's identity includes its native stack components and vessel rule. */
public final class MixingBowlProduct {
    public static final int CAPACITY = 64;
    private ItemStack product = ItemStack.EMPTY;
    private ResourceLocation vessel;

    public boolean canAdd(ItemStack batch, ResourceLocation requiredVessel) {
        return !batch.isEmpty() && product.getCount() + batch.getCount() <= CAPACITY
            && (product.isEmpty() || (ItemStack.isSameItemSameComponents(product, batch)
                && java.util.Objects.equals(vessel, requiredVessel)));
    }

    public boolean addBatch(ItemStack batch, ResourceLocation requiredVessel) {
        if (!canAdd(batch, requiredVessel)) return false;
        product = batch.copyWithCount(product.getCount() + batch.getCount());
        vessel = requiredVessel;
        return true;
    }

    ResourceLocation requiredVessel() { return vessel; }

    public ItemStack contents() { return product.copy(); }

    public ItemStack collect(ItemStack offeredVessels) {
        if (product.isEmpty()) return ItemStack.EMPTY;
        if (vessel == null) {
            return take(Math.min(product.getCount(), product.getMaxStackSize()));
        }
        if (offeredVessels.isEmpty() || !BuiltInRegistries.ITEM.getKey(offeredVessels.getItem()).equals(vessel)) {
            return ItemStack.EMPTY;
        }
        offeredVessels.shrink(1);
        return take(1);
    }

    public boolean transferTo(MixingBowlIngredients ingredients, int slot) {
        if (product.isEmpty() || vessel == null || ingredients.recoveryPending()) return false;
        var entry = ingredients.get(slot);
        var existing = entry.stack();
        if (!existing.isEmpty() && (!vessel.equals(entry.vessel()) ||
                !ItemStack.isSameItemSameComponents(product, existing) ||
                existing.getCount() >= existing.getMaxStackSize())) return false;
        ingredients.set(slot, new MixingBowlIngredients.Entry(product.copyWithCount(existing.getCount() + 1), vessel));
        take(1);
        return true;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        if (product.isEmpty()) return tag;
        tag.put("Product", product.copyWithCount(1).save(registries));
        tag.putInt("Portions", product.getCount());
        if (vessel != null) tag.putString("Vessel", vessel.toString());
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        product = ItemStack.EMPTY;
        vessel = null;
        if (!tag.contains("Product", Tag.TAG_COMPOUND) || !tag.contains("Portions", Tag.TAG_INT)) return;
        int count = tag.getInt("Portions");
        if (count < 1 || count > CAPACITY) return;
        var stored = ItemStack.parse(registries, tag.getCompound("Product")).orElse(ItemStack.EMPTY);
        if (stored.getCount() != 1) return;
        if (tag.contains("Vessel")) {
            var required = ResourceLocation.tryParse(tag.getString("Vessel"));
            if (required == null) return;
            vessel = required;
        }
        product = stored.copyWithCount(count);
    }

    public java.util.List<ItemStack> drainPhysical() {
        var physical = new java.util.ArrayList<ItemStack>();
        if (vessel == null) {
            while (!product.isEmpty()) physical.add(take(Math.min(product.getCount(), product.getMaxStackSize())));
        }
        product = ItemStack.EMPTY;
        vessel = null;
        return physical;
    }

    private ItemStack take(int count) {
        var taken = product.split(count);
        if (product.isEmpty()) vessel = null;
        return taken;
    }
}
