package com.streetfood.core.fabric;

import com.streetfood.core.StreetFoodCore;
import com.streetfood.core.content.MixingBowlBlock;
import com.streetfood.core.content.StoveBlock;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** Attaches registered addon blocks during Fabric's common initialization, in either mod order. */
public final class FabricRegionalDevices {
    private FabricRegionalDevices() {}

    public static void registerStove(StoveBlock block) {
        addSupportedBlock("stove", block);
    }

    public static void registerMixingBowl(MixingBowlBlock block) {
        addSupportedBlock("mixing_bowl", block);
    }

    private static void addSupportedBlock(String path, Block block) {
        var key = StreetFoodCore.id(path);
        var registry = BuiltInRegistries.BLOCK_ENTITY_TYPE;
        registry.getOptional(key).ifPresentOrElse(
            type -> ((FabricBlockEntityType) type).addSupportedBlock(block),
            () -> RegistryEntryAddedCallback.event(registry).register((rawId, id, type) -> {
                if (key.equals(id)) ((FabricBlockEntityType) type).addSupportedBlock(block);
            })
        );
    }
}
