package com.streetfood.core.content;

import com.streetfood.core.device.DeviceInformation;
import com.streetfood.core.heat.HeatSource;
import com.streetfood.core.recipe.CookingRecipe;
import com.streetfood.core.recipe.CookingRecipe.Action;
import com.streetfood.core.recipe.CookingRecipe.WaterMode;
import com.streetfood.core.recipe.MixingRecipe;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Machine inventory is exposed only through the validated menu. */
public final class CookingPotBlockEntity extends BlockEntity implements MenuProvider, HeatSource.Consumer, DeviceInformation {
    static final int BUFFER = 9, VESSEL = 10, OUTPUT = 11, WATER = 12;
    static final int READY = 0, PROCESSING = 1, NO_RECIPE = 2, WATER_REQUIRED = 3,
        PRODUCT_BLOCKED = 4, REMAINDER_BLOCKED = 5, AMBIGUOUS = 6;
    private final MixingBowlIngredients ingredients = new MixingBowlIngredients();
    private final MixingBowlProduct buffer = new MixingBowlProduct();
    final SimpleContainer slots = new SimpleContainer(13);
    private Batch batch;
    private int remaining;

    private record Batch(MixingBowlIngredients after, ItemStack product, ResourceLocation vessel, Action action,
                         WaterMode waterMode, ItemStack water, int duration) {}
    private record Selection(CookingRecipe recipe, int blocked) {}

    public CookingPotBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.COOKING_POT_ENTITY.get(), pos, state);
    }

    private boolean installed() {
        return level instanceof ServerLevel && !isRemoved() && level.hasChunkAt(worldPosition)
            && level.getBlockEntity(worldPosition) == this;
    }

    boolean canUse(Player player) {
        return installed() && player.level() == level && player.isAlive() && !player.isSpectator()
            && player.canInteractWithBlock(worldPosition, 0);
    }

    @Override public Component getDisplayName() {
        return Component.translatable("block.streetfood_core.cooking_pot");
    }

    @Override public CookingPotMenu createMenu(int id, Inventory inventory, Player player) {
        return canUse(player) ? new CookingPotMenu(id, inventory, this) : null;
    }

    static boolean acceptsWater(ItemStack stack) {
        if (stack.is(Items.WATER_BUCKET)) return !MixingRecipe.isWater(stack);
        return stack.is(Items.POTION) && new PotionContents(Potions.WATER).equals(stack.get(DataComponents.POTION_CONTENTS));
    }

    private StoveBlockEntity stove() {
        return HeatSource.below(this) instanceof StoveBlockEntity stove ? stove : null;
    }

    boolean heatAvailable() {
        var stove = stove();
        return stove != null && stove.hasAvailableHeat();
    }

    boolean processing() { return batch != null; }
    boolean waterLocked() { return processing() && batch.waterMode != WaterMode.NONE; }
    int progress() { return processing() ? (batch.duration - remaining) * 28 / batch.duration : 0; }
    int amount() { return buffer.contents().getCount(); }

    int internalMask() {
        int mask = buffer.requiredVessel() == null ? 0 : 1 << BUFFER;
        for (int i = 0; i < BUFFER; i++) if (ingredients.get(i).internal()) mask |= 1 << i;
        return mask;
    }

    private Selection select() {
        if (!(level instanceof ServerLevel server)) return new Selection(null, NO_RECIPE);
        var stacks = java.util.stream.IntStream.range(0, BUFFER).mapToObj(i -> ingredients.get(i).stack()).toList();
        CookingRecipe selected = null;
        for (var holder : server.getRecipeManager().getAllRecipesFor(ModContent.COOKING_TYPE.get())) {
            var recipe = holder.value();
            if (recipe.batch().reserveOneBatch(stacks).isEmpty()) continue;
            if (selected != null) return new Selection(null, AMBIGUOUS);
            selected = recipe;
        }
        return new Selection(selected, selected == null ? NO_RECIPE : READY);
    }

    int status() {
        if (processing()) return PROCESSING | (batch.action.ordinal() << 4);
        var selection = select();
        if (selection.recipe == null) return selection.blocked | (Action.values().length << 4);
        var recipe = selection.recipe;
        int blocked = preflight(recipe);
        if (blocked == READY && MixingBowlBatch.reserve(recipe.batch(), ingredients, false).isEmpty()) {
            blocked = REMAINDER_BLOCKED;
        }
        return blocked | (recipe.action().ordinal() << 4);
    }

    private int preflight(CookingRecipe recipe) {
        var water = slots.getItem(WATER);
        if (recipe.waterMode() != WaterMode.NONE && (water.getCount() != 1 || !acceptsWater(water))) return WATER_REQUIRED;
        return fits(recipe.result(), recipe.vessel()) ? READY : PRODUCT_BLOCKED;
    }

    private boolean fits(ItemStack product, ResourceLocation vessel) {
        if (vessel != null) return buffer.canAdd(product, vessel);
        var output = slots.getItem(OUTPUT);
        return !product.isEmpty() && (output.isEmpty() || ItemStack.isSameItemSameComponents(output, product))
            && output.getCount() + product.getCount() <= product.getMaxStackSize();
    }

    boolean start() {
        if (!installed() || processing()) return false;
        var recipe = select().recipe;
        if (recipe == null || preflight(recipe) != READY) return false;
        var plan = MixingBowlBatch.reserve(recipe.batch(), ingredients, false);
        if (plan.isEmpty()) return false;
        var after = new MixingBowlIngredients();
        for (int i = 0; i < BUFFER; i++) after.set(i, plan.orElseThrow().get(i));
        ItemStack water = recipe.waterMode() == WaterMode.NONE ? ItemStack.EMPTY : slots.getItem(WATER).copy();
        batch = new Batch(after, recipe.result(), recipe.vessel(), recipe.action(), recipe.waterMode(), water, recipe.ticks());
        remaining = batch.duration;
        setChanged();
        return true;
    }

    @Override public boolean canAcceptHeat() {
        return processing() && fits(batch.product, batch.vessel)
            && (!waterLocked() || ItemStack.matches(batch.water, slots.getItem(WATER)));
    }

    static void tick(Level level, BlockPos pos, BlockState state, CookingPotBlockEntity pot) {
        if (!pot.installed() || !pot.processing()) return;
        var stove = pot.stove();
        if (stove == null || !stove.requestHeat(pot)) return;
        if (pot.remaining == 1) {
            if (pot.canAcceptHeat()) pot.complete();
        } else {
            pot.remaining--;
        }
        pot.setChanged();
    }

    private void complete() {
        if (batch.vessel != null) {
            if (!buffer.addBatch(batch.product, batch.vessel)) return;
        } else {
            slots.setItem(OUTPUT, batch.product.copyWithCount(slots.getItem(OUTPUT).getCount() + batch.product.getCount()));
        }
        for (int i = 0; i < BUFFER; i++) ingredients.set(i, batch.after.get(i));
        if (batch.waterMode == WaterMode.INGREDIENT) {
            slots.setItem(WATER, new ItemStack(batch.water.is(Items.WATER_BUCKET) ? Items.BUCKET : Items.GLASS_BOTTLE));
        }
        batch = null;
        remaining = 0;
        updateSlots();
    }

    private void updateSlots() {
        for (int i = 0; i < BUFFER; i++) slots.setItem(i, ingredients.get(i).stack());
        var product = buffer.contents();
        slots.setItem(BUFFER, product.isEmpty() ? ItemStack.EMPTY : product.copyWithCount(1));
    }

    void captureSlots() {
        if (!processing()) {
            ingredients.updatePhysical(slots);
            updateSlots();
        }
        setChanged();
    }

    void collect() {
        if (processing() || !slots.getItem(OUTPUT).isEmpty()) return;
        var output = buffer.collect(slots.getItem(VESSEL));
        if (output.isEmpty()) return;
        slots.setItem(OUTPUT, output);
        updateSlots();
        setChanged();
    }

    void transfer() {
        if (processing()) return;
        for (int slot = 0; slot < BUFFER; slot++) {
            if (buffer.transferTo(ingredients, slot)) {
                updateSlots();
                setChanged();
                return;
            }
        }
    }

    void returnToBuffer(int slot) {
        if (processing()) return;
        var entry = ingredients.get(slot);
        if (!entry.internal() || !buffer.addBatch(entry.stack(), entry.vessel())) return;
        ingredients.set(slot, new MixingBowlIngredients.Entry(ItemStack.EMPTY, null));
        updateSlots();
        setChanged();
    }

    List<ItemStack> drain() {
        var physical = ingredients.drainPhysical();
        for (int slot : new int[]{WATER, VESSEL, OUTPUT}) {
            var stack = slots.removeItemNoUpdate(slot);
            if (!stack.isEmpty()) physical.add(stack);
        }
        buffer.drainPhysical();
        batch = null;
        remaining = 0;
        updateSlots();
        setChanged();
        return physical;
    }

    @Override public Snapshot deviceInformation() {
        var stored = buffer.contents();
        if (stored.isEmpty()) stored = slots.getItem(OUTPUT);
        var vessel = Optional.ofNullable(buffer.requiredVessel()).flatMap(BuiltInRegistries.ITEM::getOptional)
            .map(item -> item.getDefaultInstance().getHoverName());
        var product = stored.isEmpty() ? Optional.<Product>empty()
            : Optional.of(new Product(stored.getHoverName().copy(), stored.getCount(), vessel));
        return DeviceInformation.buffered(product, processing() ? batch.action.getSerializedName() : "cook",
            processing() ? batch.duration - remaining : 0, processing() ? batch.duration : 0, heatAvailable());
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Ingredients", ingredients.save(registries));
        tag.put("Buffer", buffer.save(registries));
        saveStack(tag, "Water", slots.getItem(WATER), registries);
        saveStack(tag, "Vessel", slots.getItem(VESSEL), registries);
        saveStack(tag, "Output", slots.getItem(OUTPUT), registries);
        if (processing()) {
            tag.put("ReservedIngredients", batch.after.save(registries));
            saveStack(tag, "ReservedProduct", batch.product, registries);
            saveStack(tag, "ReservedWater", batch.water, registries);
            if (batch.vessel != null) tag.putString("ReservedVessel", batch.vessel.toString());
            tag.putInt("Remaining", remaining);
            tag.putInt("Duration", batch.duration);
            tag.putString("Action", batch.action.name());
            tag.putString("WaterMode", batch.waterMode.name());
        }
    }

    private static void saveStack(CompoundTag tag, String key, ItemStack stack, HolderLookup.Provider registries) {
        if (!stack.isEmpty()) tag.put(key, stack.save(registries));
    }

    private static ItemStack readStack(CompoundTag tag, String key, HolderLookup.Provider registries) {
        return tag.contains(key, Tag.TAG_COMPOUND)
            ? ItemStack.parse(registries, tag.getCompound(key)).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ingredients.load(tag.getCompound("Ingredients"), registries);
        buffer.load(tag.getCompound("Buffer"), registries);
        slots.setItem(WATER, readStack(tag, "Water", registries));
        slots.setItem(VESSEL, readStack(tag, "Vessel", registries));
        slots.setItem(OUTPUT, readStack(tag, "Output", registries));
        batch = loadBatch(tag, registries);
        remaining = batch == null ? 0 : tag.getInt("Remaining");
        updateSlots();
    }

    private Batch loadBatch(CompoundTag tag, HolderLookup.Provider registries) {
        int left = tag.getInt("Remaining");
        int duration = tag.getInt("Duration");
        if (left < 1 || left > duration || duration > 72000 || !tag.contains("ReservedIngredients", Tag.TAG_COMPOUND)) return null;
        var product = readStack(tag, "ReservedProduct", registries);
        var vessel = tag.contains("ReservedVessel") ? ResourceLocation.tryParse(tag.getString("ReservedVessel")) : null;
        if ((tag.contains("ReservedVessel") && vessel == null) || !fits(product, vessel)) return null;
        try {
            var mode = WaterMode.valueOf(tag.getString("WaterMode"));
            var action = Action.valueOf(tag.getString("Action"));
            var water = readStack(tag, "ReservedWater", registries);
            if (mode != WaterMode.NONE && (water.getCount() != 1 || !acceptsWater(water)
                    || !ItemStack.matches(water, slots.getItem(WATER)))) return null;
            var after = new MixingBowlIngredients();
            after.load(tag.getCompound("ReservedIngredients"), registries);
            return new Batch(after, product, vessel, action, mode, water, duration);
        } catch (IllegalArgumentException malformed) {
            return null;
        }
    }
}
