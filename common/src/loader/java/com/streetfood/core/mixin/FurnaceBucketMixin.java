package com.streetfood.core.mixin;

import com.streetfood.core.content.SaltFurnace;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractFurnaceBlockEntity.class)
abstract class FurnaceBucketMixin implements SaltFurnace {
    @Shadow protected NonNullList<ItemStack> items;

    // Keep vanilla output and fuel-container extraction ahead of the returned bucket.
    @Unique private static final int[] STREETFOOD_DOWN_SLOTS = {2, 1, 0};
    @Unique private static final String STREETFOOD_BUCKET_TAG = "streetfood_core:returned_salt_bucket";
    // Vanilla hopper rollback restores the same stack reference. A later input replacement
    // has a different reference, so an ordinary manually inserted bucket is ineligible.
    @Unique private ItemStack streetfood$returnedBucket = ItemStack.EMPTY;

    @Override
    public void streetfood$leaveSaltBucket() {
        if (items.get(0).isEmpty()) {
            streetfood$returnedBucket = new ItemStack(Items.BUCKET);
            items.set(0, streetfood$returnedBucket);
        }
    }

    @Inject(method = "getSlotsForFace", at = @At("HEAD"), cancellable = true)
    private void streetfood$bottomSlots(Direction side, CallbackInfoReturnable<int[]> cir) {
        if (side == Direction.DOWN && streetfood$isRegularFurnace()) {
            cir.setReturnValue(STREETFOOD_DOWN_SLOTS);
        }
    }

    @Inject(method = "canPlaceItemThroughFace", at = @At("HEAD"), cancellable = true)
    private void streetfood$blockBottomInsertion(int slot, ItemStack stack, Direction side,
                                                 CallbackInfoReturnable<Boolean> cir) {
        if (slot == 0 && side == Direction.DOWN && streetfood$isRegularFurnace()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canTakeItemThroughFace", at = @At("HEAD"), cancellable = true)
    private void streetfood$onlyReturnedBucket(int slot, ItemStack stack, Direction side,
                                               CallbackInfoReturnable<Boolean> cir) {
        if (slot == 0 && side == Direction.DOWN && streetfood$isRegularFurnace()) {
            cir.setReturnValue(stack.is(Items.BUCKET) && streetfood$hasReturnedBucket());
        }
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void streetfood$saveBucketOwnership(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (streetfood$hasReturnedBucket()) {
            tag.putBoolean(STREETFOOD_BUCKET_TAG, true);
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void streetfood$loadBucketOwnership(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        streetfood$returnedBucket = tag.getBoolean(STREETFOOD_BUCKET_TAG) && streetfood$isRegularFurnace()
                ? items.get(0) : ItemStack.EMPTY;
    }

    @Unique
    private boolean streetfood$hasReturnedBucket() {
        return items.get(0) == streetfood$returnedBucket
                && streetfood$returnedBucket.is(Items.BUCKET) && streetfood$returnedBucket.getCount() == 1;
    }

    @Unique
    private boolean streetfood$isRegularFurnace() {
        return (Object) this instanceof FurnaceBlockEntity furnace
                && furnace.getType() == BlockEntityType.FURNACE && furnace.getBlockState().is(Blocks.FURNACE);
    }
}
