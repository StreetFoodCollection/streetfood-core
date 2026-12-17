package com.streetfood.core.roasting;
import com.streetfood.core.content.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
/** Carries native drop intent across onRemove, without turning pure loot queries into inventory transfers. */
public final class RoasterDestruction {
    private record Key(Level level,BlockPos lower){}
    private static final ThreadLocal<Set<Key>> ACTIVE=ThreadLocal.withInitial(HashSet::new);
    public static boolean destroying(Level level,BlockPos lower){return ACTIVE.get().contains(new Key(level,lower));}
    public static boolean destroy(Level level,BlockPos pos,boolean drop,BooleanSupplier original){
        if(level.isClientSide||!level.hasChunkAt(pos))return original.getAsBoolean();
        var state=level.getBlockState(pos);if(!state.is(ModContent.VERTICAL_ROASTER.get()))return original.getAsBoolean();
        BlockPos lower=state.getValue(VerticalRoasterBlock.HALF)==DoubleBlockHalf.LOWER?pos:pos.below();
        if(VerticalRoasterBlock.exploding(level,lower))return false;
        Key key=new Key(level,lower.immutable());if(!ACTIVE.get().add(key))return false;
        VerticalRoasterBlockEntity owner=state.getValue(VerticalRoasterBlock.HALF)==DoubleBlockHalf.LOWER&&level.getBlockEntity(pos) instanceof VerticalRoasterBlockEntity be?be:VerticalRoasterBlock.resolveLower(level,pos);
        if(owner!=null&&owner.removalClaimed()){ACTIVE.get().remove(key);return false;}
        // Staged devices are not inventories; native placement transaction owns their rollback.
        if(!VerticalRoasterBlock.available(level,lower))owner=null;
        var savedSkewer=owner==null?net.minecraft.world.item.ItemStack.EMPTY:owner.skewer();
        var savedFuel=owner==null?net.minecraft.world.item.ItemStack.EMPTY:owner.fuel();
        int savedEnergy=owner==null?0:owner.energy();boolean savedCooking=owner!=null&&owner.cooking();
        var owned=owner==null?List.<net.minecraft.world.item.ItemStack>of():owner.claimRemoval(true);
        try{
            boolean removed=original.getAsBoolean();
            if(!removed&&owner!=null&&!owner.isRemoved()&&level.hasChunkAt(lower)&&level.getBlockEntity(lower)==owner)owner.restoreFailedRemoval(savedSkewer,savedFuel,savedEnergy,savedCooking);
            else if(drop&&level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS))for(var stack:owned)Containers.dropItemStack(level,lower.getX(),lower.getY(),lower.getZ(),stack);
            return removed;
        }finally{ACTIVE.get().remove(key);}
    }
}
