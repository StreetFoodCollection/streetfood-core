package com.streetfood.core.content;

import com.streetfood.core.device.DeviceInformation;

import com.streetfood.core.heat.StoveFuel;
import com.streetfood.core.recipe.GrindingRecipe;
import com.streetfood.core.roasting.SkewerBatch;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** One owned skewer with its snapshot component, physical fuel and a non-item energy bank. */
public final class VerticalRoasterBlockEntity extends BlockEntity implements DeviceInformation {
    @Override
    public Snapshot deviceInformation() {
        boolean heat = energy > 0 || StoveFuel.ticks(fuel) > 0;
        String fuelStatus = heat ? "fuel_available" : "fuel_empty";
        if (energy > 0 && fuel.isEmpty()) fuelStatus = cooking ? "fuel_burning" : "fuel_banked";
        var lines = DeviceInformation.fuelLines(fuel, fuelStatus);
        var batch = batch();
        if (batch != null) {
            if (batch.progress() == batch.duration()) {
                lines.add(DeviceInformation.ready());
            } else {
                var progress = DeviceInformation.progress("roast", batch.progress(), batch.duration());
                lines.add(heat ? progress : Component.translatable(DeviceInformation.PREFIX + "paused", progress));
            }
        }
        return DeviceInformation.status(lines);
    }

    public enum State { EMPTY, RAW, COOKING, READY, EMPTY_SKEWER }
    private static final Set<VerticalRoasterBlockEntity> ACTIVE=Collections.newSetFromMap(new WeakHashMap<>());
    private com.streetfood.core.visual.RoasterRenderState render=com.streetfood.core.visual.RoasterRenderState.EMPTY;
    private final com.streetfood.core.visual.RoasterAnimation animation=new com.streetfood.core.visual.RoasterAnimation();
    public boolean renderPresent(){return level!=null&&level.isClientSide?render.present():!skewer.isEmpty();}
    public int renderPhase(){if(level!=null&&level.isClientSide)return render.phase();var b=batch();return b==null?-1:b.progress()==b.duration()?2:b.progress()*2>=b.duration()?1:0;}
    public int renderBucket(){if(level!=null&&level.isClientSide)return render.bucket();var b=batch();return b==null?4:(b.remaining()*4+b.portions()-1)/b.portions();}
    public net.minecraft.resources.ResourceLocation renderVisual(){if(level!=null&&level.isClientSide)return render.visual();var b=batch();return b==null?com.streetfood.core.StreetFoodCore.id("default"):b.visual();}
    public float renderAngle(float partial){return animation.angle(level==null?0:level.getGameTime()+(Float.isFinite(partial)?Math.clamp(partial,0,1):0));}
    public net.minecraft.world.phys.AABB getRenderBoundingBox(){return new net.minecraft.world.phys.AABB(worldPosition).expandTowards(0,1,0);}
    @Override public void setLevel(Level level){super.setLevel(level);if(level instanceof ServerLevel){cooking=false;ACTIVE.add(this);}}
    public static void endServerTick(ServerLevel level){for(var iterator=ACTIVE.iterator();iterator.hasNext();){var owner=iterator.next();if(owner.level!=level)continue;if(!owner.installed()){iterator.remove();continue;}if(owner.lastTick!=level.getGameTime()&&owner.cooking){owner.cooking=false;owner.syncLit();owner.changed();}if(!owner.cooking)iterator.remove();}}
    private ItemStack skewer=ItemStack.EMPTY,fuel=ItemStack.EMPTY;
    private int energy;private boolean cooking,busy,claimed,playerRemovalPending;
    private CompoundTag lastRender;
    private long lastTick=Long.MIN_VALUE;
    public VerticalRoasterBlockEntity(BlockPos pos,BlockState state){super(ModContent.VERTICAL_ROASTER_ENTITY.get(),pos,state);}
    public void playerRemovalPending(boolean value){playerRemovalPending=value;}
    public boolean removalClaimed(){return claimed;}
    public ItemStack skewer(){return skewer.copy();}public ItemStack fuel(){return fuel.copy();}public int energy(){return energy;}
    public SkewerBatch batch(){return SkewerBatch.from(skewer);}
    public boolean cooking(){return cooking;}
    public State state(){var b=batch();return skewer.isEmpty()?State.EMPTY:skewer.is(ModContent.METAL_SKEWER.get())?State.EMPTY_SKEWER:b!=null&&b.progress()==b.duration()?State.READY:cooking?State.COOKING:State.RAW;}
    private boolean installed(){return !claimed&&!playerRemovalPending&&level instanceof ServerLevel&&VerticalRoasterBlock.available(level,worldPosition)&&!isRemoved()&&level.hasChunkAt(worldPosition)&&VerticalRoasterBlock.resolveLower(level,worldPosition)==this&&getBlockState().canSurvive(level,worldPosition);}
    public static void tick(Level level,BlockPos pos,BlockState state,VerticalRoasterBlockEntity bowl){bowl.tick();}
    private void tick(){
        if(busy||!installed()||lastTick==level.getGameTime())return;
        busy=true;lastTick=level.getGameTime();
        try{
            boolean granted=false;var b=batch();
            if(b!=null&&b.progress()<b.duration()){
                if(energy==0&&!fuel.isEmpty()){
                    var unit=fuel.copyWithCount(1);int ticks=StoveFuel.ticks(unit);var remainder=ticks>0?StoveFuel.remainder(unit):ItemStack.EMPTY;
                    // Loader hooks can remove the device. Commit nothing into a detached BE.
                    if(!installed())return;
                    if(ticks>0){fuel.shrink(1);energy=ticks;changed();if(!remainder.isEmpty())spawn(remainder,.4);}
                }
                if(installed()&&energy>0){energy--;var next=b.advance();
                    if(next.progress()==next.duration())skewer=next.stackFrom(skewer);
                    else skewer.set(ModContent.SKEWER_BATCH.get(),next);
                    granted=true;setChanged();}
            }
            cooking=granted&&state()!=State.READY;if(cooking)ACTIVE.add(this);syncLit();changed();
        }finally{busy=false;}
    }
    public void syncLit(){
        if(!(level instanceof ServerLevel)||isRemoved()||VerticalRoasterBlock.resolveLower(level,worldPosition)!=this)return;
        for(BlockPos pos:List.of(worldPosition,worldPosition.above())){
            var state=level.getBlockState(pos);if(state.getValue(VerticalRoasterBlock.LIT)!=cooking)level.setBlock(pos,state.setValue(VerticalRoasterBlock.LIT,cooking),Block.UPDATE_CLIENTS);
            if(isRemoved()||VerticalRoasterBlock.resolveLower(level,worldPosition)!=this)return;
        }
    }
    /** Fuel classification is a native hook too; block reentrant inventory mutations while querying. */
    public boolean fuelItem(ItemStack stack){if(busy)return false;busy=true;try{return StoveFuel.ticks(stack)>0;}finally{busy=false;}}
    public boolean interact(Player player,InteractionHand hand,boolean hatch){
        if(busy||!installed()||player.level()!=level||!player.isAlive()||player.isSpectator()||hand!=InteractionHand.MAIN_HAND)return false;
        busy=true;
        try{
            var held=player.getItemInHand(hand);
            if(hatch){
                if(held.isEmpty()&&player.isShiftKeyDown()&&!fuel.isEmpty()){var owned=fuel;fuel=ItemStack.EMPTY;changed();MixingBowlBlockEntity.give(player,owned);return true;}
                if(held.isEmpty())return false;
                int ticks=StoveFuel.ticks(held);if(!installed()||player.getItemInHand(hand)!=held||ticks<=0||!fuel.isEmpty()&&!ItemStack.isSameItemSameComponents(held,fuel))return false;
                int n=Math.min(player.isShiftKeyDown()?held.getCount():1,Math.min(16,held.getMaxStackSize())-fuel.getCount());if(n<=0)return false;
                if(fuel.isEmpty())fuel=held.copyWithCount(n);else fuel.grow(n);if(!player.isCreative())held.shrink(n);changed();return true;
            }
            if(held.isEmpty()&&(player.isShiftKeyDown()||state()==State.EMPTY_SKEWER)&&!skewer.isEmpty()){
                var owned=skewer;skewer=ItemStack.EMPTY;cooking=false;syncLit();changed();MixingBowlBlockEntity.give(player,owned);return true;
            }
            if(skewer.isEmpty()&&(SkewerBatch.from(held)!=null||held.is(ModContent.METAL_SKEWER.get())&&!held.has(ModContent.SKEWER_BATCH.get()))){
                skewer=held.copyWithCount(1);if(!player.isCreative())held.shrink(1);cooking=false;syncLit();changed();return true;
            }
            var b=batch();if(!(held.getItem() instanceof KitchenKnifeItem)||b==null||b.progress()!=b.duration())return false;
            ItemStack portion=b.result();skewer=b.remaining()==1?skewer.transmuteCopy(ModContent.METAL_SKEWER.get(),1):b.slice().stackFrom(skewer);
            if(b.remaining()==1)skewer.remove(ModContent.SKEWER_BATCH.get());
            // Commit ownership and cost before any sync/entity callback can re-enter.
            KitchenKnifeItem.damageAfterSuccessfulSlice(player,hand,true);changed();spawn(portion,1.1);return true;
        }finally{busy=false;}
    }
    private void spawn(ItemStack stack,double y){
        Direction f=getBlockState().getValue(VerticalRoasterBlock.FACING);
        ItemEntity entity=new ItemEntity(level,worldPosition.getX()+.5+f.getStepX()*.8,worldPosition.getY()+y,worldPosition.getZ()+.5+f.getStepZ()*.8,stack.copy());
        entity.setDeltaMovement(f.getStepX()*.05,.08,f.getStepZ()*.05);entity.setDefaultPickUpDelay();level.addFreshEntity(entity);
    }
    /** May be called with the saved native player-break BE after removal; one transfer only. */
    public List<ItemStack> claimRemoval(boolean drop){
        if(!(level instanceof ServerLevel)||claimed)return List.of();claimed=true;ACTIVE.remove(this);var owned=new ArrayList<ItemStack>();
        if(drop){if(!fuel.isEmpty())owned.add(fuel.copy());if(!skewer.isEmpty())owned.add(skewer.copy());}
        fuel=skewer=ItemStack.EMPTY;energy=0;cooking=false;setChanged();return List.copyOf(owned);
    }
    public void restoreFailedRemoval(ItemStack savedSkewer,ItemStack savedFuel,int savedEnergy,boolean savedCooking){
        if(isRemoved()||!(level instanceof ServerLevel)||level.getBlockEntity(worldPosition)!=this)return;
        claimed=false;skewer=savedSkewer.copy();fuel=savedFuel.copy();energy=savedEnergy;cooking=savedCooking;
        if(cooking)ACTIVE.add(this);syncLit();changed();
    }
    private void changed(){
        setChanged();
        if(level instanceof ServerLevel&&!isRemoved()){
            var next=getUpdateTag(level.registryAccess());
            if(!next.equals(lastRender)){lastRender=next.copy();level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);}
        }
    }
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registry){super.saveAdditional(tag,registry);tag.putInt("RoasterVersion",1);tag.putInt("Energy",energy);if(!skewer.isEmpty())tag.put("Skewer",skewer.save(registry));if(!fuel.isEmpty())tag.put("Fuel",fuel.save(registry));}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registry){
        super.loadAdditional(tag,registry);fuel=skewer=ItemStack.EMPTY;energy=0;cooking=busy=claimed=false;lastTick=Long.MIN_VALUE;lastRender=null;
        if(level!=null&&level.isClientSide){
            render=com.streetfood.core.visual.RoasterRenderState.read(tag);cooking=render.cooking();
            animation.state(level.getGameTime(),cooking);return;
        }
        if(tag.getInt("RoasterVersion")!=1)return;
        var ops=registry.createSerializationContext(NbtOps.INSTANCE);
        var candidate=GrindingRecipe.STACK_CODEC.parse(ops,tag.getCompound("Skewer")).result().orElse(ItemStack.EMPTY);
        if(candidate.getCount()==1&&(SkewerBatch.from(candidate)!=null||candidate.is(ModContent.METAL_SKEWER.get())&&!candidate.has(ModContent.SKEWER_BATCH.get())))skewer=candidate;
        fuel=GrindingRecipe.STACK_CODEC.parse(ops,tag.getCompound("Fuel")).result().filter(s->s.getCount()<=Math.min(16,s.getMaxStackSize())).orElse(ItemStack.EMPTY);
        if(tag.contains("Energy",Tag.TAG_INT)&&tag.getInt("Energy")>=0)energy=tag.getInt("Energy");
    }
    // No inputs, result snapshot, fuel or energy are disclosed in the render packet.
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registry){var tag=new CompoundTag();tag.putInt("RoasterRender",1);tag.putBoolean("Present",!skewer.isEmpty());tag.putInt("Phase",renderPhase());tag.putInt("Bucket",renderBucket());tag.putString("Visual",renderVisual().toString());tag.putBoolean("Cooking",cooking);return tag;}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
