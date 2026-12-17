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

public final class MixingBowlMenu extends AbstractContainerMenu {
    private static final int MACHINE = 12, HOTBAR = 39, END = 48;
    private final ContainerData data;
    private final MixingBowlBlockEntity owner;
    private final MixingBowlGuiState state;

    public MixingBowlMenu(int syncId, Inventory inventory) {
        this(syncId, inventory, null, null);
    }

    MixingBowlMenu(int syncId, Inventory inventory, MixingBowlBlockEntity owner, MixingBowlGuiState state) {
        super(ModContent.MIXING_BOWL_MENU.get(), syncId);
        this.owner = owner;
        this.state = state;
        data = state == null ? new SimpleContainerData(5) : new ContainerData() {
            @Override public int get(int index) {
                return switch (index) {
                    case 0 -> state.progress();
                    case 1 -> state.action();
                    case 2 -> state.blocked();
                    case 3 -> state.internalMask() | (state.bufferVessel() == null ? 0 : 1 << MixingBowlGuiState.BUFFER);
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
            addSlot(new Slot(machine, i, 13 + i % 3 * 18, 19 + i / 3 * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return !processing() && !internal(index); }
                @Override public boolean mayPickup(Player player) { return !processing() && !internal(index); }
            });
        }
        addSlot(new Slot(machine, 9, 90, 37) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return false; }
        });
        addSlot(new Slot(machine, 10, 148, 19));
        addSlot(new Slot(machine, 11, 148, 55) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        for (int i = 0; i < 27; i++) addSlot(new Slot(inventory, i + 9, 8 + i % 9 * 18, 84 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, 142));
    }

    public int progress() { return data.get(0); }
    public int action() { return data.get(1); }
    public int blocked() { return data.get(2); }
    public boolean isUncontainedSlot(int index) {
        return index >= 0 && index <= MixingBowlGuiState.BUFFER && internal(index);
    }
    public int amount() { return data.get(4); }
    private boolean processing() { return blocked() == 1; }
    private boolean internal(int index) { return (data.get(3) & (1 << index)) != 0; }

    @Override public boolean stillValid(Player player) { return owner == null || owner.canUseBowlGui(player); }

    @Override public boolean clickMenuButton(Player player, int button) {
        return button == 0 && state != null && stillValid(player) && state.start();
    }

    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.index != MixingBowlGuiState.BUFFER && super.canTakeItemForPickAll(stack, slot);
    }

    @Override public void clicked(int index, int button, ClickType type, Player player) {
        if (!stillValid(player) || (type == ClickType.CLONE && index >= 0 && index < MACHINE)) return;
        if (index >= 0 && index < MixingBowlGuiState.BUFFER && internal(index)) {
            if (state != null && type == ClickType.PICKUP && getCarried().isEmpty()) state.returnToBuffer(index);
            return;
        }
        if (index == MixingBowlGuiState.BUFFER) {
            if (state != null && type == ClickType.PICKUP && getCarried().isEmpty()) state.transfer();
            return;
        }
        if (index == MixingBowlGuiState.OUTPUT && !getSlot(index).hasItem()
                && type == ClickType.PICKUP && getCarried().isEmpty()) {
            if (state != null) state.collect();
            return;
        }
        super.clicked(index, button, type, player);
        if (state != null) state.captureSlots();
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= END || index == MixingBowlGuiState.BUFFER) return ItemStack.EMPTY;
        Slot slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        var original = stack.copy();
        boolean moved;
        if (index < MACHINE) {
            moved = moveItemStackTo(stack, MACHINE, END, true);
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
        for (int index = 0; index < MixingBowlGuiState.BUFFER && !source.isEmpty(); index++) {
            var slot = getSlot(index);
            ItemStack target = slot.getItem();
            if (!slot.mayPlace(source) || !ItemStack.isSameItemSameComponents(target, source)) continue;
            int moved = Math.min(source.getCount(), slot.getMaxStackSize(source) - target.getCount());
            if (moved <= 0) continue;
            target.grow(moved);
            source.shrink(moved);
            slot.setChanged();
        }
        for (int index = 0; index < MixingBowlGuiState.BUFFER && !source.isEmpty(); index++) {
            var slot = getSlot(index);
            if (!slot.hasItem() && slot.mayPlace(source)) {
                slot.setByPlayer(source.split(slot.getMaxStackSize(source)));
            }
        }
        return source.getCount() != original;
    }

}
