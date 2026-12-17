package com.streetfood.core.content;

import com.streetfood.core.device.DeviceInformation;

import com.streetfood.core.heat.HeatSource;
import com.streetfood.core.recipe.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Exactly one owned input OR one ready output; pending snapshot never counts as a second item. */
public final class PanBlockEntity extends BlockEntity implements HeatSource.Consumer, DeviceInformation {
    @Override
    public Snapshot deviceInformation() {
        if (!output.isEmpty()) return DeviceInformation.status(DeviceInformation.ready());
        if (input.isEmpty() || !validSnapshot()) return DeviceInformation.status();
        var source = HeatSource.below(this);
        boolean heat = source instanceof StoveBlockEntity stove ? stove.hasAvailableHeat() : heating;
        return DeviceInformation.status(heat ? DeviceInformation.progress("fry", progress, duration)
            : DeviceInformation.noHeat());
    }

    public enum State { EMPTY, RAW, COOKING, READY }
    private static final Set<PanBlockEntity> HEATING=Collections.newSetFromMap(new WeakHashMap<>());
    private long lastHeatedTick=Long.MIN_VALUE;
    private ItemStack input=ItemStack.EMPTY,output=ItemStack.EMPTY,snapshot=ItemStack.EMPTY;
    private ResourceLocation recipeId;
    private int duration,progress;
    private boolean heating,ticking;
    private long lastTick=Long.MIN_VALUE;
    public PanBlockEntity(BlockPos pos,BlockState state){super(ModContent.PAN_ENTITY.get(),pos,state);}
    @Override public void setLevel(Level level){super.setLevel(level);if(!level.isClientSide)heating=false;}
    public State state(){return !output.isEmpty()?State.READY:input.isEmpty()?State.EMPTY:progress==0?State.RAW:State.COOKING;}
    public ItemStack input(){return input.copy();}
    public ItemStack output(){return output.copy();}
    public ResourceLocation recipeId(){return recipeId;}
    public int duration(){return duration;}
    public int progress(){return progress;}
    public boolean heating(){return heating;}
    public int visualPhase(){return state()==State.READY?2:duration>0&&progress*2>=duration?1:0;}
    private boolean installed(){return level instanceof ServerLevel&&!isRemoved()&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    public boolean insert(ItemStack offered){
        if(ticking||!installed()||state()!=State.EMPTY)return false;
        var selected=FryingRecipe.select(level,offered);if(selected.isEmpty())return false;
        var recipe=selected.get().value();var result=recipe.assemble(new SingleRecipeInput(offered.copyWithCount(1)),level.registryAccess());
        if(!GrindingRecipe.validResult(result))return false;
        input=offered.copyWithCount(1);snapshot=result.copy();recipeId=selected.get().id();duration=recipe.duration();progress=0;heating=false;
        changedAndSync();return true;
    }
    private boolean validSnapshot(){return recipeId!=null&&GrindingRecipe.validResult(snapshot)&&duration>=1&&duration<=72000&&progress>=0&&progress<duration;}
    @Override public boolean canAcceptHeat(){return installed()&&!input.isEmpty()&&output.isEmpty()&&validSnapshot()&&lastTick!=level.getGameTime();}
    public static void tick(Level level,BlockPos pos,BlockState state,PanBlockEntity pan){
        if(pan.ticking||!pan.installed()||pan.lastTick==level.getGameTime())return;
        pan.ticking=true;
        try{
            int phase=pan.visualPhase();boolean wasHeating=pan.heating,heated=false;
            // Source validates this live consumer before the per-pan tick guard is latched.
            if(pan.canAcceptHeat()){
                var source=HeatSource.below(pan);
                if(source!=null&&source.requestHeat(pan)){
                    if(!pan.installed())return; // A native remainder callback may remove the pan.
                    heated=true;pan.progress++;
                    if(pan.progress==pan.duration){pan.input=ItemStack.EMPTY;pan.output=pan.snapshot.copy();pan.snapshot=ItemStack.EMPTY;}
                }
            }
            pan.lastTick=level.getGameTime();pan.heating=heated&&pan.state()!=State.READY;
            if(pan.heating){pan.lastHeatedTick=level.getGameTime();HEATING.add(pan);}else HEATING.remove(pan);
            if(heated)pan.setChanged();
            if(phase!=pan.visualPhase()||wasHeating!=pan.heating)pan.changedAndSync();
        }finally{pan.ticking=false;}
    }
    /** Clear effects even when a watched/full chunk has stopped ticking this pan. No stove set changes. */
    public static void endServerTick(ServerLevel level){
        for(var iterator=HEATING.iterator();iterator.hasNext();){
            var pan=iterator.next();if(pan.level!=level)continue;
            if(!pan.installed()){iterator.remove();continue;}
            if(pan.lastHeatedTick!=level.getGameTime()){pan.heating=false;pan.changedAndSync();iterator.remove();}
        }
    }
    public boolean interactEmpty(Player player,boolean cancel){
        if(ticking||!installed()||player.isSpectator())return false;
        if(!output.isEmpty()){
            ItemStack owned=output.copy();reset();changedAndSync();
            double[] center=PanBlock.panCenter(getBlockState().getValue(PanBlock.FACING));
            ItemEntity entity=new ItemEntity(level,worldPosition.getX()+center[0],worldPosition.getY()+.28,worldPosition.getZ()+center[1],owned);
            entity.setDeltaMovement(0,.12,0);entity.setDefaultPickUpDelay();level.addFreshEntity(entity);return true;
        }
        if(cancel&&!input.isEmpty()){
            ItemStack owned=input.copy();reset();changedAndSync();MixingBowlBlockEntity.give(player,owned);return true;
        }
        return false;
    }
    public List<ItemStack> drainForRemoval(){
        if(!(level instanceof ServerLevel))return List.of();
        ItemStack owned=!output.isEmpty()?output.copy():input.copy();reset();setChanged();return owned.isEmpty()?List.of():List.of(owned);
    }
    private void reset(){HEATING.remove(this);lastHeatedTick=Long.MIN_VALUE;input=output=snapshot=ItemStack.EMPTY;recipeId=null;duration=progress=0;heating=false;}
    private void changedAndSync(){setChanged();if(level instanceof ServerLevel)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);}
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.saveAdditional(tag,registries);tag.putInt("PanVersion",1);tag.putString("State",state().name());
        if(!input.isEmpty())tag.put("Input",input.save(registries));
        if(!output.isEmpty())tag.put("Output",output.save(registries));
        if(!snapshot.isEmpty())tag.put("SnapshotResult",snapshot.save(registries));
        if(recipeId!=null)tag.putString("Recipe",recipeId.toString());
        tag.putInt("Duration",duration);tag.putInt("Progress",progress);
    }
    private static ItemStack read(CompoundTag tag,String key,HolderLookup.Provider registries){return GrindingRecipe.STACK_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE),tag.getCompound(key)).result().orElse(ItemStack.EMPTY);}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.loadAdditional(tag,registries);reset();lastTick=Long.MIN_VALUE;
        String savedId=tag.getString("Recipe");recipeId=savedId.isBlank()?null:ResourceLocation.tryParse(savedId);
        if(recipeId!=null&&recipeId.getPath().isEmpty())recipeId=null;
        if("READY".equals(tag.getString("State"))){
            output=read(tag,"Output",registries); // Never recreate both conflicting input and ready product.
            if(output.isEmpty()){
                input=read(tag,"Input",registries);if(input.getCount()!=1)input=ItemStack.EMPTY;
                recipeId=null; // Invalid ready data may recover one input for cancellation only.
            }
            int savedDuration=tag.getInt("Duration"),savedProgress=tag.getInt("Progress");
            if(!output.isEmpty()&&tag.contains("Duration",Tag.TAG_INT)&&tag.contains("Progress",Tag.TAG_INT)&&savedDuration>=1&&savedDuration<=72000&&savedProgress==savedDuration){duration=savedDuration;progress=savedProgress;}
        }else{
            input=read(tag,"Input",registries);if(input.getCount()!=1)input=ItemStack.EMPTY;
            if(!input.isEmpty()){
                snapshot=read(tag,"SnapshotResult",registries);duration=tag.getInt("Duration");progress=tag.getInt("Progress");
                if(!tag.contains("Duration",Tag.TAG_INT)||!tag.contains("Progress",Tag.TAG_INT)||!validSnapshot()){
                    snapshot=ItemStack.EMPTY;recipeId=null;duration=progress=0; // Recover input for cancellation, never invent output.
                }
            }
        }
        if(input.isEmpty()&&output.isEmpty())reset();
        if(!(level instanceof ServerLevel))heating=tag.getBoolean("ClientHeating")&&state()==State.COOKING;
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){var tag=saveWithoutMetadata(registries);tag.putBoolean("ClientHeating",heating);return tag;}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
