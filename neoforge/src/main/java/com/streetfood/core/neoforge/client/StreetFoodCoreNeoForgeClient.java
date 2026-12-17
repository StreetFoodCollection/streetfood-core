package com.streetfood.core.neoforge.client;

import com.streetfood.core.StreetFoodCore;
import com.streetfood.core.client.MixingBowlRenderer;
import com.streetfood.core.client.PanRenderer;
import com.streetfood.core.client.GrillRenderer;
import com.streetfood.core.client.PanVisuals;
import com.streetfood.core.client.BowlVisuals;
import com.streetfood.core.client.GrinderRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import com.streetfood.core.content.ModContent;
import com.streetfood.core.client.RegionalFireworkModels;
import com.streetfood.core.fireworks.RegionalFireworks;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@Mod(value = StreetFoodCore.MOD_ID, dist = Dist.CLIENT)
public final class StreetFoodCoreNeoForgeClient {
    public StreetFoodCoreNeoForgeClient(IEventBus bus) {
        com.streetfood.core.recipe.LoadSkewerRecipe.client(()->Minecraft.getInstance().level);
        RegionalFireworkModels.setLookup(id -> Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(id)));
        bus.addListener(this::setup);
        bus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event) ->
            event.register((state, level, pos, tint) -> Minecraft.getInstance().getBlockColors().getColor(
                net.minecraft.world.level.block.Blocks.OAK_LEAVES.defaultBlockState(), level, pos, tint),
                ModContent.LIME_LEAVES.get(), ModContent.LEMON_LEAVES.get()));
        bus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) ->
            event.register((stack, tint) -> Minecraft.getInstance().getBlockColors().getColor(
                net.minecraft.world.level.block.Blocks.OAK_LEAVES.defaultBlockState(), null, null, tint),
                ModContent.LIME_LEAVES_ITEM.get(), ModContent.LEMON_LEAVES_ITEM.get()));
        bus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) ->
            event.register(ModContent.MIXING_BOWL_MENU.get(), com.streetfood.core.client.MixingBowlScreen::new));
        bus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) ->
            event.register(ModContent.COOKING_POT_MENU.get(), com.streetfood.core.client.CookingPotScreen::new));
        bus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) ->
            event.register(ModContent.OIL_PRESS_MENU.get(), com.streetfood.core.client.OilPressScreen::new));
        bus.addListener(this::models);
        bus.addListener(this::bakedModels);
        bus.addListener(this::renderers);
    }

    private void models(ModelEvent.RegisterAdditional event) {
        RegionalFireworks.starModels().forEach(id -> event.register(ModelResourceLocation.standalone(id)));
        com.streetfood.core.client.RoasterVisuals.reload().models().forEach(id->event.register(ModelResourceLocation.standalone(id)));
        event.register(ModelResourceLocation.standalone(StreetFoodCore.id("item/loaded_skewer_icon")));
        event.register(ModelResourceLocation.standalone(StreetFoodCore.id("item/roasted_skewer_icon")));
        PanVisuals.reload().models().forEach(id -> event.register(ModelResourceLocation.standalone(id)));
        event.register(ModelResourceLocation.standalone(StreetFoodCore.id("item/pan_icon")));
        event.register(ModelResourceLocation.standalone(StreetFoodCore.id("item/kitchen_knife_icon")));
        event.register(ModelResourceLocation.standalone(StreetFoodCore.id("item/metal_skewer_icon")));
        BowlVisuals.reload().models().forEach(id -> event.register(ModelResourceLocation.standalone(id)));
        event.register(ModelResourceLocation.standalone(StreetFoodCore.id("item/grinder_icon")));
        event.register(ModelResourceLocation.standalone(StreetFoodCore.id("item/stove_icon")));
        event.register(ModelResourceLocation.standalone(StreetFoodCore.id("item/oil_press_icon")));
        event.register(ModelResourceLocation.standalone(GrinderRenderer.CRANK_MODEL));
        event.register(ModelResourceLocation.standalone(MixingBowlRenderer.CHILI_MODEL));
        event.register(ModelResourceLocation.standalone(MixingBowlRenderer.ONION_MODEL));
        event.register(ModelResourceLocation.standalone(MixingBowlRenderer.SALAD_MODEL));
        event.register(ModelResourceLocation.standalone(MixingBowlRenderer.MIXED_MODEL));
        event.register(ModelResourceLocation.standalone(MixingBowlRenderer.SPOON_ICON));
        event.register(ModelResourceLocation.standalone(StreetFoodCore.id("item/mixing_bowl_icon")));
    }

    private void bakedModels(ModelEvent.ModifyBakingResult event) {
        for (String tool : java.util.List.of("kitchen_knife", "metal_skewer", "loaded_skewer", "roasted_skewer", "oil_press")) {
            event.getModels().computeIfPresent(ModelResourceLocation.inventory(StreetFoodCore.id(tool)), (id, model) -> new GuiItemModel(model, () -> Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(StreetFoodCore.id("item/"+tool+"_icon")))));
        }

        ModelResourceLocation pan = ModelResourceLocation.inventory(StreetFoodCore.id("pan"));
        event.getModels().computeIfPresent(pan, (id, model) -> new GuiItemModel(model, () -> Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(StreetFoodCore.id("item/pan_icon")))));

        ModelResourceLocation stove = ModelResourceLocation.inventory(StreetFoodCore.id("stove"));
        event.getModels().computeIfPresent(stove, (id, model) -> new GuiItemModel(model, () ->
                Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(StreetFoodCore.id("item/stove_icon")))));

        ModelResourceLocation grinder = ModelResourceLocation.inventory(StreetFoodCore.id("grinder"));
        event.getModels().computeIfPresent(grinder, (id, model) -> new GuiItemModel(model, () ->
                Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(StreetFoodCore.id("item/grinder_icon")))));

        ModelResourceLocation bowl = ModelResourceLocation.inventory(StreetFoodCore.id("mixing_bowl"));
        event.getModels().computeIfPresent(bowl, (id, model) -> new GuiItemModel(model, () ->
                Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(StreetFoodCore.id("item/mixing_bowl_icon")))));

        ModelResourceLocation spoon = ModelResourceLocation.inventory(StreetFoodCore.id("wooden_spoon"));
        event.getModels().computeIfPresent(spoon, (id, model) -> new GuiItemModel(model, () ->
                Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(MixingBowlRenderer.SPOON_ICON))));
    }

    private void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModContent.VERTICAL_ROASTER_ENTITY.get(),context->new com.streetfood.core.client.RoasterRenderer(context,id->Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(id))));
        event.registerBlockEntityRenderer(ModContent.PAN_ENTITY.get(), context -> new PanRenderer(context, id -> Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(id))));
        event.registerBlockEntityRenderer(ModContent.GRILL_ENTITY.get(), GrillRenderer::new);
        event.registerBlockEntityRenderer(ModContent.GRINDER_ENTITY.get(), context ->
                new GrinderRenderer(context, id -> Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(id))));
        event.registerBlockEntityRenderer(ModContent.MIXING_BOWL_ENTITY.get(), context ->
                new MixingBowlRenderer(context, id -> Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(id))));
    }

    @SuppressWarnings("deprecation") // 1.21.1 adapter; shared models stay vanilla-compatible.
    private void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModContent.PAN.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.GRILL.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.STOVE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.CHILI_RISTRA.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.CHILI_CROP.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.ONION_CROP.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.WILD_CHILI.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.WILD_ONION.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.LIME_SAPLING.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.HIBISCUS_CROP.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.WILD_HIBISCUS.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.RICE_CROP.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.RICE_CROP_UPPER.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.CORN_CROP.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.PINEAPPLE_CROP.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.GARLIC_CROP.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.CILANTRO_CROP.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.WILD_CORN.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.WILD_PINEAPPLE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.WILD_GARLIC.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModContent.WILD_CILANTRO.get(), RenderType.cutout());
        });
    }
}
