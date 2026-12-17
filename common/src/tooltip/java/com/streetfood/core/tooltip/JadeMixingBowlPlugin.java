package com.streetfood.core.tooltip;

import com.streetfood.core.content.PanBlock;
import com.streetfood.core.content.PanBlockEntity;
import com.streetfood.core.content.VerticalRoasterBlock;
import com.streetfood.core.content.VerticalRoasterBlockEntity;
import com.streetfood.core.content.OilPressBlock;
import com.streetfood.core.content.OilPressBlockEntity;
import com.streetfood.core.content.GrinderBlock;
import com.streetfood.core.content.GrinderBlockEntity;
import com.streetfood.core.content.GrillBlock;
import com.streetfood.core.content.GrillBlockEntity;
import com.streetfood.core.content.StoveBlock;
import com.streetfood.core.content.StoveBlockEntity;
import com.streetfood.core.content.MixingBowlBlock;
import com.streetfood.core.content.CookingPotBlock;
import com.streetfood.core.content.MixingBowlBlockEntity;
import com.streetfood.core.content.CookingPotBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class JadeMixingBowlPlugin implements IWailaPlugin, IBlockComponentProvider,
        IServerDataProvider<BlockAccessor> {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(this, MixingBowlBlockEntity.class);
        registration.registerBlockDataProvider(this, CookingPotBlockEntity.class);
        registration.registerBlockDataProvider(this, PanBlockEntity.class);
        registration.registerBlockDataProvider(this, VerticalRoasterBlockEntity.class);
        registration.registerBlockDataProvider(this, OilPressBlockEntity.class);
        registration.registerBlockDataProvider(this, GrinderBlockEntity.class);
        registration.registerBlockDataProvider(this, GrillBlockEntity.class);
        registration.registerBlockDataProvider(this, StoveBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(this, MixingBowlBlock.class);
        registration.registerBlockComponent(this, CookingPotBlock.class);
        registration.registerBlockComponent(this, PanBlock.class);
        registration.registerBlockComponent(this, VerticalRoasterBlock.class);
        registration.addRayTraceCallback((hit, current, original) -> {
            if (!(current instanceof BlockAccessor block) || !(block.getBlock() instanceof VerticalRoasterBlock)
                    || block.getBlockEntity() != null) return current;
            var owner = VerticalRoasterBlock.resolveLower(block.getLevel(), block.getPosition());
            if (owner == null) return current;
            return registration.blockAccessor().from(block)
                .hit(block.getHitResult().withPosition(owner.getBlockPos()))
                .blockState(owner.getBlockState()).blockEntity(owner).build();
        });
        registration.registerBlockComponent(this, OilPressBlock.class);
        registration.registerBlockComponent(this, GrinderBlock.class);
        registration.registerBlockComponent(this, GrillBlock.class);
        registration.registerBlockComponent(this, StoveBlock.class);
    }

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        DeviceTooltip.write(data, accessor.getBlockEntity(), accessor.getLevel().registryAccess());
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        DeviceTooltip.read(accessor.getServerData(), accessor.getPosition(), accessor.getLevel().registryAccess())
            .ifPresent(snapshot -> DeviceTooltip.append(snapshot, tooltip::add));
    }

    @Override
    public ResourceLocation getUid() {
        return DeviceTooltip.ID;
    }
}
