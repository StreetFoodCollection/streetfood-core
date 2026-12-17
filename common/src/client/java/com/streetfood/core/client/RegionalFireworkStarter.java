package com.streetfood.core.client;

import com.streetfood.core.fireworks.RegionalFireworkData;
import com.streetfood.core.fireworks.RegionalFireworkPattern;
import java.util.Optional;

public interface RegionalFireworkStarter {
    void streetfood$setPatterns(RegionalFireworkData patterns);

    Optional<RegionalFireworkPattern> streetfood$currentPattern();
}
