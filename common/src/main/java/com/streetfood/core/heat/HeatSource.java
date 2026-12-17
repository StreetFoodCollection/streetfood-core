package com.streetfood.core.heat;

import net.minecraft.world.level.block.entity.BlockEntity;

/** Server-side, demand-driven heat. A recipe belongs to the consumer, never to the source. */
public interface HeatSource {
    /** Only an installed, loaded consumer immediately above may obtain one unit per game tick. */
    boolean requestHeat(BlockEntity consumer);

    /** Implement on a consumer BE; return true only when one heat unit can advance active work. */
    interface Consumer { boolean canAcceptHeat(); }

    /** Does not load chunks. Callers must advance cooking only after requestHeat returns true. */
    static HeatSource below(BlockEntity consumer) {
        if(consumer==null||consumer.isRemoved()||consumer.getLevel()==null||consumer.getLevel().isClientSide)return null;
        var level=consumer.getLevel();var pos=consumer.getBlockPos().below();
        if(!level.hasChunkAt(pos))return null;
        return level.getBlockEntity(pos) instanceof HeatSource source?source:null;
    }
}
