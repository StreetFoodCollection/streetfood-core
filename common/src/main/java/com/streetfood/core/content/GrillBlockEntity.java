package com.streetfood.core.content;

import com.streetfood.core.device.DeviceInformation;
import com.streetfood.core.heat.HeatSource;
import com.streetfood.core.recipe.GrillingRecipe;
import com.streetfood.core.recipe.GrindingRecipe;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class GrillBlockEntity extends BlockEntity implements HeatSource.Consumer, DeviceInformation {
    @Override
    public Snapshot deviceInformation() {
        var lines = new ArrayList<Component>();
        boolean heat = HeatSource.below(this) instanceof StoveBlockEntity stove && stove.hasAvailableHeat();
        for (int i = 0; i < slots.length; i++) {
            var slot = slots[i];
            var label = Component.translatable(DeviceInformation.PREFIX + "slot_number", i + 1);
            Component detail;
            if (slot.item().isEmpty()) {
                detail = Component.translatable(DeviceInformation.PREFIX + "slot_empty");
            } else if (slot.cooking()) {
                var progress = DeviceInformation.progress("grill", slot.progress(), slot.duration());
                var status = heat ? progress : Component.translatable(DeviceInformation.PREFIX + "paused", progress);
                detail = Component.translatable(DeviceInformation.PREFIX + "slot_product", slot.result().getHoverName(), status);
            } else {
                detail = slot.item().getHoverName();
                if (slot.duration() > 0 && slot.progress() == slot.duration()) {
                    detail = Component.translatable(DeviceInformation.PREFIX + "slot_product", detail, DeviceInformation.ready());
                }
            }
            lines.add(Component.translatable(DeviceInformation.PREFIX + "grill_slot", label, detail));
        }
        return DeviceInformation.status(lines);
    }

    private static final int SLOT_COUNT = 4;
    private static final Slot EMPTY = new Slot(ItemStack.EMPTY, ItemStack.EMPTY, null, 0, 0);
    private final Slot[] slots = new Slot[SLOT_COUNT];
    private long lastTick = Long.MIN_VALUE;
    private boolean ticking;
    private boolean checkedSupport;

    public GrillBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.GRILL_ENTITY.get(), pos, state);
        Arrays.fill(slots, EMPTY);
    }

    public ItemStack item(int index) {
        return slots[index].item().copy();
    }

    public int progress(int index) {
        return slots[index].progress();
    }

    boolean insert(int index, ItemStack offered) {
        if (ticking || !installed() || !slots[index].item().isEmpty()) return false;
        var selected = GrillingRecipe.select(level, offered);
        if (selected.isEmpty()) return false;
        var recipe = selected.get();
        ItemStack input = offered.copyWithCount(1);
        ItemStack result = recipe.value().assemble(new SingleRecipeInput(input), level.registryAccess());
        slots[index] = new Slot(input, result, recipe.id(), recipe.value().duration(), 0);
        changedAndSync();
        return true;
    }

    ItemStack retrieve(int index) {
        if (ticking || !installed() || slots[index].item().isEmpty()) return ItemStack.EMPTY;
        ItemStack owned = slots[index].item();
        slots[index] = EMPTY;
        changedAndSync();
        return owned;
    }

    List<ItemStack> drainForRemoval() {
        List<ItemStack> owned = new ArrayList<>(SLOT_COUNT);
        for (Slot slot : slots) {
            if (!slot.item().isEmpty()) owned.add(slot.item());
        }
        Arrays.fill(slots, EMPTY);
        setChanged();
        return owned;
    }

    private boolean installed() {
        return level instanceof ServerLevel && !isRemoved() && level.hasChunkAt(worldPosition)
                && level.getBlockEntity(worldPosition) == this;
    }

    @Override public boolean canAcceptHeat() {
        if (!installed() || lastTick == level.getGameTime()) return false;
        for (Slot slot : slots) {
            if (slot.cooking()) return true;
        }
        return false;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, GrillBlockEntity grill) {
        // Old saves lack LIT. Reconcile once even if the supporting stove has not changed state.
        if (!grill.checkedSupport) {
            grill.checkedSupport = true;
            BlockState current = level.getBlockState(pos);
            BlockState synchronizedState = GrillBlock.withStoveHeat(current, level.getBlockState(pos.below()));
            if (synchronizedState != current) level.setBlock(pos, synchronizedState, Block.UPDATE_CLIENTS);
        }
        if (grill.ticking || !grill.canAcceptHeat()) return;
        grill.ticking = true;
        try {
            HeatSource source = HeatSource.below(grill);
            boolean heated = source instanceof StoveBlockEntity stove && stove.requestHeat(grill);
            grill.lastTick = level.getGameTime();
            if (!heated || !grill.installed()) return;

            boolean completed = false;
            for (int i = 0; i < SLOT_COUNT; i++) {
                Slot slot = grill.slots[i];
                if (!slot.cooking()) continue;
                int progress = slot.progress() + 1;
                if (progress == slot.duration()) {
                    grill.slots[i] = new Slot(slot.result(), ItemStack.EMPTY, slot.recipe(), slot.duration(), progress);
                    completed = true;
                } else {
                    grill.slots[i] = new Slot(slot.item(), slot.result(), slot.recipe(), slot.duration(), progress);
                }
            }
            if (completed) grill.changedAndSync();
            else grill.setChanged();
        } finally {
            grill.ticking = false;
        }
    }

    private void changedAndSync() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        for (int i = 0; i < SLOT_COUNT; i++) {
            Slot slot = slots[i];
            if (slot.item().isEmpty()) continue;
            CompoundTag saved = new CompoundTag();
            saved.put("Item", slot.item().save(registries));
            if (slot.cooking()) saved.put("Result", slot.result().save(registries));
            if (slot.recipe() != null) saved.putString("Recipe", slot.recipe().toString());
            saved.putInt("Duration", slot.duration());
            saved.putInt("Progress", slot.progress());
            tag.put("Slot" + i, saved);
        }
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int i = 0; i < SLOT_COUNT; i++) {
            CompoundTag saved = tag.getCompound("Slot" + i);
            ItemStack item = readOne(saved, "Item", registries);
            slots[i] = EMPTY;
            if (item.isEmpty()) continue;
            ItemStack result = readOne(saved, "Result", registries);
            String id = saved.getString("Recipe");
            ResourceLocation recipe = id.isBlank() ? null : ResourceLocation.tryParse(id);
            int duration = saved.getInt("Duration");
            int progress = saved.getInt("Progress");
            if (recipe == null || !saved.contains("Duration", Tag.TAG_INT) || !saved.contains("Progress", Tag.TAG_INT)
                    || duration < 1 || duration > 72000 || progress < 0 || progress > duration
                    || (progress < duration && result.isEmpty())) {
                slots[i] = new Slot(item, ItemStack.EMPTY, null, 0, 0);
            } else {
                slots[i] = new Slot(item, progress == duration ? ItemStack.EMPTY : result, recipe, duration, progress);
            }
        }
    }

    private static ItemStack readOne(CompoundTag saved, String key, HolderLookup.Provider registries) {
        if (!saved.contains(key, Tag.TAG_COMPOUND)) return ItemStack.EMPTY;
        return GrindingRecipe.STACK_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), saved.getCompound(key))
                .result().filter(stack -> stack.getCount() == 1).orElse(ItemStack.EMPTY);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        // Vanilla skips empty block entity packet tags. Send an explicit full snapshot even after the last item leaves.
        tag.putBoolean("GrillSnapshot", true);
        return tag;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private record Slot(ItemStack item, ItemStack result, ResourceLocation recipe, int duration, int progress) {
        private boolean cooking() {
            return !result.isEmpty();
        }
    }
}
