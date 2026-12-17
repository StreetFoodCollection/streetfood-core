package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class StoveBlock extends BaseEntityBlock {
    public static final MapCodec<StoveBlock> CODEC=simpleCodec(StoveBlock::new);
    public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT=BlockStateProperties.LIT;
    private static final EnumMap<Direction,VoxelShape> SHAPES=shapes();
    public StoveBlock(Properties properties){super(properties);registerDefaultState(defaultBlockState().setValue(FACING,Direction.NORTH).setValue(LIT,false));}
    @Override public MapCodec<StoveBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING,LIT);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override protected BlockState rotate(BlockState state,Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState state,Mirror mirror){return state.rotate(mirror.getRotation(state.getValue(FACING)));}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new StoveBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return level.isClientSide?null:createTickerHelper(type,ModContent.STOVE_ENTITY.get(),StoveBlockEntity::tick);}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return SHAPES.get(state.getValue(FACING));}
    @Override protected VoxelShape getBlockSupportShape(BlockState state,BlockGetter level,BlockPos pos){return Shapes.or(SHAPES.get(state.getValue(FACING)),Block.box(0,15,0,16,16,16));}

    public static boolean hatchHit(BlockState state,BlockPos pos,BlockHitResult hit){
        Direction front=state.getValue(FACING);if(hit.getDirection()!=front)return false;
        double x=hit.getLocation().x-pos.getX(),y=hit.getLocation().y-pos.getY(),z=hit.getLocation().z-pos.getZ();
        double lateral=front.getAxis()==Direction.Axis.Z?x:z;
        double depth=front==Direction.NORTH?z:front==Direction.SOUTH?1-z:front==Direction.WEST?x:1-x;
        return lateral>=2/16.0&&lateral<=14/16.0&&y>=3.5/16.0&&y<=11.5/16.0&&depth>=-.5/16&&depth<=1.5/16;
    }
    public static InteractionResult shiftedInteraction(Level level,Player player,InteractionHand hand,BlockHitResult hit){
        var state=level.getBlockState(hit.getBlockPos());
        if(!player.isShiftKeyDown()||player.isSpectator()||!(state.getBlock() instanceof StoveBlock block)||!hatchHit(state,hit.getBlockPos(),hit))return InteractionResult.PASS;
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.sidedSuccess(level.isClientSide);
        if(player.getMainHandItem().isEmpty())block.useWithoutItem(state,level,hit.getBlockPos(),player,hit);
        else block.useItemOn(player.getMainHandItem(),state,level,hit.getBlockPos(),player,hand,hit);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(!hatchHit(state,pos,hit))return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if(hand!=InteractionHand.MAIN_HAND)return ItemInteractionResult.sidedSuccess(level.isClientSide);
        if(stack.isEmpty())return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if(!level.isClientSide&&!player.isSpectator()&&level.getBlockEntity(pos) instanceof StoveBlockEntity stove){
            int inserted=stove.insert(stack,player.isShiftKeyDown()?stack.getCount():1);
            if(!player.isCreative())stack.shrink(inserted);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(!player.getMainHandItem().isEmpty()||!hatchHit(state,pos,hit))return InteractionResult.PASS;
        if(!level.isClientSide&&!player.isSpectator()&&level.getBlockEntity(pos) instanceof StoveBlockEntity stove)stove.extract(player,player.isShiftKeyDown());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState replacement,boolean moving){
        if(!state.is(replacement.getBlock())&&!level.isClientSide&&level.getBlockEntity(pos) instanceof StoveBlockEntity stove)
            for(ItemStack stack:stove.drainForRemoval())Containers.dropItemStack(level,pos.getX(),pos.getY(),pos.getZ(),stack);
        super.onRemove(state,level,pos,replacement,moving);
    }
    @Override public void animateTick(BlockState state,Level level,BlockPos pos,RandomSource random){
        if(!state.getValue(LIT))return;
        Direction front=state.getValue(FACING);double side=(random.nextDouble()-.5)*.35;
        double x=pos.getX()+.5+front.getStepX()*.51+(front.getAxis()==Direction.Axis.Z?side:0);
        double z=pos.getZ()+.5+front.getStepZ()*.51+(front.getAxis()==Direction.Axis.X?side:0);
        double y=pos.getY()+.45+random.nextDouble()*.15;
        if(random.nextDouble()<.15){level.addParticle(ParticleTypes.SMOKE,x,y,z,0,.015,0);level.addParticle(ParticleTypes.SMALL_FLAME,x,y,z,0,0,0);}
        if(random.nextDouble()<.08)level.playLocalSound(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,SoundEvents.FIRE_AMBIENT,SoundSource.BLOCKS,.25F,.9F+random.nextFloat()*.1F,false);
    }
    private static EnumMap<Direction,VoxelShape> shapes(){
        VoxelShape north=Shapes.or(Block.box(2, 0, 2, 4, 2, 4),
                Block.box(2, 0, 12, 4, 2, 14),
                Block.box(12, 0, 2, 14, 2, 4),
                Block.box(12, 0, 12, 14, 2, 14),
                Block.box(1, 2, 1, 15, 13, 15),
                Block.box(0.75, 2, 0.75, 15.25, 3, 15.25),
                Block.box(0, 13, 0, 16, 14, 16),
                Block.box(2, 14, 2, 14, 15, 4),
                Block.box(2, 14, 12, 14, 15, 14),
                Block.box(2, 14, 4, 4, 15, 12),
                Block.box(12, 14, 4, 14, 15, 12),
                Block.box(4, 14, 4, 12, 14.25, 12),
                Block.box(4, 15, 4, 5, 16, 12),
                Block.box(7.5, 15, 4, 8.5, 16, 12),
                Block.box(11, 15, 4, 12, 16, 12),
                Block.box(2.5, 4, 0.5, 13.5, 11, 1),
                Block.box(4, 6, 0.25, 12, 9.75, 0.5),
                Block.box(4, 5.75, 0, 4.5, 10, 0.25),
                Block.box(6, 5.75, 0, 6.5, 10, 0.25),
                Block.box(8, 5.75, 0, 8.5, 10, 0.25),
                Block.box(10, 5.75, 0, 10.5, 10, 0.25),
                Block.box(11.5, 5.75, 0, 12.0, 10, 0.25),
                Block.box(9, 4.5, 0, 12.5, 5.25, 0.5),
                Block.box(3, 4.25, 0.25, 3.5, 4.75, 0.5),
                Block.box(3, 10.25, 0.25, 3.5, 10.75, 0.5),
                Block.box(12.5, 4.25, 0.25, 13.0, 4.75, 0.5),
                Block.box(12.5, 10.25, 0.25, 13.0, 10.75, 0.5));
        EnumMap<Direction,VoxelShape> shapes=new EnumMap<>(Direction.class);
        for(Direction front:Direction.Plane.HORIZONTAL){
            int turns=switch(front){case NORTH->0;case EAST->1;case SOUTH->2;default->3;};VoxelShape shape=Shapes.empty();
            for(var box:north.toAabbs()){
                double x0=box.minX,x1=box.maxX,z0=box.minZ,z1=box.maxZ;
                for(int j=0;j<turns;j++){double old0=x0,old1=x1;x0=1-z1;x1=1-z0;z0=old0;z1=old1;}
                shape=Shapes.or(shape,Shapes.box(x0,box.minY,z0,x1,box.maxY,z1));
            }
            shapes.put(front,shape);
        }
        return shapes;
    }
}
