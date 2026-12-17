package com.streetfood.core.content;

import com.streetfood.core.device.DeviceInformation;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class OilPressBlockEntity extends BlockEntity implements MenuProvider, DeviceInformation {
    @Override
    public Snapshot deviceInformation() {
        if (ready || !inventory.getItem(OUTPUT).isEmpty()) return DeviceInformation.status(DeviceInformation.ready());
        return canProcess() ? DeviceInformation.status(DeviceInformation.progress("press", elapsed, DURATION))
            : DeviceInformation.status();
    }

    static final int FLOWERS = 0, VESSEL = 1, OUTPUT = 2;
    public static final int BATCH = 4;
    public static final int DURATION = 200;
    private static final int VERSION = 2;

    private final SimpleContainer inventory = new SimpleContainer(3);
    // Legacy flowers may carry distinct components and therefore cannot share the new slot.
    private final List<ItemStack> recovery = new ArrayList<>();
    private int elapsed;
    private boolean ready;

    public OilPressBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.OIL_PRESS_ENTITY.get(), pos, state);
        inventory.addListener(container -> {
            if (level instanceof ServerLevel && !isRemoved() && ready && canFill()) {
                fill();
            }
            setChanged();
        });
    }

    @Override public Component getDisplayName() {
        return Component.translatable("container.streetfood_core.oil_press");
    }

    @Override public OilPressMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new OilPressMenu(id, playerInventory, inventory, new ContainerData() {
            @Override public int get(int index) {
                return index == 0 ? elapsed : (ready ? 1 : 0);
            }
            @Override public void set(int index, int value) { }
            @Override public int getCount() { return 2; }
        }, this::canUse);
    }

    boolean canUse(Player player) {
        return level != null && !isRemoved() && level.getBlockEntity(worldPosition) == this
            && player.level() == level && player.isAlive() && player.canInteractWithBlock(worldPosition, 0);
    }

    boolean hasReadyOil() {
        return ready;
    }

    private boolean canFill() {
        return inventory.getItem(OUTPUT).isEmpty()
            && inventory.getItem(VESSEL).getCount() == 1 && isVessel(inventory.getItem(VESSEL));
    }

    private boolean canProcess() {
        var flowers = inventory.getItem(FLOWERS);
        return flowers.is(Items.SUNFLOWER) && flowers.getCount() == BATCH && canFill();
    }

    static boolean isVessel(ItemStack stack) {
        return OilPressVessel.of(stack) != OilPressVessel.NONE;
    }

    private void fill() {
        var vessel = inventory.removeItemNoUpdate(VESSEL);
        if (!ready) inventory.removeItemNoUpdate(FLOWERS);
        ready = false;
        elapsed = 0;
        inventory.setItem(OUTPUT, OilPressVessel.of(vessel).productStack());
    }

    public static void tick(Level level, BlockPos pos, BlockState state, OilPressBlockEntity press) {
        if (!(level instanceof ServerLevel) || press.isRemoved() || level.getBlockEntity(pos) != press) return;
        if (press.ready && press.canFill()) {
            press.fill();
        } else if (!press.ready && press.canProcess()) {
            if (++press.elapsed == DURATION) press.fill();
            press.setChanged();
        } else if (press.elapsed != 0) {
            press.elapsed = 0;
            press.setChanged();
        }
    }

    List<ItemStack> drainOnRemoval() {
        var stacks = new ArrayList<>(recovery);
        recovery.clear();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.removeItemNoUpdate(i);
            if (!stack.isEmpty()) stacks.add(stack);
        }
        elapsed = 0;
        return stacks;
    }

    CompoundTag carriedOil() {
        var tag = new CompoundTag();
        tag.putInt("OilPressVersion", VERSION);
        tag.putBoolean("Ready", true);
        return tag;
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registry) {
        super.saveAdditional(tag, registry);
        tag.putInt("OilPressVersion", VERSION);
        tag.putInt("Elapsed", elapsed);
        tag.putBoolean("Ready", ready);
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (!stack.isEmpty()) tag.put("Slot" + i, stack.save(registry));
        }
        if (!recovery.isEmpty()) {
            var items = new ListTag();
            for (var stack : recovery) items.add(stack.save(registry));
            tag.put("Recovery", items);
        }
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registry) {
        super.loadAdditional(tag, registry);
        ready = false;
        elapsed = 0;
        recovery.clear();
        inventory.clearContent();
        int version = tag.getInt("OilPressVersion");
        if (version == 1) {
            loadLegacy(tag, registry);
        } else if (version == VERSION) {
            loadCurrent(tag, registry);
        }
    }

    private void loadLegacy(CompoundTag tag, HolderLookup.Provider registry) {
        var flowers = tag.getList("Flowers", Tag.TAG_COMPOUND);
        for (Tag entry : flowers) {
            ItemStack.parse(registry, entry).ifPresent(stack -> {
                var input = inventory.getItem(FLOWERS);
                if (stack.is(Items.SUNFLOWER) && stack.getCount() == 1 && input.getCount() < BATCH
                        && (input.isEmpty() || ItemStack.isSameItemSameComponents(input, stack))) {
                    inventory.setItem(FLOWERS, stack.copyWithCount(input.getCount() + 1));
                } else {
                    recovery.add(stack);
                }
            });
        }
        if (tag.contains("Vessel", Tag.TAG_COMPOUND) && !tag.getBoolean("VirtualVessel")) {
            ItemStack.parse(registry, tag.getCompound("Vessel")).ifPresent(stack -> store(VESSEL, stack));
        }
        ready = tag.getBoolean("Ready") && tag.getInt("Turns") == BATCH
            && tag.contains("Remaining", Tag.TAG_INT) && tag.getInt("Remaining") == 0
            && tag.contains("Lifting", Tag.TAG_BYTE) && !tag.getBoolean("Lifting")
            && tag.get("Flowers") instanceof ListTag && flowers.isEmpty();
    }

    private void loadCurrent(CompoundTag tag, HolderLookup.Provider registry) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            int index = slot;
            if (tag.contains("Slot" + slot, Tag.TAG_COMPOUND)) {
                ItemStack.parse(registry, tag.getCompound("Slot" + slot)).ifPresent(stack -> store(index, stack));
            }
        }
        for (Tag item : tag.getList("Recovery", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registry, item).ifPresent(recovery::add);
        }
        int savedElapsed = tag.getInt("Elapsed");
        ready = tag.getBoolean("Ready") && !tag.contains("Slot" + OUTPUT)
            && !tag.contains("Slot" + FLOWERS) && savedElapsed == 0;
        if (!ready && savedElapsed > 0 && savedElapsed < DURATION && canProcess()) elapsed = savedElapsed;
    }

    private void store(int slot, ItemStack stack) {
        boolean valid = switch (slot) {
            case FLOWERS -> stack.is(Items.SUNFLOWER) && stack.getCount() <= BATCH;
            case VESSEL -> isVessel(stack) && stack.getCount() == 1;
            case OUTPUT -> stack.getCount() == 1 && (stack.is(ModContent.SUNFLOWER_OIL_BOTTLE.get())
                || stack.is(ModContent.SUNFLOWER_OIL_BUCKET.get()));
            default -> false;
        };
        if (valid) inventory.setItem(slot, stack);
        else recovery.add(stack);
    }
}
