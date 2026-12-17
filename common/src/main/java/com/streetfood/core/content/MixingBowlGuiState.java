package com.streetfood.core.content;

import com.streetfood.core.recipe.BowlRecipeRules;
import com.streetfood.core.recipe.MixingRecipe;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** Machine-owned state. Vanilla slots are available only through a validated menu. */
final class MixingBowlGuiState {
    static final int BUFFER = 9, VESSEL = 10, OUTPUT = 11;
    private final MixingBowlIngredients ingredients = new MixingBowlIngredients();
    private final MixingBowlProduct buffer = new MixingBowlProduct();
    final SimpleContainer slots = new SimpleContainer(12);
    private final MixingBowlBlockEntity owner;
    private MixingBowlIngredients afterBatch;
    private ItemStack pending = ItemStack.EMPTY;
    private ResourceLocation pendingVessel;
    private int remaining, duration;
    private BowlRecipeRules.Action runningAction = BowlRecipeRules.Action.MIX;

    MixingBowlGuiState(MixingBowlBlockEntity owner) {
        this.owner = owner;
    }

    void migrate(List<MixingBowlIngredients.Entry> legacy, ItemStack ready, ResourceLocation vessel,
                 ItemStack snapshot, ResourceLocation snapshotVessel, int remaining, int duration,
                 BowlRecipeRules.Action action) {
        ingredients.migrate(legacy);
        if (!ready.isEmpty()) buffer.addBatch(ready, vessel);
        if (remaining > 0 && !snapshot.isEmpty()) {
            // Legacy batches reserved the full input list, including migration overflow.
            afterBatch = new MixingBowlIngredients();
            pending = snapshot.copy();
            pendingVessel = snapshotVessel;
            this.remaining = remaining;
            this.duration = duration;
            runningAction = action;
        }
        updateSlots();
    }

    int remainingTicks() { return remaining; }
    int durationTicks() { return duration; }
    ResourceLocation bufferVessel() { return buffer.requiredVessel(); }

    boolean processing() { return remaining > 0; }
    boolean internal(int slot) { return slot < BUFFER && ingredients.get(slot).internal(); }

    List<ItemStack> contents() {
        return java.util.stream.IntStream.range(0,BUFFER).mapToObj(index -> ingredients.get(index).stack())
            .filter(stack -> !stack.isEmpty()).toList();
    }

    ItemStack result() { return buffer.contents(); }

    private void updateSlots() {
        for (int i = 0; i < BUFFER; i++) slots.setItem(i, ingredients.get(i).stack());
        slots.setItem(BUFFER, buffer.contents().copyWithCount(buffer.contents().isEmpty() ? 0 : 1));
    }

    void captureSlots() {
        if (!processing()) {
            ingredients.updatePhysical(slots);
            updateSlots();
        }
        owner.setChanged();
        owner.syncBowlGui();
    }

    int internalMask() {
        int mask = 0;
        for (int i = 0; i < BUFFER; i++) if (internal(i)) mask |= 1 << i;
        return mask;
    }

    int progress() { return processing() ? (duration - remaining) * 24 / duration : 0; }
    int amount() { return buffer.contents().getCount(); }

    private MixingRecipe matching() {
        if (!(owner.getLevel() instanceof ServerLevel server)) return null;
        List<ItemStack> stacks = java.util.stream.IntStream.range(0, BUFFER)
            .mapToObj(i -> MixingBowlBatch.normalized(ingredients.get(i).stack())).toList();
        MixingRecipe selected = null;
        for (var holder : MixingRecipe.recipes(server)) {
            if (holder.value().reserveOneBatch(stacks).isEmpty()) continue;
            if (selected != null) return null;
            selected = holder.value();
        }
        return selected;
    }

    int action() {
        if (processing()) return runningAction.ordinal();
        var recipe = matching();
        return (recipe == null ? BowlRecipeRules.Action.START : recipe.bowlRules().action()).ordinal();
    }

    int blocked() {
        if (processing()) return 1;
        if (ingredients.recoveryPending()) return 2;
        var recipe = matching();
        if (recipe == null) return 3;
        if (!buffer.canAdd(recipe.output(1), recipe.bowlRules().outputVessel().orElse(null))) return 4;
        return MixingBowlBatch.reserve(recipe, ingredients).isEmpty() ? 5 : 0;
    }

    boolean start() {
        if (blocked() != 0) return false;
        var recipe = matching();
        if (recipe == null) return false;
        var plan = MixingBowlBatch.reserve(recipe, ingredients);
        if (plan.isEmpty()) return false;
        afterBatch = new MixingBowlIngredients();
        for (int i = 0; i < BUFFER; i++) afterBatch.set(i, plan.orElseThrow().get(i));
        pending = recipe.output(1);
        pendingVessel = recipe.bowlRules().outputVessel().orElse(null);
        remaining = duration = recipe.duration();
        runningAction = recipe.bowlRules().action();
        if (remaining == 0) complete();
        owner.setChanged();
        return true;
    }

    void tick() {
        if (remaining <= 0) return;
        if (--remaining == 0) complete();
        owner.setChanged();
    }

    private void complete() {
        if (!buffer.addBatch(pending, pendingVessel)) {
            throw new IllegalStateException("Mixing Bowl reserved buffer changed while processing");
        }
        ingredients.load(afterBatch.save(owner.getLevel().registryAccess()), owner.getLevel().registryAccess());
        pending = ItemStack.EMPTY;
        pendingVessel = null;
        afterBatch = null;
        remaining = duration = 0;
        updateSlots();
        owner.syncBowlGui();
    }

    void collect() {
        if (processing() || !slots.getItem(OUTPUT).isEmpty()) return;
        ItemStack output = buffer.collect(slots.getItem(VESSEL));
        if (output.isEmpty()) return;
        slots.setItem(OUTPUT, output);
        updateSlots();
        owner.setChanged();
        owner.syncBowlGui();
    }

    void transfer() {
        if (processing()) return;
        for (int i = 0; i < BUFFER; i++) {
            if (!buffer.transferTo(ingredients, i)) continue;
            updateSlots();
            owner.setChanged();
            owner.syncBowlGui();
            return;
        }
    }

    boolean returnToBuffer(int slot) {
        if (processing()) return false;
        var ingredient = ingredients.get(slot);
        if (!ingredient.internal() || !buffer.addBatch(ingredient.stack(), ingredient.vessel())) return false;
        ingredients.set(slot, new MixingBowlIngredients.Entry(ItemStack.EMPTY, null));
        updateSlots();
        owner.setChanged();
        owner.syncBowlGui();
        return true;
    }

    List<ItemStack> drain() {
        var drops = ingredients.drainPhysical();
        drops.addAll(buffer.drainPhysical());
        for (int slot : new int[]{VESSEL, OUTPUT}) {
            var item = slots.removeItemNoUpdate(slot);
            if (!item.isEmpty()) drops.add(item);
        }
        pending = ItemStack.EMPTY;
        afterBatch = null;
        remaining = 0;
        updateSlots();
        owner.setChanged();
        return drops;
    }

    CompoundTag save(HolderLookup.Provider registry) {
        var tag = new CompoundTag();
        tag.put("Ingredients", ingredients.save(registry));
        tag.put("Buffer", buffer.save(registry));
        if (!slots.getItem(VESSEL).isEmpty()) tag.put("Vessel", slots.getItem(VESSEL).save(registry));
        if (!slots.getItem(OUTPUT).isEmpty()) tag.put("Output", slots.getItem(OUTPUT).save(registry));
        if (processing()) {
            tag.put("AfterBatch", afterBatch.save(registry));
            tag.put("Pending", pending.save(registry));
            if (pendingVessel != null) tag.putString("PendingVessel", pendingVessel.toString());
            tag.putInt("Remaining", remaining);
            tag.putInt("Duration", duration);
            tag.putInt("Action", runningAction.ordinal());
        }
        return tag;
    }

    void load(CompoundTag tag, HolderLookup.Provider registry) {
        ingredients.load(tag.getCompound("Ingredients"), registry);
        buffer.load(tag.getCompound("Buffer"), registry);
        for (String key : List.of("Vessel", "Output")) {
            if (!tag.contains(key, Tag.TAG_COMPOUND)) continue;
            ItemStack.parse(registry, tag.getCompound(key)).ifPresent(
                item -> slots.setItem(key.equals("Vessel") ? VESSEL : OUTPUT, item));
        }
        int left = tag.getInt("Remaining");
        int total = tag.getInt("Duration");
        int action = tag.getInt("Action");
        var choices = BowlRecipeRules.Action.values();
        if (tag.contains("Remaining", Tag.TAG_INT) && tag.contains("Duration", Tag.TAG_INT)
                && tag.contains("Action", Tag.TAG_INT) && left > 0 && left <= total && total <= 72000
                && action >= 0 && action < choices.length
                && tag.contains("AfterBatch", Tag.TAG_COMPOUND) && tag.contains("Pending", Tag.TAG_COMPOUND)) {
            var result = ItemStack.parse(registry, tag.getCompound("Pending")).orElse(ItemStack.EMPTY);
            // An absent NBT string reads as empty, which ResourceLocation can parse.
            boolean hasVessel = tag.contains("PendingVessel");
            var vessel = hasVessel ? ResourceLocation.tryParse(tag.getString("PendingVessel")) : null;
            if ((!hasVessel || vessel != null) && buffer.canAdd(result, vessel)) {
                afterBatch = new MixingBowlIngredients();
                afterBatch.load(tag.getCompound("AfterBatch"), registry);
                pending = result;
                pendingVessel = vessel;
                remaining = left;
                duration = total;
                runningAction = choices[action];
            }
        }
        updateSlots();
    }
}
