package com.streetfood.core.content;

import com.streetfood.core.device.DeviceInformation;
import com.streetfood.core.heat.*;
import com.streetfood.core.recipe.GrindingRecipe;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** One homogeneous physical fuel stack plus banked energy. No Container/capability/automation. */
public final class StoveBlockEntity extends BlockEntity implements HeatSource, DeviceInformation {
    @Override
    public Snapshot deviceInformation() {
        return DeviceInformation.status(DeviceInformation.fuelLines(fuel,
            hasAvailableHeat() ? "fuel_available" : "fuel_empty"));
    }

    public static final int CAPACITY=16;
    // Weak keys do not keep unloaded worlds or BEs alive. Access only on the authoritative server thread.
    private static final Set<StoveBlockEntity> DEMANDING=Collections.newSetFromMap(new WeakHashMap<>());
    private ItemStack fuel=ItemStack.EMPTY;
    private int energy;
    private long lastHeatTick=Long.MIN_VALUE;
    private boolean requesting;
    public StoveBlockEntity(BlockPos pos,BlockState state){super(ModContent.STOVE_ENTITY.get(),pos,state);}
    @Override public void setLevel(Level level){
        super.setLevel(level);
        // A watched/full chunk need not tick its BEs yet. End-world cleanup must still clear saved LIT.
        if(level instanceof ServerLevel&&getBlockState().getValue(StoveBlock.LIT))DEMANDING.add(this);
    }
    public ItemStack fuel(){return fuel.copy();}
    public int remainingEnergy(){return energy;}
    private boolean installed(){return level instanceof ServerLevel&&!isRemoved()&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}

    public int insert(ItemStack offered,int requested){
        if(!installed()||offered.isEmpty()||requested<1||StoveFuel.ticks(offered)<=0)return 0;
        if(!fuel.isEmpty()&&!ItemStack.isSameItemSameComponents(fuel,offered))return 0;
        int count=Math.min(Math.min(requested,offered.getCount()),Math.min(CAPACITY,offered.getMaxStackSize())-fuel.getCount());
        if(count<=0)return 0;
        if(fuel.isEmpty())fuel=offered.copyWithCount(count);else fuel.grow(count);
        changedAndSync();return count;
    }
    public boolean extract(Player player,boolean all){
        if(!installed()||player.isSpectator()||fuel.isEmpty())return false;
        ItemStack returned=fuel.split(all?fuel.getCount():1);changedAndSync();
        MixingBowlBlockEntity.give(player,returned);return true;
    }
    boolean hasAvailableHeat() {
        return installed() && (energy > 0 || StoveFuel.ticks(fuel) > 0);
    }
    @Override public boolean requestHeat(BlockEntity consumer){
        if(requesting||!installed()||consumer==null||consumer.isRemoved()||consumer.getLevel()!=level
                ||!consumer.getBlockPos().equals(worldPosition.above())||!level.hasChunkAt(consumer.getBlockPos())
                ||level.getBlockEntity(consumer.getBlockPos())!=consumer
                ||!(consumer instanceof HeatSource.Consumer active))return false;
        // Native modded fuel/remainder hooks may re-enter; failed requests must not latch the tick.
        requesting=true;
        try{
            if(!active.canAcceptHeat())return false;
            long now=level.getGameTime();if(lastHeatTick==now)return false;
            boolean consumed=energy==0;ItemStack returned=ItemStack.EMPTY;
            if(consumed){
                int ticks=StoveFuel.ticks(fuel);if(ticks<=0)return false;
                returned=StoveFuel.remainder(fuel.copyWithCount(1));
                fuel.shrink(1);energy=ticks;
            }
            energy--;lastHeatTick=now;DEMANDING.add(this);
            if(!returned.isEmpty())dropAtHatch(returned);
            setLit(true);if(consumed)changedAndSync();else setChanged();return true;
        }finally{requesting=false;}
    }
    private void dropAtHatch(ItemStack stack){
        var facing=getBlockState().getValue(StoveBlock.FACING);
        ItemEntity entity=new ItemEntity(level,worldPosition.getX()+.5+facing.getStepX()*.6,
                worldPosition.getY()+.4,worldPosition.getZ()+.5+facing.getStepZ()*.6,stack.copy());
        entity.setDeltaMovement(facing.getStepX()*.08,.08,facing.getStepZ()*.08);entity.setDefaultPickUpDelay();level.addFreshEntity(entity);
    }
    private void setLit(boolean lit){
        if(installed()&&getBlockState().getValue(StoveBlock.LIT)!=lit)
            level.setBlock(worldPosition,getBlockState().setValue(StoveBlock.LIT,lit),Block.UPDATE_CLIENTS);
    }
    /** Track saved lit states too, so reload never treats an old visual state as a new heat request. */
    public static void tick(Level level,BlockPos pos,BlockState state,StoveBlockEntity stove){
        if(!level.isClientSide&&state.getValue(StoveBlock.LIT))DEMANDING.add(stove);
    }
    /** Native end-world-tick adapters run AFTER every consumer, independent of BE ticker order. */
    public static void endServerTick(ServerLevel level){
        for(var iterator=DEMANDING.iterator();iterator.hasNext();){
            StoveBlockEntity stove=iterator.next();if(stove.level!=level)continue;
            if(!stove.installed()){iterator.remove();continue;}
            if(stove.lastHeatTick!=level.getGameTime()){stove.setLit(false);iterator.remove();}
        }
    }
    public List<ItemStack> drainForRemoval(){
        if(!(level instanceof ServerLevel))return List.of();
        ItemStack owned=fuel.copy();fuel=ItemStack.EMPTY;energy=0;lastHeatTick=Long.MIN_VALUE;DEMANDING.remove(this);setChanged();
        return owned.isEmpty()?List.of():List.of(owned);
    }
    private void changedAndSync(){setChanged();if(level instanceof ServerLevel)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);}
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.saveAdditional(tag,registries);tag.putInt("StoveVersion",1);tag.putInt("Energy",energy);
        if(!fuel.isEmpty())tag.put("Fuel",fuel.save(registries));
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.loadAdditional(tag,registries);fuel=ItemStack.EMPTY;energy=0;lastHeatTick=Long.MIN_VALUE;DEMANDING.remove(this);
        if(tag.contains("Energy",Tag.TAG_INT)&&tag.getInt("Energy")>=0)energy=tag.getInt("Energy");
        fuel=GrindingRecipe.STACK_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE),tag.getCompound("Fuel")).result()
                .filter(stack->stack.getCount()<=Math.min(CAPACITY,stack.getMaxStackSize())).orElse(ItemStack.EMPTY);
        // Keep valid owned items if a mod's fuel value changed on reload. Consumption rechecks the hook.
        if(level instanceof ServerLevel&&getBlockState().getValue(StoveBlock.LIT))DEMANDING.add(this);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){return saveWithoutMetadata(registries);}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
