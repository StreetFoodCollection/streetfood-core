package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import com.streetfood.core.recipe.FryingRecipe;
import java.util.EnumMap;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** The supplied unrotated handle points east. Shape, food and effect centers use the same pivot. */
public final class PanBlock extends BaseEntityBlock {
    public static final MapCodec<PanBlock> CODEC=simpleCodec(PanBlock::new);
    public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
    public static final double CLEARANCE_SHIFT_X = -2 / 16.0;
    private static final EnumMap<Direction,VoxelShape> SHAPES=shapes();
    public PanBlock(Properties properties){super(properties);registerDefaultState(defaultBlockState().setValue(FACING,Direction.EAST));}
    @Override public MapCodec<PanBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override protected BlockState rotate(BlockState state,Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState state,Mirror mirror){return state.rotate(mirror.getRotation(state.getValue(FACING)));}
    @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){var below=pos.below();var support=level.getBlockState(below);return support.getBlock() instanceof StoveBlock||support.isFaceSturdy(level,below,Direction.UP);}
    @Override protected BlockState updateShape(BlockState state,Direction direction,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos neighborPos){return direction==Direction.DOWN&&!state.canSurvive(level,pos)?Blocks.AIR.defaultBlockState():super.updateShape(state,direction,neighbor,level,pos,neighborPos);}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new PanBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return level.isClientSide?null:createTickerHelper(type,ModContent.PAN_ENTITY.get(),PanBlockEntity::tick);}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return SHAPES.get(state.getValue(FACING));}
    public static int turns(Direction facing){return switch(facing){case EAST->0;case SOUTH->1;case WEST->2;default->3;};}
    public static double[] panCenter(Direction facing) {
        return rotatePoint(facing, .5 + CLEARANCE_SHIFT_X, .5);
    }
    public static double[] rotatePoint(Direction facing,double x,double z){for(int j=0;j<turns(facing);j++){double old=x;x=1-z;z=old;}return new double[]{x,z};}
    public static InteractionResult shiftedInteraction(Level level,Player player,InteractionHand hand,BlockHitResult hit){
        if(!player.isShiftKeyDown()||player.isSpectator()||!level.getBlockState(hit.getBlockPos()).is(ModContent.PAN.get()))return InteractionResult.PASS;
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.sidedSuccess(level.isClientSide);
        var held=player.getMainHandItem();
        if(!held.isEmpty()&&held.getItem() instanceof BlockItem&&FryingRecipe.select(level,held).isEmpty())return InteractionResult.PASS;
        var block=(PanBlock)ModContent.PAN.get();var state=level.getBlockState(hit.getBlockPos());
        if(held.isEmpty())block.useWithoutItem(state,level,hit.getBlockPos(),player,hit);
        else block.useItemOn(held,state,level,hit.getBlockPos(),player,hand,hit);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(hand!=InteractionHand.MAIN_HAND)return ItemInteractionResult.sidedSuccess(level.isClientSide);
        if(stack.isEmpty())return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if(stack.getItem() instanceof BlockItem&&FryingRecipe.select(level,stack).isEmpty())return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if(!level.isClientSide&&!player.isSpectator()&&level.getBlockEntity(pos) instanceof PanBlockEntity pan&&pan.insert(stack)&&!player.isCreative())stack.shrink(1);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(!player.getMainHandItem().isEmpty())return InteractionResult.PASS;
        if(!level.isClientSide&&!player.isSpectator()&&level.getBlockEntity(pos) instanceof PanBlockEntity pan)pan.interactEmpty(player,player.isShiftKeyDown());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState replacement,boolean moving){
        if(!state.is(replacement.getBlock())&&!level.isClientSide&&level.getBlockEntity(pos) instanceof PanBlockEntity pan)
            for(ItemStack stack:pan.drainForRemoval())Containers.dropItemStack(level,pos.getX(),pos.getY(),pos.getZ(),stack);
        super.onRemove(state,level,pos,replacement,moving);
    }
    @Override public void animateTick(BlockState state,Level level,BlockPos pos,RandomSource random){
        if(!(level.getBlockEntity(pos) instanceof PanBlockEntity pan)||!pan.heating())return;
        double[] center=panCenter(state.getValue(FACING));
        if(random.nextDouble()<.12)level.addParticle(ParticleTypes.SMOKE,pos.getX()+center[0],pos.getY()+.18,pos.getZ()+center[1],0,.015,0);
        if(random.nextDouble()<.04)level.playLocalSound(pos.getX()+center[0],pos.getY()+.2,pos.getZ()+center[1],SoundEvents.FURNACE_FIRE_CRACKLE,SoundSource.BLOCKS,.15F,1F,false);
    }
    private static EnumMap<Direction,VoxelShape> shapes(){
        VoxelShape east=Shapes.or(Block.box(5,0,2.5,11,1,4.5),
                Block.box(4,0,4.5,12,1,5.5),
                Block.box(3,0,5.5,13,1,10.5),
                Block.box(4,0,10.5,12,1,11.5),
                Block.box(5,0,11.5,11,1,13.5),
                Block.box(5,1,2.5,11,2.5,3.5),
                Block.box(4,1,3.5,5,2.5,5.5),
                Block.box(11,1,3.5,12,2.5,5.5),
                Block.box(3,1,5.5,4,2.5,10.5),
                Block.box(12,1,5.5,13,2.5,10.5),
                Block.box(4,1,10.5,5,2.5,12.5),
                Block.box(11,1,10.5,12,2.5,12.5),
                Block.box(5,1,12.5,11,2.5,13.5),
                Block.box(13,0.8,7,14.5,1.8,9),
                Block.box(14.5,0.65,6.75,17.75,2,9.25)).move(CLEARANCE_SHIFT_X, 0, 0);
        EnumMap<Direction,VoxelShape> result=new EnumMap<>(Direction.class);
        for(Direction facing:Direction.Plane.HORIZONTAL){
            VoxelShape rotated=Shapes.empty();
            for(var b:east.toAabbs()){
                double[] a=rotatePoint(facing,b.minX,b.minZ),c=rotatePoint(facing,b.maxX,b.maxZ);
                rotated=Shapes.or(rotated,Shapes.box(Math.min(a[0],c[0]),b.minY,Math.min(a[1],c[1]),Math.max(a[0],c[0]),b.maxY,Math.max(a[1],c[1])));
            }
            result.put(facing,rotated);
        }
        return result;
    }
}
