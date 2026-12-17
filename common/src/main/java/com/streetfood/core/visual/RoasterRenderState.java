package com.streetfood.core.visual;
import com.streetfood.core.StreetFoodCore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
/** Untrusted minimal render data, never an inventory or cooking authority. */
public record RoasterRenderState(boolean present,int phase,int bucket,ResourceLocation visual,boolean cooking) {
    public static final RoasterRenderState EMPTY=new RoasterRenderState(false,-1,4,StreetFoodCore.id("default"),false);
    public static RoasterRenderState read(CompoundTag tag){
        int phase=tag.getInt("Phase"),bucket=tag.getInt("Bucket");
        if(tag.getInt("RoasterRender")!=1||!tag.getBoolean("Present")||phase< -1||phase>2||bucket<1||bucket>4)return EMPTY;
        var visual=ResourceLocation.tryParse(tag.getString("Visual"));
        return new RoasterRenderState(true,phase,bucket,visual==null?EMPTY.visual:visual,tag.getBoolean("Cooking")&&(phase==0||phase==1));
    }
}
