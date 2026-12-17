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
import net.minecraft.world.level.block.entity.BlockEntity;
import mcp.mobius.waila.api.IBlockAccessor;
import mcp.mobius.waila.api.IBlockComponentProvider;
import mcp.mobius.waila.api.IDataProvider;
import mcp.mobius.waila.api.IDataWriter;
import mcp.mobius.waila.api.IPluginConfig;
import mcp.mobius.waila.api.IClientRegistrar;
import mcp.mobius.waila.api.ICommonRegistrar;
import mcp.mobius.waila.api.IServerAccessor;
import mcp.mobius.waila.api.ITooltip;
import mcp.mobius.waila.api.ITargetRedirector;
import mcp.mobius.waila.api.IWailaCommonPlugin;
import mcp.mobius.waila.api.IWailaClientPlugin;

public final class WthitMixingBowlPlugin implements IWailaCommonPlugin, IWailaClientPlugin, IBlockComponentProvider,
        IDataProvider<BlockEntity> {
    @Override
    public void register(ICommonRegistrar registrar) {
        registrar.blockData(this, MixingBowlBlockEntity.class);
        registrar.blockData(this, CookingPotBlockEntity.class);
        registrar.blockData(this, PanBlockEntity.class);
        registrar.blockData(this, VerticalRoasterBlockEntity.class);
        registrar.blockData(this, OilPressBlockEntity.class);
        registrar.blockData(this, GrinderBlockEntity.class);
        registrar.blockData(this, GrillBlockEntity.class);
        registrar.blockData(this, StoveBlockEntity.class);
    }

    @Override
    public void register(IClientRegistrar registrar) {
        registrar.body(this, MixingBowlBlock.class);
        registrar.body(this, CookingPotBlock.class);
        registrar.body(this, PanBlock.class);
        registrar.body(this, VerticalRoasterBlock.class);
        registrar.redirect(this, VerticalRoasterBlock.class);
        registrar.body(this, OilPressBlock.class);
        registrar.body(this, GrinderBlock.class);
        registrar.body(this, GrillBlock.class);
        registrar.body(this, StoveBlock.class);
    }

    @Override
    public ITargetRedirector.Result redirect(ITargetRedirector redirector, IBlockAccessor accessor, IPluginConfig config) {
        if (accessor.getBlockEntity() != null) return redirector.toSelf();
        var owner = VerticalRoasterBlock.resolveLower(accessor.getLevel(), accessor.getPosition());
        return owner == null ? redirector.toSelf()
            : redirector.to(accessor.getBlockHitResult().withPosition(owner.getBlockPos()));
    }

    @Override
    public void appendData(IDataWriter writer, IServerAccessor<BlockEntity> accessor, IPluginConfig config) {
        DeviceTooltip.write(writer.raw(), accessor.getTarget(), accessor.getLevel().registryAccess());
    }

    @Override
    public void appendBody(ITooltip tooltip, IBlockAccessor accessor, IPluginConfig config) {
        DeviceTooltip.read(accessor.getData().raw(), accessor.getPosition(), accessor.getLevel().registryAccess())
            .ifPresent(snapshot -> DeviceTooltip.append(snapshot, tooltip::addLine));
    }
}
