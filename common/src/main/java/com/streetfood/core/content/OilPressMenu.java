package com.streetfood.core.content;

import java.util.function.Predicate;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class OilPressMenu extends AbstractContainerMenu {
    private static final int MACHINE_SLOTS = 3;
    private static final int HOTBAR_START = 30;
    private static final int END = 39;
    private final ContainerData data;
    private final Predicate<Player> mayUse;

    public OilPressMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new SimpleContainer(MACHINE_SLOTS), new SimpleContainerData(2), player -> true);
    }

    OilPressMenu(int id, Inventory playerInventory, Container inventory, ContainerData data, Predicate<Player> mayUse) {
        super(ModContent.OIL_PRESS_MENU.get(), id);
        this.data = data;
        this.mayUse = mayUse;
        addDataSlots(data);
        addSlot(new InputSlot(inventory, OilPressBlockEntity.FLOWERS, 18, OilPressBlockEntity.BATCH,
            stack -> !hasReadyOil() && stack.is(Items.SUNFLOWER)));
        addSlot(new InputSlot(inventory, OilPressBlockEntity.VESSEL, 54, 1, OilPressBlockEntity::isVessel));
        addSlot(new Slot(inventory, OilPressBlockEntity.OUTPUT, 112, 36) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public int getMaxStackSize() { return 1; }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, 9 + row * 9 + column, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, 8 + column * 18, 142));
        }
    }

    public int elapsedTicks() { return data.get(0); }
    public boolean hasReadyOil() { return data.get(1) != 0; }

    @Override public boolean stillValid(Player player) { return mayUse.test(player); }

    @Override public void clicked(int slot, int button, ClickType type, Player player) {
        if (!stillValid(player) || (type == ClickType.CLONE && slot >= 0 && slot < MACHINE_SLOTS)) return;
        super.clicked(slot, button, type, player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var source = slot.getItem();
        var original = source.copy();
        boolean moved;
        if (index < MACHINE_SLOTS) {
            moved = moveItemStackTo(source, MACHINE_SLOTS, END, true);
        } else if (source.is(Items.SUNFLOWER)) {
            moved = slots.get(OilPressBlockEntity.FLOWERS).mayPlace(source)
                && moveItemStackTo(source, OilPressBlockEntity.FLOWERS, OilPressBlockEntity.FLOWERS + 1, false);
        } else if (OilPressBlockEntity.isVessel(source)) {
            moved = slots.get(OilPressBlockEntity.VESSEL).mayPlace(source)
                && moveItemStackTo(source, OilPressBlockEntity.VESSEL, OilPressBlockEntity.VESSEL + 1, false);
        } else if (index < HOTBAR_START) {
            moved = moveItemStackTo(source, HOTBAR_START, END, false);
        } else {
            moved = moveItemStackTo(source, MACHINE_SLOTS, HOTBAR_START, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (source.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, source);
        return original;
    }

    private final class InputSlot extends Slot {
        private final int capacity;
        private final Predicate<ItemStack> accepts;

        private InputSlot(Container container, int index, int y, int capacity, Predicate<ItemStack> accepts) {
            super(container, index, 49, y);
            this.capacity = capacity;
            this.accepts = accepts;
        }

        @Override public boolean mayPlace(ItemStack stack) { return elapsedTicks() == 0 && accepts.test(stack); }
        @Override public boolean mayPickup(Player player) { return elapsedTicks() == 0; }
        @Override public int getMaxStackSize() { return capacity; }
    }
}
