package com.streetfood.core.neoforge.tooltip;

import com.streetfood.core.tooltip.ProbeMixingBowlProvider;
import java.util.function.Function;
import mcjty.theoneprobe.api.ITheOneProbe;

public final class ProbeMixingBowlPlugin implements Function<ITheOneProbe, Void> {
    @Override
    public Void apply(ITheOneProbe probe) {
        probe.registerProvider(new ProbeMixingBowlProvider());
        return null;
    }
}
