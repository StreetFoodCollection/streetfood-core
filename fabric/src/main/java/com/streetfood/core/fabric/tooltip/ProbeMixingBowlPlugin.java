package com.streetfood.core.fabric.tooltip;

import com.streetfood.core.tooltip.ProbeMixingBowlProvider;
import mcjty.theoneprobe.api.ITheOneProbe;
import mcjty.theoneprobe.api.TheOneProbePlugin;

public final class ProbeMixingBowlPlugin implements TheOneProbePlugin {
    @Override
    public void register(ITheOneProbe probe) {
        probe.registerProvider(new ProbeMixingBowlProvider());
    }
}
