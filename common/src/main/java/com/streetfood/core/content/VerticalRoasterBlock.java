package com.streetfood.core.content;

import com.mojang.serialization.MapCodec;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Lower-owned two-block structure. All teardown resolves an exact, same-facing pair. */
public final class VerticalRoasterBlock extends BaseEntityBlock {
    public static final MapCodec<VerticalRoasterBlock> CODEC = simpleCodec(VerticalRoasterBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final Map<DoubleBlockHalf, EnumMap<Direction,VoxelShape>> SHAPES = shapes();
    private record Key(Level level, BlockPos pos) { }
    // Scoped, synchronous claims: stale/reentrant explosion callbacks must not harvest twice.
    private static final ThreadLocal<Set<Key>> EXPLODING = ThreadLocal.withInitial(HashSet::new);
    private static final ThreadLocal<Set<Key>> WRITTEN = ThreadLocal.withInitial(HashSet::new);
    private static final ThreadLocal<Map<Key,Set<BlockPos>>> PLACEMENTS = ThreadLocal.withInitial(HashMap::new);
    private static final ThreadLocal<Set<Key>> SILENT = ThreadLocal.withInitial(HashSet::new);

    public VerticalRoasterBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING,Direction.NORTH)
                .setValue(HALF,DoubleBlockHalf.LOWER).setValue(LIT,false));
    }
    @Override public MapCodec<VerticalRoasterBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING,HALF,LIT);}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return SHAPES.get(state.getValue(HALF)).get(state.getValue(FACING));}
    @Override protected BlockState rotate(BlockState state,Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState state,Mirror mirror){return state.rotate(mirror.getRotation(state.getValue(FACING)));}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return state.getValue(HALF)==DoubleBlockHalf.LOWER?new VerticalRoasterBlockEntity(pos,state):null;}

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return level.isClientSide||state.getValue(HALF)!=DoubleBlockHalf.LOWER?null:createTickerHelper(type,ModContent.VERTICAL_ROASTER_ENTITY.get(),VerticalRoasterBlockEntity::tick);}
    public static int zone(BlockState state,BlockPos pos,net.minecraft.world.phys.BlockHitResult hit){
        Direction front=state.getValue(FACING);if(hit.getDirection()!=front)return 0;
        double x=hit.getLocation().x-pos.getX(),y=hit.getLocation().y-pos.getY(),z=hit.getLocation().z-pos.getZ();
        double side=front.getAxis()==Direction.Axis.Z?x:z;
        double depth=front==Direction.NORTH?z:front==Direction.SOUTH?1-z:front==Direction.WEST?x:1-x;
        double nearest=Double.POSITIVE_INFINITY;
        for(var box:SHAPES.get(state.getValue(HALF)).get(front).toAabbs()){
            double a=front.getAxis()==Direction.Axis.Z?box.minX:box.minZ,b=front.getAxis()==Direction.Axis.Z?box.maxX:box.maxZ;
            if(side<a-.001||side>b+.001||y<box.minY-.001||y>box.maxY+.001)continue;
            double plane=front==Direction.NORTH?box.minZ:front==Direction.SOUTH?1-box.maxZ:front==Direction.WEST?box.minX:1-box.maxX;
            nearest=Math.min(nearest,plane);
        }
        boolean surface=Math.abs(depth-nearest)<=.001;
        if(!surface)return 0;
        if(state.getValue(HALF)==DoubleBlockHalf.LOWER&&side>=3/16.0&&side<=13/16.0&&y>=2/16.0&&y<=5/16.0&&depth>=.5/16.0-.001&&depth<=2/16.0)return 1;
        double height=y+(state.getValue(HALF)==DoubleBlockHalf.UPPER?1:0);
        return height>=7/16.0&&depth<=13/16.0+.001?2:0;
    }
    public static net.minecraft.world.InteractionResult interact(Level level,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit){
        var state=level.getBlockState(hit.getBlockPos());if(!state.is(ModContent.VERTICAL_ROASTER.get())||player.isSpectator())return net.minecraft.world.InteractionResult.PASS;
        int zone=zone(state,hit.getBlockPos(),hit);if(zone==0)return net.minecraft.world.InteractionResult.PASS;
        var held=player.getItemInHand(hand);var resolved=resolveLower(level,hit.getBlockPos());
        boolean relevant=held.isEmpty()||zone==1&&resolved!=null&&resolved.fuelItem(held)||zone==2&&(held.getItem() instanceof KitchenKnifeItem||held.is(ModContent.LOADED_SKEWER.get())||held.is(ModContent.ROASTED_SKEWER.get())||held.is(ModContent.METAL_SKEWER.get()));
        if(!relevant)return net.minecraft.world.InteractionResult.PASS;
        if(hand!=net.minecraft.world.InteractionHand.MAIN_HAND)return net.minecraft.world.InteractionResult.CONSUME;
        if(!level.isClientSide){var owner=resolveLower(level,hit.getBlockPos());if(owner!=null)owner.interact(player,hand,zone==1);}
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,net.minecraft.world.phys.BlockHitResult hit){return interact(level,player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);}
    @Override protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,net.minecraft.world.InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit){return interact(level,player,hand,hit).consumesAction()?net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide):net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;}
    public static boolean visualEffects(BlockState state,boolean cooking){return state.getValue(HALF)==DoubleBlockHalf.LOWER&&state.getValue(LIT)&&cooking;}
    @Override public void animateTick(BlockState state,Level level,BlockPos pos,RandomSource random){
        if(!(level.getBlockEntity(pos) instanceof VerticalRoasterBlockEntity owner)||!visualEffects(state,owner.cooking()))return;
        if(random.nextInt(8)==0)level.addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE,pos.getX()+.5,pos.getY()+1.4,pos.getZ()+.5,0,.015,0);
        if(random.nextInt(16)==0)level.playLocalSound(pos.getX()+.5,pos.getY()+.8,pos.getZ()+.5,net.minecraft.sounds.SoundEvents.CAMPFIRE_CRACKLE,net.minecraft.sounds.SoundSource.BLOCKS,.12F,1,false);
    }
    private static BlockPos otherPos(BlockPos pos,BlockState state){return state.getValue(HALF)==DoubleBlockHalf.LOWER?pos.above():pos.below();}
    private static boolean matches(BlockState state,BlockState other){
        return other.is(state.getBlock()) && other.getValue(HALF)!=state.getValue(HALF)
                && other.getValue(FACING)==state.getValue(FACING);
    }
    public static boolean exploding(Level level,BlockPos lower){return EXPLODING.get().contains(new Key(level,lower));}
    public static boolean available(Level level,BlockPos pos){return !SILENT.get().contains(new Key(level,pos));}
    public static boolean paired(LevelReader level,BlockPos pos,BlockState state){
        BlockPos other=otherPos(pos,state);
        return level.hasChunkAt(other)&&matches(state,level.getBlockState(other));
    }
    /** Access point: requires both installed halves, same facing, exact lower BE, loaded chunk. */
    public static VerticalRoasterBlockEntity resolveLower(Level level,BlockPos pos){
        if(!level.hasChunkAt(pos))return null;
        BlockState state=level.getBlockState(pos);
        if(!state.is(ModContent.VERTICAL_ROASTER.get())||!paired(level,pos,state))return null;
        BlockPos lower=state.getValue(HALF)==DoubleBlockHalf.LOWER?pos:pos.below();
        return level.getBlockEntity(lower) instanceof VerticalRoasterBlockEntity entity&&!entity.isRemoved()?entity:null;
    }
    @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
        BlockPos support=state.getValue(HALF)==DoubleBlockHalf.LOWER?pos.below():pos.below(2);
        return level.hasChunkAt(support)&&level.getBlockState(support).isFaceSturdy(level,support,Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState state,Direction direction,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos neighborPos){
        // Do not return AIR here: vanilla shape propagation would choose an independent drop route.
        if(!level.isClientSide())level.scheduleTick(pos,this,1);
        return state;
    }
    @Override protected void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){
        Key key=new Key(level,pos);Set<BlockPos> lost=PLACEMENTS.get().get(key);
        if(lost!=null&&!WRITTEN.get().contains(key))lost.add(pos.immutable());
        if(!level.isClientSide)level.scheduleTick(pos,this,1);
    }
    @Override protected void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){validate(level,pos);}
    public static void validate(ServerLevel level,BlockPos pos){
        if(!level.hasChunkAt(pos))return;
        BlockState state=level.getBlockState(pos);
        if(!state.is(ModContent.VERTICAL_ROASTER.get()))return;
        if(!paired(level,pos,state)||!state.canSurvive(level,pos)){
            // A malformed upper owns no item; only surviving lower halves may return a device.
            if(state.getValue(HALF)==DoubleBlockHalf.UPPER&&paired(level,pos,state))level.destroyBlock(pos.below(),true);
            else level.destroyBlock(pos,state.getValue(HALF)==DoubleBlockHalf.LOWER);
        }else{
            var owner=resolveLower(level,pos);if(owner!=null)owner.syncLit();
            if(state.getValue(HALF)==DoubleBlockHalf.UPPER&&level.getBlockEntity(pos)!=null)level.removeBlockEntity(pos);
        }
    }
    /** Loader chunk-load adapters schedule validation; no lookup ever loads another chunk. */
    public static void loadedChunk(LevelChunk chunk){
        if(!(chunk.getLevel() instanceof ServerLevel level))return;
        var sections=chunk.getSections();
        for(int i=0;i<sections.length;i++){
            var section=sections[i];
            if(!section.maybeHas(s->s.is(ModContent.VERTICAL_ROASTER.get())))continue;
            for(int x=0;x<16;x++)for(int y=0;y<16;y++)for(int z=0;z<16;z++)
                if(section.getBlockState(x,y,z).is(ModContent.VERTICAL_ROASTER.get()))
                    // Queue on this chunk's own container, even if the loader event precedes
                    // registration with ServerLevel's global tick scheduler.
                    chunk.getBlockTicks().schedule(new net.minecraft.world.ticks.ScheduledTick<>(ModContent.VERTICAL_ROASTER.get(),
                            new BlockPos(chunk.getPos().getMinBlockX()+x,level.getSectionYFromSectionIndex(i)*16+y,chunk.getPos().getMinBlockZ()+z),
                            level.getGameTime()+1,level.nextSubTickCount()));
        }
    }
    static boolean placementScope(Level level,BlockPos pos,java.util.function.BooleanSupplier action){
        Key bottom=new Key(level,pos.immutable()),top=new Key(level,pos.above());
        if(SILENT.get().contains(bottom)||SILENT.get().contains(top))return false;
        SILENT.get().add(bottom);SILENT.get().add(top);
        Set<BlockPos> lost=new HashSet<>();PLACEMENTS.get().put(bottom,lost);PLACEMENTS.get().put(top,lost);
        try{return action.getAsBoolean();}
        finally{SILENT.get().remove(bottom);SILENT.get().remove(top);PLACEMENTS.get().remove(bottom);PLACEMENTS.get().remove(top);WRITTEN.get().remove(bottom);WRITTEN.get().remove(top);}
    }
    static boolean stagePair(Level level,BlockPos pos,BlockState lower,BlockState upper,BlockState oldUpper){
        WRITTEN.get().add(new Key(level,pos));
        if(!level.setBlock(pos,lower,Block.UPDATE_KNOWN_SHAPE))return false;
        BlockEntity owner=level.getBlockEntity(pos);
        // The first write invokes the replaced block synchronously. Do not clobber its edits.
        if(!ownsLower(level,pos,lower,owner)||!level.getBlockState(pos.above()).equals(oldUpper)
                ||level.getBlockEntity(pos.above())!=null||!lower.canSurvive(level,pos)
                ||PLACEMENTS.get().get(new Key(level,pos)).contains(pos.above()))return false;
        WRITTEN.get().add(new Key(level,pos.above()));
        return level.setBlock(pos.above(),upper,Block.UPDATE_KNOWN_SHAPE)
                &&ownsPair(level,pos,lower,upper,owner);
    }
    static boolean retained(Level level,BlockPos pos){
        Key key=new Key(level,pos);Set<BlockPos> lost=PLACEMENTS.get().get(key);
        return lost==null||(WRITTEN.get().contains(key)&&!lost.contains(pos));
    }
    static boolean ownsLower(Level level,BlockPos pos,BlockState lower,BlockEntity owner){
        return retained(level,pos)&&owner instanceof VerticalRoasterBlockEntity&&!owner.isRemoved()
                &&level.getBlockState(pos).equals(lower)&&level.getBlockEntity(pos)==owner;
    }
    static boolean ownsPair(Level level,BlockPos pos,BlockState lower,BlockState upper,BlockEntity owner){
        return ownsLower(level,pos,lower,owner)&&retained(level,pos.above())&&level.getBlockState(pos.above()).equals(upper)
                &&level.getBlockEntity(pos.above())==null&&lower.canSurvive(level,pos);
    }
    /** Used only during native upper-player transfer and placement rollback; retain the clicked half. */
    static void silentSet(Level level,BlockPos pos,BlockState replacement){
        Key key=new Key(level,pos.immutable());boolean added=SILENT.get().add(key);
        try{level.setBlock(pos,replacement,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);}
        finally{if(added)SILENT.get().remove(key);}
    }
    @Override public BlockState playerWillDestroy(Level level,BlockPos pos,BlockState state,Player player){
        // Notification only: this callback is not proof that the native removal will succeed.
        var result=super.playerWillDestroy(level,pos,state,player);
        com.streetfood.core.roasting.RoasterPlayerDestruction.willDestroy(player,pos);
        return result;
    }
    @Override protected List<ItemStack> getDrops(BlockState state,LootParams.Builder params){
        var origin=params.getOptionalParameter(LootContextParams.ORIGIN);
        if(origin!=null&&SILENT.get().contains(new Key(params.getLevel(),BlockPos.containing(origin))))return List.of();
        if(state.getValue(HALF)==DoubleBlockHalf.UPPER){
            if(origin==null)return List.of();
            BlockPos pos=BlockPos.containing(origin);Level level=params.getLevel();
            if(!paired(level,pos,state))return List.of();
            BlockState below=level.getBlockState(pos.below());
            // Native destroyBlock(drop=false) never calls getDrops. Transfer loot here,
            // not in onRemove, whose API cannot distinguish dropping from no-drop removal.
            return ownedDrops(below,params,level.getBlockEntity(pos.below()));
        }
        return ownedDrops(state,params,params.getOptionalParameter(LootContextParams.BLOCK_ENTITY));
    }
    private List<ItemStack> ownedDrops(BlockState state,LootParams.Builder params,BlockEntity entity){
        // Intentionally pure. Native destroy intent is carried by the roaster-only adapters.
        return super.getDrops(state,params.withParameter(LootContextParams.BLOCK_STATE,state));
    }
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState replacement,boolean moving){
        com.streetfood.core.roasting.RoasterPlayerDestruction.replacement(level,pos,state,replacement);
        Set<BlockPos> lost=PLACEMENTS.get().get(new Key(level,pos));
        if(lost!=null&&!state.equals(replacement))lost.add(pos.immutable());
        if(!state.is(replacement.getBlock())&&!level.isClientSide&&!SILENT.get().contains(new Key(level,pos))){
            BlockPos other=otherPos(pos,state);
            if(level.hasChunkAt(other)&&matches(state,level.getBlockState(other))){
                if(state.getValue(HALF)==DoubleBlockHalf.UPPER&&!replacement.isAir())level.destroyBlock(other,true);
                else level.removeBlock(other,false);
            }
        }
        if(!state.is(replacement.getBlock())&&!level.isClientSide&&!SILENT.get().contains(new Key(level,pos))&&level.getBlockEntity(pos) instanceof VerticalRoasterBlockEntity owner){
            for(var stack:owner.claimRemoval(!replacement.isAir()&&level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)))net.minecraft.world.Containers.dropItemStack(level,pos.getX(),pos.getY(),pos.getZ(),stack);
        }
        super.onRemove(state,level,pos,replacement,moving);
    }
    @Override protected void onExplosionHit(BlockState state,Level level,BlockPos pos,Explosion explosion,BiConsumer<ItemStack,BlockPos> drops){
        if(level.isClientSide||!level.hasChunkAt(pos)||!level.getBlockState(pos).equals(state))return;
        if(explosion.getBlockInteraction()==Explosion.BlockInteraction.TRIGGER_BLOCK){super.onExplosionHit(state,level,pos,explosion,drops);return;}
        BlockPos lower=state.getValue(HALF)==DoubleBlockHalf.LOWER?pos:pos.below();
        if(state.getValue(HALF)==DoubleBlockHalf.UPPER){
            if(paired(level,pos,state))level.getBlockState(lower).onExplosionHit(level,lower,explosion,drops);
            else level.removeBlock(pos,false);
            return;
        }
        if(com.streetfood.core.roasting.RoasterDestruction.destroying(level,lower))return;
        var owner=level.getBlockEntity(pos) instanceof VerticalRoasterBlockEntity be?be:null;
        if(owner!=null&&owner.removalClaimed())return;
        Key key=new Key(level,lower.immutable());if(!EXPLODING.get().add(key))return;
        var owned=owner==null?List.<ItemStack>of():owner.claimRemoval(true);
        try{
            super.onExplosionHit(state,level,pos,explosion,(stack,at)->{if(level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS))drops.accept(stack,at);});
            if(level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS))for(var stack:owned)drops.accept(stack,pos);
        }
        finally{EXPLODING.get().remove(key);}
    }
    private static Map<DoubleBlockHalf,EnumMap<Direction,VoxelShape>> shapes(){
        VoxelShape lower=Shapes.or(Block.box(1,0,1,15,1,16),
                Block.box(2,1,2,14,6,15),
                Block.box(3,2,1,13,5,2),
                Block.box(6,4,0.5,10,5,1),
                Block.box(1,6,1,15,7,16),
                Block.box(1,7,1,2,8,15),
                Block.box(14,7,1,15,8,15),
                Block.box(2,7,1,14,8,2),
                Block.box(6,7,7,10,8,11),
                Block.box(1,7,13,15,16,16),
                Block.box(3,9,12,13,15,13),
                Block.box(1,7,11,3,16,13),
                Block.box(13,7,11,15,16,13));
        VoxelShape upper=Shapes.or(Block.box(1,0,13,15,15,16),
                Block.box(1,0,11,3,15,13),
                Block.box(13,0,11,15,15,13),
                Block.box(3,1,12,13,7,13),
                Block.box(3,8,12,13,14,13),
                Block.box(1,15,3,15,16,16),
                Block.box(6,14,7,10,15,11));        Map<DoubleBlockHalf,EnumMap<Direction,VoxelShape>> result=new EnumMap<>(DoubleBlockHalf.class);
        for(DoubleBlockHalf half:DoubleBlockHalf.values()){
            EnumMap<Direction,VoxelShape> directions=new EnumMap<>(Direction.class);
            for(Direction facing:Direction.Plane.HORIZONTAL){
                int turns=switch(facing){case NORTH->0;case EAST->1;case SOUTH->2;default->3;};VoxelShape shape=Shapes.empty();
                for(var box:(half==DoubleBlockHalf.LOWER?lower:upper).toAabbs()){
                    double x0=box.minX,x1=box.maxX,z0=box.minZ,z1=box.maxZ;
                    for(int j=0;j<turns;j++){double old0=x0,old1=x1;x0=1-z1;x1=1-z0;z0=old0;z1=old1;}
                    shape=Shapes.or(shape,Shapes.box(x0,box.minY,z0,x1,box.maxY,z1));
                }
                directions.put(facing,shape);
            }
            result.put(half,directions);
        }
        return result;
    }
}
