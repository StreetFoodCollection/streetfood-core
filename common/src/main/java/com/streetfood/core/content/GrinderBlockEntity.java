package com.streetfood.core.content;

import com.streetfood.core.device.DeviceInformation;

import com.streetfood.core.recipe.GrindingRecipe;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** No Container/WorldlyContainer, capability or transfer API: only player actions mutate ownership. */
public final class GrinderBlockEntity extends BlockEntity implements DeviceInformation {
    @Override
    public Snapshot deviceInformation() {
        if (!output.isEmpty()) return DeviceInformation.status(DeviceInformation.ready());
        return !input.isEmpty() && validSnapshot()
            ? DeviceInformation.status(DeviceInformation.progress("grind", completed, required))
            : DeviceInformation.status();
    }

    public static final int TURN_TICKS = 10;
    public enum State { EMPTY, LOADED, GRINDING, RESULT_READY }
    private ItemStack input = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;
    // Recipe output is a non-collectible snapshot, never a second owned resource.
    private ItemStack expectedOutput = ItemStack.EMPTY;
    private ResourceLocation recipeId;
    private int required, completed, remaining;

    public GrinderBlockEntity(BlockPos pos, BlockState state) { super(ModContent.GRINDER_ENTITY.get(), pos, state); }

    public State state() {
        if (!output.isEmpty()) return State.RESULT_READY;
        if (input.isEmpty()) return State.EMPTY;
        return completed > 0 || remaining > 0 ? State.GRINDING : State.LOADED;
    }
    public ItemStack input() { return input.copy(); }
    public ItemStack output() { return output.copy(); }
    public ResourceLocation recipeId() { return recipeId; }
    public int requiredTurns() { return required; }
    public int completedTurns() { return completed; }
    public int remainingTicks() { return remaining; }

    public boolean load(ItemStack offered) {
        if (!(level instanceof ServerLevel server) || state() != State.EMPTY || offered.isEmpty()) return false;
        var selected = GrindingRecipe.select(server, offered);
        if (selected.isEmpty()) return false;
        var recipe = selected.get().value();
        ItemStack result = recipe.result();
        if (!GrindingRecipe.validResult(result)) return false;
        input = offered.copyWithCount(1);
        expectedOutput = result;
        recipeId = selected.get().id();
        required = recipe.turns();
        changedAndSync();
        return true;
    }

    public boolean turn() {
        if (!(level instanceof ServerLevel) || input.isEmpty() || remaining != 0
                || !validSnapshot() || completed >= required) return false;
        remaining = TURN_TICKS;
        level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.25F, 0.9F);
        changedAndSync();
        return true;
    }

    /** A short per-BE ticker only counts down an already accepted manual action. */
    public static void tick(Level level, BlockPos pos, BlockState state, GrinderBlockEntity grinder) {
        if (grinder.remaining <= 0) return;
        grinder.remaining--;
        if (level.isClientSide) return; // Cosmetic countdown only. Never consume input or award progress on clients.
        if (grinder.remaining == 0) {
            grinder.completed++;
            if (grinder.completed == grinder.required) {
                grinder.input = ItemStack.EMPTY;
                grinder.output = grinder.expectedOutput.copy();
            }
            grinder.changedAndSync();
        } else grinder.setChanged(); // Exact remaining duration survives saves; no per-tick packets.
    }

    public float crankAngle(float partialTick) {
        return remaining > 0 ? 360F * Math.min(1F, (TURN_TICKS - remaining + partialTick) / TURN_TICKS) : 0;
    }

    /** Clear ownership before inventory delivery, including partially inserted Creative overflow. */
    public boolean retrieve(Player player, boolean cancel) {
        if (!(level instanceof ServerLevel) || player.isSpectator() || remaining != 0) return false;
        ItemStack returned;
        if (!output.isEmpty()) {
            ItemStack ready = output.copy();
            reset(); changedAndSync();
            var facing = getBlockState().getValue(GrinderBlock.FACING);
            var entity = new net.minecraft.world.entity.item.ItemEntity(level,
                worldPosition.getX()+.5+facing.getStepX()*.65, worldPosition.getY()+.24,
                worldPosition.getZ()+.5+facing.getStepZ()*.65, ready);
            entity.setDeltaMovement(facing.getStepX()*.12,.10,facing.getStepZ()*.12);
            entity.setDefaultPickUpDelay();level.addFreshEntity(entity);return true;
        }
        else if (cancel && !input.isEmpty()) returned = input.copy();
        else return false;
        reset();
        changedAndSync();
        ItemStack remainder = returned.copy();
        int before = player.getInventory().countItem(returned.getItem());
        player.getInventory().add(returned);
        remainder.shrink(player.getInventory().countItem(remainder.getItem()) - before);
        if (!remainder.isEmpty()) Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), remainder);
        return true;
    }

    public List<ItemStack> drainForRemoval() {
        if (!(level instanceof ServerLevel)) return List.of();
        ItemStack owned = !output.isEmpty() ? output : input;
        reset();
        setChanged();
        return owned.isEmpty() ? List.of() : List.of(owned.copy());
    }

    private boolean validSnapshot() {
        return recipeId != null && GrindingRecipe.validResult(expectedOutput) && required >= 1 && required <= GrindingRecipe.MAX_TURNS;
    }

    private void reset() {
        input = output = expectedOutput = ItemStack.EMPTY;
        recipeId = null;
        required = completed = remaining = 0;
    }

    private void changedAndSync() {
        setChanged();
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("GrinderVersion", 1);
        if (!input.isEmpty()) tag.put("Input", input.save(registries));
        if (!output.isEmpty()) tag.put("Output", output.save(registries));
        if (recipeId != null) tag.putString("Recipe", recipeId.toString());
        if (!expectedOutput.isEmpty()) tag.put("SnapshotResult", expectedOutput.save(registries));
        tag.putInt("Required", required);
        tag.putInt("Completed", completed);
        tag.putInt("Remaining", remaining);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        reset();
        if (tag.contains("Input")) {
            input = readStack(registries, tag.getCompound("Input")).filter(stack -> stack.getCount() == 1).orElse(ItemStack.EMPTY);
            if (input.isEmpty()) return; // Invalid or conflicting ownership is not turned into a product.
            recipeId = ResourceLocation.tryParse(tag.getString("Recipe"));
            expectedOutput = readStack(registries, tag.getCompound("SnapshotResult"))
                    .filter(GrindingRecipe::validResult).orElse(ItemStack.EMPTY);
            required = tag.getInt("Required");
            int progress = tag.getInt("Completed"), pending = tag.getInt("Remaining");
            if (tag.getInt("GrinderVersion") == 1 && validSnapshot() && progress >= 0 && progress < required && pending >= 0 && pending <= TURN_TICKS) {
                completed = progress;
                remaining = pending;
            } else {
                // Recover the valid original input for cancellation only. Never invent a replacement recipe.
                recipeId = null;
                expectedOutput = ItemStack.EMPTY;
                required = 0;
            }
        } else {
            output = readStack(registries, tag.getCompound("Output"))
                    .filter(GrindingRecipe::validResult).orElse(ItemStack.EMPTY);
            // A ready stack is already the owned product; metadata cannot recreate an input.
            if (!output.isEmpty()) {
                recipeId = ResourceLocation.tryParse(tag.getString("Recipe"));
                expectedOutput = output.copy();
                int savedRequired = tag.getInt("Required");
                if (savedRequired >= 1 && savedRequired <= GrindingRecipe.MAX_TURNS
                        && tag.getInt("Completed") == savedRequired) required = completed = savedRequired;
            }
        }
    }

    private static java.util.Optional<ItemStack> readStack(HolderLookup.Provider registries, CompoundTag tag) {
        return GrindingRecipe.STACK_CODEC.parse(registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), tag).result();
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
