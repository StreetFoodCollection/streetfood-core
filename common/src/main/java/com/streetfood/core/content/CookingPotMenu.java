package com.streetfood.core.content;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class CookingPotMenu extends AbstractContainerMenu {
    private static final int MACHINE = 13, HOTBAR = 40, END = 49;
    private final ContainerData data;
    private final CookingPotBlockEntity state;

    public CookingPotMenu(int syncId, Inventory inventory) {
        this(syncId, inventory, null);
    }

    CookingPotMenu(int syncId, Inventory inventory, CookingPotBlockEntity state) {
        super(ModContent.COOKING_POT_MENU.get(), syncId);
        this.state = state;
        data = state == null ? clientData() : new ContainerData() {
            @Override public int get(int index) {
                return switch (index) {
                    case 0 -> state.progress();
                    case 1 -> state.status();
                    case 2 -> (state.heatAvailable() ? 1 : 0) | (state.waterLocked() ? 2 : 0);
                    case 3 -> state.internalMask();
                    case 4 -> state.amount();
                    default -> 0;
                };
            }
            @Override public void set(int index, int value) { }
            @Override public int getCount() { return 5; }
        };
        addDataSlots(data);
        var machine = state == null ? new SimpleContainer(MACHINE) : state.slots;
        for (int i = 0; i < 9; i++) {
            int index = i;
            addSlot(new Slot(machine, i, 33 + i % 3 * 18, 19 + i / 3 * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return !processing() && !internal(index); }
                @Override public boolean mayPickup(Player player) { return !processing() && !internal(index); }
            });
        }
        addSlot(new Slot(machine, 9, 97, 37) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return false; }
        });
        addSlot(new Slot(machine, 10, 151, 19));
        addSlot(new Slot(machine, 11, 151, 55) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(machine, CookingPotBlockEntity.WATER, 9, 37) {
            @Override public boolean mayPlace(ItemStack stack) {
                return !waterLocked() && CookingPotBlockEntity.acceptsWater(stack);
            }
            @Override public boolean mayPickup(Player player) { return !waterLocked(); }
            @Override public int getMaxStackSize() { return 1; }
        });
        for (int i = 0; i < 27; i++) addSlot(new Slot(inventory, i + 9, 8 + i % 9 * 18, 84 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, 142));
    }

    private static ContainerData clientData() {
        var data = new SimpleContainerData(5);
        data.set(1, CookingPotBlockEntity.NO_RECIPE | (com.streetfood.core.recipe.CookingRecipe.Action.values().length << 4));
        return data;
    }

    public int progress() { return data.get(0); }
    public int action() { return data.get(1) >> 4; }
    public int blocked() { return data.get(1) & 15; }
    public int bufferCenterX() { return getSlot(CookingPotBlockEntity.BUFFER).x + 8; }
    public boolean heatAvailable() { return (data.get(2) & 1) != 0; }
    private boolean waterLocked() { return state == null ? (data.get(2) & 2) != 0 : state.waterLocked(); }
    public boolean isUncontainedSlot(int index) {
        return index >= 0 && index <= CookingPotBlockEntity.BUFFER && internal(index);
    }
    public int amount() { return data.get(4); }
    private boolean processing() { return state == null ? blocked() == CookingPotBlockEntity.PROCESSING : state.processing(); }
    private boolean internal(int index) {
        int mask = state == null ? data.get(3) : state.internalMask();
        return (mask & (1 << index)) != 0;
    }

    @Override public boolean stillValid(Player player) { return state == null || state.canUse(player); }

    private boolean current(Player player) {
        return stillValid(player) && (state == null || player.containerMenu == this);
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        return button == 0 && state != null && current(player) && state.start();
    }

    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.index != CookingPotBlockEntity.BUFFER && super.canTakeItemForPickAll(stack, slot);
    }

    @Override public void clicked(int index, int button, ClickType type, Player player) {
        if (!current(player) || (type == ClickType.CLONE && index >= 0 && index < MACHINE)) return;
        if (index >= 0 && index < CookingPotBlockEntity.BUFFER && internal(index)) {
            if (state != null && type == ClickType.PICKUP && getCarried().isEmpty()) state.returnToBuffer(index);
            return;
        }
        if (index == CookingPotBlockEntity.BUFFER) {
            if (state != null && type == ClickType.PICKUP && getCarried().isEmpty()) state.transfer();
            return;
        }
        if (index == CookingPotBlockEntity.OUTPUT && !getSlot(index).hasItem()
                && type == ClickType.PICKUP && getCarried().isEmpty()) {
            if (state != null) state.collect();
            return;
        }
        super.clicked(index, button, type, player);
        if (state != null) state.captureSlots();
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!current(player) || index < 0 || index >= END || index == CookingPotBlockEntity.BUFFER) return ItemStack.EMPTY;
        Slot slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        var original = stack.copy();
        boolean moved;
        if (index < MACHINE) {
            moved = moveItemStackTo(stack, MACHINE, END, true);
        } else if (!getSlot(CookingPotBlockEntity.WATER).hasItem()
                && getSlot(CookingPotBlockEntity.WATER).mayPlace(stack)) {
            getSlot(CookingPotBlockEntity.WATER).setByPlayer(stack.split(1));
            moved = true;
        } else if (!processing()) {
            moved = moveToIngredients(stack);
        } else {
            moved = index < HOTBAR ? moveItemStackTo(stack, HOTBAR, END, false)
                : moveItemStackTo(stack, MACHINE, HOTBAR, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        if (state != null) state.captureSlots();
        return original;
    }
    private boolean moveToIngredients(ItemStack source) {
        int original = source.getCount();
        // Vanilla merging can bypass mayPlace for matching stacks. Check it
        // before every merge so internal ingredients cannot receive physical items.
        for (int index = 0; index < CookingPotBlockEntity.BUFFER && !source.isEmpty(); index++) {
            var slot = getSlot(index);
            ItemStack target = slot.getItem();
            if (!slot.mayPlace(source) || !ItemStack.isSameItemSameComponents(target, source)) continue;
            int moved = Math.min(source.getCount(), slot.getMaxStackSize(source) - target.getCount());
            if (moved <= 0) continue;
            target.grow(moved);
            source.shrink(moved);
            slot.setChanged();
        }
        for (int index = 0; index < CookingPotBlockEntity.BUFFER && !source.isEmpty(); index++) {
            var slot = getSlot(index);
            if (!slot.hasItem() && slot.mayPlace(source)) {
                slot.setByPlayer(source.split(slot.getMaxStackSize(source)));
            }
        }
        return source.getCount() != original;
    }

}
