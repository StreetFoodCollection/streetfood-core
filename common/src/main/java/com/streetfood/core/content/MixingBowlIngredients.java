package com.streetfood.core.content;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Per-slot ownership plus an overflow queue populated only when importing legacy contents. */
public final class MixingBowlIngredients {
    public static final int SLOT_COUNT = 9;
    private static final Entry EMPTY = new Entry(ItemStack.EMPTY, null);
    private final NonNullList<Entry> slots = NonNullList.withSize(SLOT_COUNT, EMPTY);
    private final ArrayDeque<Entry> recovery = new ArrayDeque<>();

    /** A vessel ID marks internal contents. Such contents never leave as a physical stack. */
    public record Entry(ItemStack stack, ResourceLocation vessel) {
        public Entry {
            stack = stack.copy();
            if (stack.isEmpty()) vessel = null;
        }

        @Override public ItemStack stack() { return stack.copy(); }
        public boolean internal() { return vessel != null; }
    }

    public Entry get(int slot) { return slots.get(slot); }

    public void set(int slot, Entry entry) {
        if (entry.stack.getCount() > entry.stack.getMaxStackSize()) {
            throw new IllegalArgumentException("Ingredient stack exceeds capacity");
        }
        slots.set(slot, entry);
        refill();
    }

    void updatePhysical(net.minecraft.world.Container source) {
        for (int i = 0; i < slots.size(); i++) {
            if (!slots.get(i).internal()) slots.set(i, new Entry(source.getItem(i), null));
        }
        refill();
    }

    public boolean recoveryPending() { return !recovery.isEmpty(); }

    public void migrate(List<Entry> legacy) {
        slots.clear();
        recovery.clear();
        for (Entry entry : legacy) {
            if (!entry.stack.isEmpty()) recovery.addLast(entry);
        }
        refill();
    }

    private void refill() {
        while (!recovery.isEmpty()) {
            var waiting = recovery.removeFirst();
            int remaining = waiting.stack.getCount();
            for (int index = 0; index < slots.size() && remaining > 0; index++) {
                var stored = slots.get(index);
                if (stored.stack.isEmpty() || !java.util.Objects.equals(stored.vessel, waiting.vessel)
                    || !ItemStack.isSameItemSameComponents(stored.stack, waiting.stack)) continue;
                int moved = Math.min(remaining, stored.stack.getMaxStackSize() - stored.stack.getCount());
                if (moved > 0) {
                    slots.set(index, new Entry(stored.stack.copyWithCount(stored.stack.getCount() + moved), stored.vessel));
                    remaining -= moved;
                }
            }
            for (int index = 0; index < slots.size() && remaining > 0; index++) {
                if (!slots.get(index).stack.isEmpty()) continue;
                int moved = Math.min(remaining, waiting.stack.getMaxStackSize());
                slots.set(index, new Entry(waiting.stack.copyWithCount(moved), waiting.vessel));
                remaining -= moved;
            }
            if (remaining > 0) {
                recovery.addFirst(new Entry(waiting.stack.copyWithCount(remaining), waiting.vessel));
                return;
            }
        }
    }

    public List<ItemStack> drainPhysical() {
        List<ItemStack> drops = new ArrayList<>();
        for (var entry : slots) if (!entry.internal() && !entry.stack.isEmpty()) drops.add(entry.stack());
        for (var entry : recovery) if (!entry.internal()) drops.add(entry.stack());
        slots.clear();
        recovery.clear();
        return drops;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        var inventory = new ListTag();
        for (int slot = 0; slot < slots.size(); slot++) {
            if (slots.get(slot).stack.isEmpty()) continue;
            var item = encode(slots.get(slot), registries);
            item.putInt("Slot", slot);
            inventory.add(item);
        }
        tag.put("Slots", inventory);
        var overflow = new ListTag();
        for (var entry : recovery) overflow.add(encode(entry, registries));
        tag.put("Recovery", overflow);
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        slots.clear();
        recovery.clear();
        var inventory = tag.getList("Slots", Tag.TAG_COMPOUND);
        for (int index = 0; index < inventory.size(); index++) {
            var item = inventory.getCompound(index);
            if (!item.contains("Slot", Tag.TAG_INT)) continue;
            int slot = item.getInt("Slot");
            if (slot < 0 || slot >= SLOT_COUNT || !slots.get(slot).stack.isEmpty()) continue;
            slots.set(slot, decode(item, registries));
        }
        var overflow = tag.getList("Recovery", Tag.TAG_COMPOUND);
        for (int i = 0; i < overflow.size(); i++) {
            var entry = decode(overflow.getCompound(i), registries);
            if (!entry.stack.isEmpty()) recovery.addLast(entry);
        }
        refill();
    }

    private static CompoundTag encode(Entry entry, HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.put("Stack", entry.stack.save(registries));
        if (entry.internal()) tag.putString("Vessel", entry.vessel.toString());
        return tag;
    }

    private static Entry decode(CompoundTag tag, HolderLookup.Provider registries) {
        var stack = ItemStack.parse(registries, tag.getCompound("Stack")).orElse(ItemStack.EMPTY);
        ResourceLocation vessel = null;
        if (tag.contains("Vessel")) {
            vessel = ResourceLocation.tryParse(tag.getString("Vessel"));
            if (vessel == null) return EMPTY; // Never treat malformed internal contents as physical.
        }
        return stack.isEmpty() ? EMPTY : new Entry(stack, vessel);
    }
}
