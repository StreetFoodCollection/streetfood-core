package com.streetfood.core.fabric.client;

import com.streetfood.core.content.ModContent;
import com.streetfood.core.client.RegionalFireworkModels;
import com.streetfood.core.fireworks.RegionalFireworks;
import com.streetfood.core.client.MixingBowlRenderer;
import com.streetfood.core.client.PanRenderer;
import com.streetfood.core.client.GrillRenderer;
import com.streetfood.core.client.PanVisuals;
import com.streetfood.core.client.BowlVisuals;
import com.streetfood.core.client.GrinderRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelResourceLocation;
import com.streetfood.core.StreetFoodCore;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.transfer.v1.fluid.CauldronFluidContent;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.level.block.Blocks;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;

public final class StreetFoodCoreFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (FabricLoader.getInstance().isModLoaded("wthit")) {
            // WTHIT can first query Fabric fluid storage on both integrated-server threads.
            CauldronFluidContent.getForBlock(Blocks.WATER_CAULDRON);
        }
        net.minecraft.client.gui.screens.MenuScreens.register(ModContent.MIXING_BOWL_MENU.get(),
            com.streetfood.core.client.MixingBowlScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModContent.COOKING_POT_MENU.get(),
            com.streetfood.core.client.CookingPotScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModContent.OIL_PRESS_MENU.get(),
            com.streetfood.core.client.OilPressScreen::new);
        com.streetfood.core.recipe.LoadSkewerRecipe.client(()->Minecraft.getInstance().level);
        RegionalFireworkModels.setLookup(id -> ((FabricBakedModelManager) Minecraft.getInstance().getModelManager()).getModel(id));
        ModelLoadingPlugin.register(context -> {
            context.addModels(RegionalFireworks.starModels());
            context.addModels(BowlVisuals.reload().models());
            context.addModels(PanVisuals.reload().models());
            context.addModels(com.streetfood.core.client.RoasterVisuals.reload().models());
            context.addModels(StreetFoodCore.id("item/loaded_skewer_icon"),StreetFoodCore.id("item/roasted_skewer_icon"));
            context.addModels(StreetFoodCore.id("item/pan_icon"), StreetFoodCore.id("item/kitchen_knife_icon"), StreetFoodCore.id("item/metal_skewer_icon"));
            context.addModels(StreetFoodCore.id("item/grinder_icon"), StreetFoodCore.id("item/stove_icon"),
                StreetFoodCore.id("item/oil_press_icon"));
            context.addModels(GrinderRenderer.CRANK_MODEL, MixingBowlRenderer.CHILI_MODEL, MixingBowlRenderer.ONION_MODEL,
                    MixingBowlRenderer.SALAD_MODEL, MixingBowlRenderer.MIXED_MODEL, MixingBowlRenderer.SPOON_ICON, StreetFoodCore.id("item/mixing_bowl_icon"));
            context.modifyModelAfterBake().register((model, bakeContext) -> {
                for (String tool : java.util.List.of("kitchen_knife", "metal_skewer", "loaded_skewer", "roasted_skewer", "oil_press")) {
                    if (model != null && ModelResourceLocation.inventory(StreetFoodCore.id(tool)).equals(bakeContext.topLevelId())) {
                        return new GuiItemModel(model, () -> ((FabricBakedModelManager) Minecraft.getInstance().getModelManager()).getModel(StreetFoodCore.id("item/"+tool+"_icon")));
                    }
                }
                if (model != null && ModelResourceLocation.inventory(StreetFoodCore.id("pan")).equals(bakeContext.topLevelId())) {
                    return new GuiItemModel(model, () -> ((FabricBakedModelManager) Minecraft.getInstance().getModelManager()).getModel(StreetFoodCore.id("item/pan_icon")));
                }
                if (model != null && ModelResourceLocation.inventory(StreetFoodCore.id("stove")).equals(bakeContext.topLevelId())) {
                    return new GuiItemModel(model, () -> ((FabricBakedModelManager) Minecraft.getInstance().getModelManager()).getModel(StreetFoodCore.id("item/stove_icon")));
                }
                if (model != null && ModelResourceLocation.inventory(StreetFoodCore.id("grinder")).equals(bakeContext.topLevelId())) {
                    return new GuiItemModel(model, () -> ((FabricBakedModelManager) Minecraft.getInstance().getModelManager()).getModel(StreetFoodCore.id("item/grinder_icon")));
                }
                if (model != null && ModelResourceLocation.inventory(StreetFoodCore.id("mixing_bowl")).equals(bakeContext.topLevelId())) {
                    return new GuiItemModel(model, () -> ((FabricBakedModelManager) Minecraft.getInstance().getModelManager()).getModel(StreetFoodCore.id("item/mixing_bowl_icon")));
                }
                if (model != null && ModelResourceLocation.inventory(StreetFoodCore.id("wooden_spoon")).equals(bakeContext.topLevelId())) {
                    return new GuiItemModel(model, () -> ((FabricBakedModelManager) Minecraft.getInstance().getModelManager()).getModel(MixingBowlRenderer.SPOON_ICON));
                }
                return model;
            });
        });
        BlockEntityRendererRegistry.register(ModContent.VERTICAL_ROASTER_ENTITY.get(),context->new com.streetfood.core.client.RoasterRenderer(context,id->((FabricBakedModelManager)Minecraft.getInstance().getModelManager()).getModel(id)));
        BlockEntityRendererRegistry.register(ModContent.PAN_ENTITY.get(), context -> new PanRenderer(context, id -> ((FabricBakedModelManager) Minecraft.getInstance().getModelManager()).getModel(id)));
        BlockEntityRendererRegistry.register(ModContent.GRILL_ENTITY.get(), GrillRenderer::new);
        BlockEntityRendererRegistry.register(ModContent.GRINDER_ENTITY.get(), context ->
                new GrinderRenderer(context, id -> ((FabricBakedModelManager) Minecraft.getInstance().getModelManager()).getModel(id)));
        BlockEntityRendererRegistry.register(ModContent.MIXING_BOWL_ENTITY.get(), context ->
                new MixingBowlRenderer(context, id -> ((FabricBakedModelManager) Minecraft.getInstance().getModelManager()).getModel(id)));
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.PAN.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.GRILL.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.STOVE.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.CHILI_RISTRA.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.CHILI_CROP.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.ONION_CROP.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.WILD_CHILI.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.WILD_ONION.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.LIME_SAPLING.get(), RenderType.cutout());
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register(
            (state, level, pos, tint) -> Minecraft.getInstance().getBlockColors().getColor(
                Blocks.OAK_LEAVES.defaultBlockState(), level, pos, tint),
            ModContent.LIME_LEAVES.get(), ModContent.LEMON_LEAVES.get());
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.ITEM.register(
            (stack, tint) -> Minecraft.getInstance().getBlockColors().getColor(
                Blocks.OAK_LEAVES.defaultBlockState(), null, null, tint),
            ModContent.LIME_LEAVES_ITEM.get(), ModContent.LEMON_LEAVES_ITEM.get());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.HIBISCUS_CROP.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.WILD_HIBISCUS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.RICE_CROP.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.RICE_CROP_UPPER.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.CORN_CROP.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.PINEAPPLE_CROP.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.GARLIC_CROP.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.CILANTRO_CROP.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.WILD_CORN.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.WILD_PINEAPPLE.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.WILD_GARLIC.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModContent.WILD_CILANTRO.get(), RenderType.cutout());
    }
}
