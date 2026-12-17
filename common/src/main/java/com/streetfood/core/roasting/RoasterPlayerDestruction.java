package com.streetfood.core.roasting;

import com.streetfood.core.content.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Player-only commit boundary. Native game-mode success alone does not prove block removal. */
public final class RoasterPlayerDestruction {
    private record Key(Level level,BlockPos lower){}
    private static final ThreadLocal<Set<Key>> LOCKS=ThreadLocal.withInitial(HashSet::new);
    private static final ThreadLocal<Map<ServerPlayer,Transaction>> PLAYERS=ThreadLocal.withInitial(IdentityHashMap::new);
    private static final class Transaction {
        final Level level;final BlockPos pos,lower;final BlockState clicked,lowerState,upperState;
        final VerticalRoasterBlockEntity owner;final boolean paired;
        BlockPos replacement;
        ItemStack tool,skewer=ItemStack.EMPTY,fuel=ItemStack.EMPTY;
        int energy;boolean cooking,attempted,claimed,removed,harvest,nativeRemoved;
        final Set<BlockPos> removedPositions=new HashSet<>();
        List<ItemStack> owned=List.of();
        Transaction(ServerPlayer player,BlockPos pos){
            level=player.level();this.pos=pos.immutable();clicked=level.getBlockState(pos);
            lower=clicked.getValue(VerticalRoasterBlock.HALF)==DoubleBlockHalf.LOWER?pos.immutable():pos.below();
            lowerState=level.getBlockState(lower);upperState=level.getBlockState(lower.above());
            paired=VerticalRoasterBlock.paired(level,pos,clicked);
            owner=clicked.getValue(VerticalRoasterBlock.HALF)==DoubleBlockHalf.LOWER&&level.getBlockEntity(lower) instanceof VerticalRoasterBlockEntity be?be:VerticalRoasterBlock.resolveLower(level,pos);
            tool=player.getMainHandItem().copy();
        }
        boolean live(){return owner!=null&&!owner.isRemoved()&&level.hasChunkAt(lower)&&level.getBlockEntity(lower)==owner;}
        boolean unchanged(){return level.hasChunkAt(pos)&&level.getBlockState(pos).equals(clicked)
                &&(!paired||level.getBlockState(lower).equals(lowerState)&&level.getBlockState(lower.above()).equals(upperState))
                &&(owner==null||live()&&!owner.removalClaimed());}
    }
    public static void replacement(Level level,BlockPos pos,BlockState state,BlockState replacement){
        for(var tx:PLAYERS.get().values())if(tx.level==level&&tx.claimed
                &&(tx.lower.equals(pos)||tx.lower.above().equals(pos))&&state.is(ModContent.VERTICAL_ROASTER.get())){
            if(!state.is(replacement.getBlock())){
                tx.removedPositions.add(pos.immutable());
                if(!replacement.isAir()&&tx.replacement==null)tx.replacement=pos.immutable();
            }
        }
    }
    private static void restorePartialPair(Transaction tx){
        if(!tx.paired||!tx.nativeRemoved||tx.removed||tx.replacement!=null||!tx.level.getBlockState(tx.pos).isAir())return;
        boolean upper=tx.pos.equals(tx.lower.above());
        if(upper&&tx.live()&&!tx.removedPositions.contains(tx.lower)&&tx.level.getBlockState(tx.lower).equals(tx.lowerState))
            tx.level.setBlock(tx.pos,tx.upperState,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
        else if(!upper&&!tx.removedPositions.contains(tx.lower.above())&&tx.level.getBlockState(tx.lower.above()).equals(tx.upperState)
                &&tx.level.setBlock(tx.lower,tx.lowerState,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE)){
            // Native cleanup of the partner was vetoed. Reinstall the original owner only
            // into the still-owned empty clicked position; never replace an external block.
            if(tx.owner!=null&&tx.level.getBlockState(tx.lower).equals(tx.lowerState)){
                tx.level.removeBlockEntity(tx.lower);tx.owner.clearRemoved();tx.owner.setBlockState(tx.lowerState);tx.level.setBlockEntity(tx.owner);
            }
        }
    }
    public static void willDestroy(net.minecraft.world.entity.player.Player player,BlockPos pos){
        if(player instanceof ServerPlayer server){var tx=PLAYERS.get().get(server);if(tx!=null&&tx.pos.equals(pos))tx.tool=server.getMainHandItem().copy();}
    }
    public static boolean destroy(ServerPlayer player,BlockPos pos,BooleanSupplier original){
        Level level=player.level();if(!level.hasChunkAt(pos)||!level.getBlockState(pos).is(ModContent.VERTICAL_ROASTER.get()))return original.getAsBoolean();
        var tx=new Transaction(player,pos);var key=new Key(level,tx.lower);
        if(PLAYERS.get().containsKey(player)||RoasterDestruction.destroying(level,tx.lower)||VerticalRoasterBlock.exploding(level,tx.lower)||!LOCKS.get().add(key))return false;
        PLAYERS.get().put(player,tx);if(tx.owner!=null)tx.owner.playerRemovalPending(true);
        boolean finished=false;
        try{
            boolean result=original.getAsBoolean();
            if(tx.claimed){
                restorePartialPair(tx);
                if(!tx.removed&&tx.live()){
                    tx.owner.restoreFailedRemoval(tx.skewer,tx.fuel,tx.energy,tx.cooking);
                    // Do not recreate a partner over an external edit. Settle an invalid old
                    // lower through the ordinary orphan/support path after returning ownership.
                    if(!VerticalRoasterBlock.paired(level,tx.lower,level.getBlockState(tx.lower))||!level.getBlockState(tx.lower).canSurvive(level,tx.lower))
                        VerticalRoasterBlock.validate((net.minecraft.server.level.ServerLevel)level,tx.lower);
                }else if((tx.removed?!player.isCreative():tx.replacement!=null)&&level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)){
                    // Upper native loot is empty after counterpart teardown; only committed player
                    // removal transfers the captured lower device loot, with the captured tool.
                    if(tx.paired&&tx.clicked.getValue(VerticalRoasterBlock.HALF)==DoubleBlockHalf.UPPER
                            &&(tx.removed?tx.harvest:tx.pos.equals(tx.replacement)))
                        Block.dropResources(tx.lowerState,level,tx.lower,null,player,tx.tool);
                    for(var stack:tx.owned)Containers.dropItemStack(level,tx.lower.getX(),tx.lower.getY(),tx.lower.getZ(),stack);
                }
            }
            finished=true;
            return tx.attempted?tx.removed:result;
        }finally{
            if(!finished&&tx.claimed&&tx.live())tx.owner.restoreFailedRemoval(tx.skewer,tx.fuel,tx.energy,tx.cooking);
            if(tx.owner!=null)tx.owner.playerRemovalPending(false);
            PLAYERS.get().remove(player);LOCKS.get().remove(key);
        }
    }
    /** Called at the loader's actual native removal invocation, after playerWillDestroy. */
    public static boolean remove(ServerPlayer player,BlockPos pos,boolean harvest,BooleanSupplier original){
        var tx=PLAYERS.get().get(player);if(tx==null||!tx.pos.equals(pos))return original.getAsBoolean();
        tx.attempted=true;tx.harvest=harvest;
        if(!tx.unchanged())return false; // Never overwrite a synchronous external replacement.
        if(tx.owner!=null){
            tx.skewer=tx.owner.skewer();tx.fuel=tx.owner.fuel();tx.energy=tx.owner.energy();tx.cooking=tx.owner.cooking();
            tx.owned=tx.owner.claimRemoval(true);tx.claimed=true;
        }
        boolean removed=original.getAsBoolean();
        tx.nativeRemoved=removed;
        tx.removed=removed&&(tx.owner==null?!tx.level.getBlockState(pos).equals(tx.clicked):!tx.live())
                &&(!tx.paired||tx.removedPositions.contains(tx.lower)&&tx.removedPositions.contains(tx.lower.above()));
        return tx.removed;
    }
}
