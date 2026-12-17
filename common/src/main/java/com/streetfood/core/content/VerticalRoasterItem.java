package com.streetfood.core.content;

import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Stage both halves without shape/neighbor publication; vanilla consumes only after success. */
public final class VerticalRoasterItem extends BlockItem {
    public VerticalRoasterItem(Block block,Properties properties){super(block,properties);}
    private boolean permitted(BlockPlaceContext context,BlockState lower){
        Level level=context.getLevel();BlockPos pos=context.getClickedPos(),upper=pos.above();Player player=context.getPlayer();
        if(level.isOutsideBuildHeight(pos)||level.isOutsideBuildHeight(upper)
                ||!level.getWorldBorder().isWithinBounds(pos)||!level.getWorldBorder().isWithinBounds(upper)
                ||!level.hasChunkAt(pos)||!level.hasChunkAt(upper)||!level.hasChunkAt(pos.below()))return false;
        if(player!=null&&(player.isSpectator()||!level.mayInteract(player,pos)||!level.mayInteract(player,upper)
                ||!player.mayUseItemAt(pos,context.getClickedFace(),context.getItemInHand())
                ||!player.mayUseItemAt(upper,context.getClickedFace(),context.getItemInHand())))return false;
        // Prevent native post-placement item state tags from splitting ownership/activating LIT.
        if(!context.getItemInHand().getOrDefault(DataComponents.BLOCK_STATE,BlockItemStateProperties.EMPTY).properties().isEmpty())return false;
        BlockPlaceContext top=BlockPlaceContext.at(context,upper,Direction.UP);
        return level.getBlockEntity(pos)==null&&level.getBlockEntity(upper)==null
                &&level.getBlockState(pos).canBeReplaced(context)&&level.getBlockState(upper).canBeReplaced(top)
                &&lower.canSurvive(level,pos)
                &&level.isUnobstructed(lower,pos,(player==null?net.minecraft.world.phys.shapes.CollisionContext.empty():net.minecraft.world.phys.shapes.CollisionContext.of(player)))
                &&level.isUnobstructed(lower.setValue(VerticalRoasterBlock.HALF,DoubleBlockHalf.UPPER),upper,(player==null?net.minecraft.world.phys.shapes.CollisionContext.empty():net.minecraft.world.phys.shapes.CollisionContext.of(player)));
    }
    @Override protected boolean canPlace(BlockPlaceContext context,BlockState state){return permitted(context,state)&&super.canPlace(context,state);}
    @Override protected boolean placeBlock(BlockPlaceContext context,BlockState lower){
        if(!permitted(context,lower))return false;
        Level level=context.getLevel();if(level.isClientSide)return true; // server owns installation and consumption
        BlockPos pos=context.getClickedPos(),top=pos.above();
        BlockState oldLower=level.getBlockState(pos),oldUpper=level.getBlockState(top);
        BlockState upper=lower.setValue(VerticalRoasterBlock.HALF,DoubleBlockHalf.UPPER);
        return VerticalRoasterBlock.placementScope(level,pos,()->{
            boolean committed=false;
            net.minecraft.world.level.block.entity.BlockEntity owner=null;
            try{
                if(!VerticalRoasterBlock.stagePair(level,pos,lower,upper,oldUpper))return false;
                owner=level.getBlockEntity(pos);
                level.sendBlockUpdated(pos,oldLower,lower,Block.UPDATE_CLIENTS);
                if(!VerticalRoasterBlock.ownsPair(level,pos,lower,upper,owner))return false;
                level.sendBlockUpdated(top,oldUpper,upper,Block.UPDATE_CLIENTS);
                if(!VerticalRoasterBlock.ownsPair(level,pos,lower,upper,owner))return false;
                level.updateNeighborsAt(pos,getBlock());
                if(!VerticalRoasterBlock.ownsPair(level,pos,lower,upper,owner))return false;
                level.updateNeighborsAt(top,getBlock());
                if(!VerticalRoasterBlock.ownsPair(level,pos,lower,upper,owner))return false;
                lower.updateNeighbourShapes(level,pos,Block.UPDATE_ALL);
                if(!VerticalRoasterBlock.ownsPair(level,pos,lower,upper,owner))return false;
                upper.updateNeighbourShapes(level,top,Block.UPDATE_ALL);
                committed=VerticalRoasterBlock.ownsPair(level,pos,lower,upper,owner);
                return committed;
            }finally{
                if(!committed){
                    // Suppression remains active through publication and rollback. Never
                    // restore over an external replacement, even after a successful stage.
                    if(VerticalRoasterBlock.retained(level,pos)&&level.getBlockState(pos).equals(lower))VerticalRoasterBlock.silentSet(level,pos,oldLower);
                    if(VerticalRoasterBlock.retained(level,top)&&level.getBlockState(top).equals(upper))VerticalRoasterBlock.silentSet(level,top,oldUpper);
                }
            }
        });
    }
}
