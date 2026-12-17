package com.streetfood.core.content;

import com.streetfood.core.recipe.*;
import com.streetfood.core.device.DeviceInformation;
import com.streetfood.core.recipe.BowlRecipeRules.Action;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Unit-ordered ownership. Snapshot output is not owned until original inputs are consumed. */
public final class MixingBowlBlockEntity extends BlockEntity implements net.minecraft.world.MenuProvider, DeviceInformation {
    public static final int CAPACITY=16, MAX_TYPES=8;
    public enum State { EMPTY, INGREDIENTS, PROCESSING, INTERMEDIATE_READY, RESULT_READY }
    private final List<ItemStack> ingredients=new ArrayList<>();
    private ItemStack result=ItemStack.EMPTY, snapshot=ItemStack.EMPTY;
    private boolean intermediate, snapshotIntermediate;
    private int protectedCount, remaining, duration;
    private ResourceLocation recipeId;
    public MixingBowlBlockEntity(BlockPos pos,BlockState state){super(ModContent.MIXING_BOWL_ENTITY.get(),pos,state);}
    private MixingBowlGuiState gui;

    boolean canUseBowlGui(net.minecraft.world.entity.player.Player player) {
        return server() && !isRemoved() && level.getBlockEntity(worldPosition) == this
            && player.level() == level && player.isAlive() && !player.isSpectator()
            && player.canInteractWithBlock(worldPosition, 0);
    }

    @Override public net.minecraft.network.chat.Component getDisplayName() {
        return net.minecraft.network.chat.Component.translatable("container.streetfood_core.mixing_bowl");
    }

    @Override public MixingBowlMenu createMenu(int id, net.minecraft.world.entity.player.Inventory playerInventory,
                                              net.minecraft.world.entity.player.Player player) {
        if (!canUseBowlGui(player)) return null;
        ensureGui();
        return new MixingBowlMenu(id, playerInventory, this, gui);
    }

    void syncBowlGui() { changedAndSync(); }

    void ensureGui() {
        if (gui != null || !(level instanceof ServerLevel server)) return;
        var migrated = new ArrayList<MixingBowlIngredients.Entry>();
        for (int i = 0; i < ingredients.size(); i++) {
            var item = ingredients.get(i);
            var vessel = i < protectedCount ? legacyVessel(server, item) : null;
            if (MixingRecipe.isWater(item)) vessel = ResourceLocation.withDefaultNamespace("bucket");
            migrated.add(new MixingBowlIngredients.Entry(item, vessel));
        }
        var recipe = MixingRecipe.recipes(server).stream().filter(holder -> holder.id().equals(recipeId))
            .findFirst().map(holder -> holder.value()).orElse(null);
        gui = new MixingBowlGuiState(this);
        gui.migrate(migrated, result, legacyVessel(server, result), snapshot, legacyVessel(server, snapshot),
            remaining, duration, recipe == null ? com.streetfood.core.recipe.BowlRecipeRules.Action.MIX : recipe.bowlRules().action());
        reset();
        syncBowlGui();
    }

    private static ResourceLocation legacyVessel(ServerLevel server, ItemStack stack) {
        if (stack.isEmpty()) return null;
        return MixingRecipe.recipes(server).stream().map(holder -> holder.value())
            .filter(recipe -> ItemStack.isSameItemSameComponents(recipe.output(1), stack))
            .map(recipe -> recipe.bowlRules().outputVessel()).flatMap(java.util.Optional::stream).findFirst().orElse(null);
    }

    public State state(){return remaining>0?State.PROCESSING:!result.isEmpty()?(intermediate?State.INTERMEDIATE_READY:State.RESULT_READY):ingredients.isEmpty()?State.EMPTY:State.INGREDIENTS;}
    @Override
    public DeviceInformation.Snapshot deviceInformation() {
        ItemStack stored = result();
        ResourceLocation vessel = gui != null ? gui.bufferVessel()
            : level instanceof ServerLevel server ? legacyVessel(server, stored) : null;
        var product = stored.isEmpty() ? Optional.<DeviceInformation.Product>empty()
            : Optional.of(new DeviceInformation.Product(stored.getHoverName().copy(), stored.getCount(),
                Optional.ofNullable(vessel).flatMap(net.minecraft.core.registries.BuiltInRegistries.ITEM::getOptional)
                    .map(item -> item.getDefaultInstance().getHoverName())));
        int left = gui == null ? remaining : gui.remainingTicks();
        int total = gui == null ? duration : gui.durationTicks();
        String action = "processing";
        if (left > 0 && gui != null) {
            action = Action.values()[gui.action()].getSerializedName();
        } else if (left > 0 && level instanceof ServerLevel server) {
            action = MixingRecipe.recipes(server).stream().filter(holder -> holder.id().equals(recipeId))
                .findFirst().map(holder -> holder.value().bowlRules().action().getSerializedName()).orElse(action);
        }
        return DeviceInformation.buffered(product, action, left > 0 ? Math.max(0, total - left) : 0,
            left > 0 ? total : 0, true);
    }

    public boolean guiActive() { return gui != null; }
    public ItemStack result(){return gui == null ? result.copy() : gui.result();}
    public int remainingTicks(){return remaining;}
    public int protectedCount(){return protectedCount;}
    public ResourceLocation recipeId(){return recipeId;}
    public int size(){return ingredients.size();}
    public List<ItemStack> contents(){return gui == null ? ingredients.stream().map(ItemStack::copy).toList() : gui.contents();}
    private static String kind(ItemStack stack){return MixingRecipe.isWater(stack)?"fluid:minecraft:water":"item:"+net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());}
    private boolean server(){return level instanceof ServerLevel;}
    public boolean acceptsItem(ItemStack item){return server()&&MixingRecipe.recipes((ServerLevel)level).stream().anyMatch(r->r.value().accepts(item));}
    /** Legacy source compatibility; runtime admission always uses the current server recipe manager. */
    public static boolean accepts(ItemStack item){return item.is(ModContent.CHILI.get())||item.is(ModContent.ONION.get());}
    private List<ItemStack> proposed(){
        List<ItemStack> units=new ArrayList<>(contents());
        if(state()==State.INTERMEDIATE_READY)for(int j=0;j<result.getCount();j++)units.add(result.copyWithCount(1));
        return units;
    }
    private boolean validAddition(List<ItemStack> units,ItemStack item,boolean protect){
        if(units.size()>=CAPACITY||!acceptsItem(item))return false;
        units.add(item.copyWithCount(1));
        if(units.stream().map(MixingBowlBlockEntity::kind).distinct().count()>MAX_TYPES)return false;
        if(!protect)return true;
        for(var holder:MixingRecipe.recipes((ServerLevel)level))for(int m=1;m*holder.value().inputCount()<=CAPACITY;m++)
            if(holder.value().feasibleCompletion(units,m,MAX_TYPES))return true;
        return false;
    }
    public int insertMany(ItemStack offered,int requested){
        if(!server()||offered.isEmpty()||requested<1||state()==State.PROCESSING||state()==State.RESULT_READY)return 0;
        if(offered.is(Items.WATER_BUCKET))offered=MixingRecipe.waterUnit().copyWithCount(offered.getCount());
        boolean protect=protectedCount>0||state()==State.INTERMEDIATE_READY;
        List<ItemStack> units=proposed();int added=0;
        while(added<Math.min(requested,offered.getCount())){
            var attempt=new ArrayList<>(units);if(!validAddition(attempt,offered,protect))break;
            units=attempt;added++;
        }
        if(added==0)return 0;
        if(state()==State.INTERMEDIATE_READY){protectedCount=result.getCount();result=ItemStack.EMPTY;}
        ingredients.clear();ingredients.addAll(units);changedAndSync();return added;
    }
    public boolean insert(ItemStack offered){return insertMany(offered,1)==1;}
    public boolean mix(){
        if(!server()||(state()!=State.INGREDIENTS&&state()!=State.INTERMEDIATE_READY))return false;
        var input=new MixingInput(proposed());
        for(var holder:MixingRecipe.recipes((ServerLevel)level))if(holder.value().matches(input,level)){
            var r=holder.value();snapshot=r.assemble(input,level.registryAccess());
            if(snapshot.isEmpty())return false;
            if(state()==State.INTERMEDIATE_READY){protectedCount=result.getCount();ingredients.clear();ingredients.addAll(input.stacks());result=ItemStack.EMPTY;}
            recipeId=holder.id();snapshotIntermediate=r.intermediate();duration=remaining=r.duration();
            if(remaining==0)complete();changedAndSync();return true;
        }
        return false;
    }
    private void complete(){result=snapshot.copy();intermediate=snapshotIntermediate;ingredients.clear();protectedCount=0;snapshot=ItemStack.EMPTY;remaining=duration=0;}
    public static void tick(Level level,BlockPos pos,BlockState state,MixingBowlBlockEntity bowl){
        if (bowl.gui != null) {
            if (level instanceof ServerLevel && !bowl.isRemoved() && level.getBlockEntity(pos) == bowl) bowl.gui.tick();
            return;
        }
        if(level.isClientSide||bowl.remaining<=0)return;
        if(--bowl.remaining==0){bowl.complete();bowl.changedAndSync();}else bowl.setChanged();
    }
    public ItemStack removeLast(){
        if(!server()||state()==State.PROCESSING)return ItemStack.EMPTY;
        if(!result.isEmpty()){var out=result.copy();reset();changedAndSync();return out;}
        if(ingredients.isEmpty())return ItemStack.EMPTY;
        var out=ingredients.removeLast();
        if(protectedCount>0&&ingredients.size()==protectedCount){
            result=ingredients.getFirst().copyWithCount(protectedCount);ingredients.clear();protectedCount=0;intermediate=true;
        }
        changedAndSync();return MixingRecipe.isWater(out)?ItemStack.EMPTY:out;
    }
    /** Ready products always eject physically, even in Creative or with inventory space. */
    public boolean giveLastTo(Player player){
        if(!server()||player.isSpectator()||state()==State.PROCESSING)return false;
        boolean ready=!result.isEmpty();int old=size();var out=removeLast();
        if(out.isEmpty())return old!=size();
        if(ready)eject(out);else give(player,out);return true;
    }
    public void extract(Player player,boolean all){
        if(!server()||player.isSpectator()||state()==State.PROCESSING)return;
        if(!result.isEmpty()||!all){giveLastTo(player);return;}
        while(!ingredients.isEmpty())giveLastTo(player); // Stops at protected ready intermediate.
    }
    private void eject(ItemStack out){
        ItemEntity entity=new ItemEntity(level,worldPosition.getX()+.5,worldPosition.getY()+.45,worldPosition.getZ()+.5,out.copy());
        entity.setDefaultPickUpDelay();entity.setDeltaMovement(0,.12,0);level.addFreshEntity(entity);
    }
    /** Component-aware transfer avoiding Creative Inventory.add overflow deletion. */
    public static void give(Player player,ItemStack stack){
        ItemStack left=stack.copy();
        for(int j=0;j<player.getInventory().items.size()&&!left.isEmpty();j++){
            ItemStack slot=player.getInventory().items.get(j);
            if(slot.isEmpty()){int n=Math.min(left.getCount(),left.getMaxStackSize());player.getInventory().items.set(j,left.split(n));}
            else if(ItemStack.isSameItemSameComponents(slot,left)){int n=Math.min(left.getCount(),slot.getMaxStackSize()-slot.getCount());slot.grow(n);left.shrink(n);}
        }
        player.getInventory().setChanged();if(!left.isEmpty())player.drop(left,false);
    }
    public List<ItemStack> drainForRemoval(){
        if(!server())return List.of();
        if (gui != null) return gui.drain();
        List<ItemStack> owned=new ArrayList<>();
        for(var s:ingredients)if(!MixingRecipe.isWater(s))owned.add(s.copy());
        if(!result.isEmpty())owned.add(result.copy());reset();setChanged();return owned;
    }
    private void reset(){ingredients.clear();result=snapshot=ItemStack.EMPTY;protectedCount=remaining=duration=0;intermediate=snapshotIntermediate=false;recipeId=null;}
    private void changedAndSync(){setChanged();if(server())level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);}
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider r){
        super.saveAdditional(tag,r);
        if (gui != null) {
            tag.putInt("BowlVersion", 3);
            tag.put("Gui", gui.save(r));
            return;
        }
        tag.putInt("BowlVersion",2);tag.putString("State",state().name());
        ListTag list=new ListTag();for(var s:ingredients)list.add(s.save(r));tag.put("Ingredients",list);
        if(!result.isEmpty())tag.put("Result",result.save(r));
        tag.putBoolean("Intermediate",intermediate);tag.putInt("Protected",protectedCount);
        if(!snapshot.isEmpty())tag.put("SnapshotResult",snapshot.save(r));
        tag.putBoolean("SnapshotIntermediate",snapshotIntermediate);tag.putInt("Duration",duration);tag.putInt("Remaining",remaining);
        if(recipeId!=null)tag.putString("Recipe",recipeId.toString());
    }
    private static ItemStack read(CompoundTag tag,String key,HolderLookup.Provider r){return GrindingRecipe.STACK_CODEC.parse(r.createSerializationContext(NbtOps.INSTANCE),tag.getCompound(key)).result().orElse(ItemStack.EMPTY);}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider r){
        super.loadAdditional(tag,r);
        reset();
        gui = null;
        if (tag.getInt("BowlVersion") == 3) {
            gui = new MixingBowlGuiState(this);
            gui.load(tag.getCompound("Gui"), r);
            return;
        }
        String state=tag.getString("State");
        if(state.equals("RESULT_READY")||state.equals("INTERMEDIATE_READY")){
            result=read(tag,"Result",r);intermediate=state.equals("INTERMEDIATE_READY");
            if(intermediate&&result.getCount()>16)result=ItemStack.EMPTY;return;
        }
        ListTag list=tag.getList("Ingredients",Tag.TAG_COMPOUND);Set<String> kinds=new HashSet<>();
        for(int j=0;j<list.size()&&ingredients.size()<(tag.getInt("BowlVersion")==2?16:4);j++){
            var s=GrindingRecipe.STACK_CODEC.parse(r.createSerializationContext(NbtOps.INSTANCE),list.getCompound(j)).result().orElse(ItemStack.EMPTY);
            if(s.isEmpty())continue;
            if(tag.getInt("BowlVersion")!=2){if(!accepts(s))continue;s=s.copyWithCount(1);}
            if(s.getCount()!=1||(!kinds.contains(kind(s))&&kinds.size()==8))continue;
            kinds.add(kind(s));ingredients.add(s);
        }
        int protectedUnits=tag.getInt("Protected");
        if(protectedUnits>0&&protectedUnits<=ingredients.size()&&protectedUnits<=CAPACITY){
            boolean same=true;
            for(int j=1;j<protectedUnits;j++)same&=ItemStack.isSameItemSameComponents(ingredients.getFirst(),ingredients.get(j));
            if(same)protectedCount=protectedUnits;
        }
        // Processing owns the inputs, including a protected prefix which can be the entire input.
        // Do not roll that prefix back to a ready result until the snapshot has been validated.
        if(state.equals("PROCESSING")&&!ingredients.isEmpty()){
            var output=read(tag,"SnapshotResult",r);int d=tag.getInt("Duration"),left=tag.getInt("Remaining");
            var id=ResourceLocation.tryParse(tag.getString("Recipe"));boolean middle=tag.getBoolean("SnapshotIntermediate");
            boolean ownershipValid=tag.getInt("BowlVersion")==2&&ingredients.size()==list.size()
                    &&(protectedUnits==0||protectedCount==protectedUnits);
            boolean snapshotTypes=tag.contains("Duration",Tag.TAG_INT)&&tag.contains("Remaining",Tag.TAG_INT)
                    &&tag.contains("Recipe",Tag.TAG_STRING)&&tag.contains("SnapshotIntermediate",Tag.TAG_BYTE);
            if(ownershipValid&&snapshotTypes&&id!=null&&!output.isEmpty()&&(!middle||output.getCount()<=CAPACITY)
                    &&d>=1&&d<=72000&&left>=1&&left<=d){
                snapshot=output;snapshotIntermediate=middle;duration=d;remaining=left;recipeId=id;
                return;
            }
        }
        // No valid process owns these units: recover the original intermediate, never its snapshot.
        if(protectedCount>0&&protectedCount==ingredients.size()){
            result=ingredients.getFirst().copyWithCount(protectedCount);
            ingredients.clear();protectedCount=0;intermediate=true;
        }
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r){return saveWithoutMetadata(r);}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
