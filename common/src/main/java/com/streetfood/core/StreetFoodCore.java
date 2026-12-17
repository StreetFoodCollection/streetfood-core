package com.streetfood.core;

import com.streetfood.core.content.ModContent;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared bootstrap. Loader entry points call this once during initialization. */
public final class StreetFoodCore {
    public static final String MOD_ID = "streetfood_core";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private StreetFoodCore() {
    }

    public static void init(ModContent.Registrar registry) {
        LOGGER.info("Initializing StreetFood Core (build {})", BuildInfo.COMMIT);
        ModContent.register(registry);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
