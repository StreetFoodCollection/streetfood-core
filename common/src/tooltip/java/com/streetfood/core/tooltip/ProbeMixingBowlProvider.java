package com.streetfood.core.tooltip;

import com.streetfood.core.content.VerticalRoasterBlock;
import com.streetfood.core.device.DeviceInformation;
import mcjty.theoneprobe.api.IProbeHitData;
import mcjty.theoneprobe.api.IProbeInfo;
import mcjty.theoneprobe.api.IProbeInfoProvider;
import mcjty.theoneprobe.api.ProbeMode;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class ProbeMixingBowlProvider implements IProbeInfoProvider {
    @Override
    public ResourceLocation getID() {
        return DeviceTooltip.ID;
    }

    @Override
    public void addProbeInfo(ProbeMode mode, IProbeInfo info, Player player, Level level,
                             BlockState state, IProbeHitData target) {
        if (level.isClientSide) return;
        var entity = state.getBlock() instanceof VerticalRoasterBlock ? VerticalRoasterBlock.resolveLower(level, target.getPos())
            : level.getBlockEntity(target.getPos());
        if (entity instanceof DeviceInformation device) {
            DeviceTooltip.append(device.deviceInformation(), info::mcText);
        }
    }
}
