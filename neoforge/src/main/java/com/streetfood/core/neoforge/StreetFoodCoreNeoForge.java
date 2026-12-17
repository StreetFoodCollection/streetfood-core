package com.streetfood.core.neoforge;

import net.minecraft.world.inventory.MenuType;
import com.streetfood.core.content.OilPressMenu;
import com.streetfood.core.content.MixingBowlMenu;
import com.streetfood.core.content.CookingPotMenu;
import com.streetfood.core.StreetFoodCore;
import com.streetfood.core.content.ModContent;
import com.streetfood.core.content.CinnamonHarvest;
import com.streetfood.core.worldgen.CitrusFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.RecipeSerializer;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(StreetFoodCore.MOD_ID)
public final class StreetFoodCoreNeoForge {
    public StreetFoodCoreNeoForge(IEventBus bus) {
        bus.addListener((net.neoforged.fml.event.lifecycle.InterModEnqueueEvent event) -> {
            if (net.neoforged.fml.ModList.get().isLoaded("theoneprobe")) {
                net.neoforged.fml.InterModComms.sendTo("theoneprobe", "getTheOneProbe",
                    com.streetfood.core.neoforge.tooltip.ProbeMixingBowlPlugin::new);
            }
        });
        var components=DeferredRegister.create(Registries.DATA_COMPONENT_TYPE,StreetFoodCore.MOD_ID);
        var blocks = DeferredRegister.create(Registries.BLOCK, StreetFoodCore.MOD_ID);
        var items = DeferredRegister.create(Registries.ITEM, StreetFoodCore.MOD_ID);
        var entities = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, StreetFoodCore.MOD_ID);
        var recipeTypes = DeferredRegister.create(Registries.RECIPE_TYPE, StreetFoodCore.MOD_ID);
        var serializers = DeferredRegister.create(Registries.RECIPE_SERIALIZER, StreetFoodCore.MOD_ID);
        var menus = DeferredRegister.create(Registries.MENU, StreetFoodCore.MOD_ID);
        var tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, StreetFoodCore.MOD_ID);
        var foliagePlacers = DeferredRegister.create(Registries.FOLIAGE_PLACER_TYPE, StreetFoodCore.MOD_ID);
        CitrusFoliagePlacer.type = foliagePlacers.register("citrus_fruit", () -> new FoliagePlacerType<>(CitrusFoliagePlacer.CODEC));
        foliagePlacers.register(bus);
        StreetFoodCore.init(new ModContent.Registrar() {
            @Override public Supplier<MenuType<OilPressMenu>> oilPressMenu() {
                return menus.register("oil_press",
                    () -> new MenuType<>(OilPressMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
            }
            @Override public Supplier<MenuType<MixingBowlMenu>> mixingBowlMenu() {
                return menus.register("mixing_bowl",
                    () -> new MenuType<>(MixingBowlMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
            }
            @Override public Supplier<MenuType<CookingPotMenu>> cookingPotMenu() {
                return menus.register("cooking_pot",
                    () -> new MenuType<>(CookingPotMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
            }

            @Override public <T> Supplier<net.minecraft.core.component.DataComponentType<T>> component(String name,Supplier<net.minecraft.core.component.DataComponentType<T>> factory){return components.register(name,factory);}
            @Override
            public Supplier<Block> block(String name, Supplier<Block> factory) {
                return blocks.register(name, factory);
            }
            @Override
            public Supplier<Item> item(String name, Supplier<Item> factory) {
                return items.register(name, factory);
            }
            @Override
            public <T extends BlockEntity> Supplier<BlockEntityType<T>> blockEntity(
                    String name, BiFunction<BlockPos, BlockState, T> factory, Supplier<Block> block) {
                return entities.register(name, () -> BlockEntityType.Builder.of(factory::apply, block.get()).build(null));
            }
            @Override
            public <T extends Recipe<?>> Supplier<RecipeType<T>> recipeType(String name, Supplier<RecipeType<T>> factory) {
                return recipeTypes.register(name, factory);
            }
            @Override
            public <T extends Recipe<?>> Supplier<RecipeSerializer<T>> recipeSerializer(String name, Supplier<RecipeSerializer<T>> factory) {
                return serializers.register(name, factory);
            }
            @Override
            public void creativeTab(String name, Function<CreativeModeTab.Builder, CreativeModeTab> factory) {
                tabs.register(name, () -> factory.apply(CreativeModeTab.builder()));
            }
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) -> {
            var result = CinnamonHarvest.interact(event.getLevel(), event.getEntity(), event.getHand(), event.getHitVec());
            if (!result.consumesAction()) result = com.streetfood.core.content.VerticalRoasterBlock.interact(event.getLevel(),event.getEntity(),event.getHand(),event.getHitVec());
            if (!result.consumesAction()) result = com.streetfood.core.content.StoveBlock.shiftedInteraction(event.getLevel(),event.getEntity(),event.getHand(),event.getHitVec());
            if (!result.consumesAction()) result = com.streetfood.core.content.PanBlock.shiftedInteraction(event.getLevel(),event.getEntity(),event.getHand(),event.getHitVec());
            if (!result.consumesAction()) result = com.streetfood.core.content.MixingBowlBlock.shiftedInteraction(event.getLevel(),event.getEntity(),event.getHand(),event.getHitVec());
            if (result.consumesAction()) { event.setCancellationResult(result); event.setCanceled(true); }
        });
        com.streetfood.core.heat.StoveFuel.configure(stack -> stack.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING),
                net.minecraft.world.item.ItemStack::getCraftingRemainingItem);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel level) { com.streetfood.core.content.StoveBlockEntity.endServerTick(level); com.streetfood.core.content.PanBlockEntity.endServerTick(level); com.streetfood.core.content.VerticalRoasterBlockEntity.endServerTick(level); }
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel level) CinnamonHarvest.expire(level);
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.AnvilUpdateEvent event) -> {
            if (com.streetfood.core.content.KitchenKnifeItem.blocksAnvilEnchanting(event.getLeft(),event.getRight())) event.setCanceled(true);
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.ChunkEvent.Load event) -> {
            if(event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk)com.streetfood.core.content.VerticalRoasterBlock.loadedChunk(chunk);
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent event)->com.streetfood.core.recipe.LoadSkewerRecipe.bind(event.getServer()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event)->com.streetfood.core.recipe.LoadSkewerRecipe.unbind(event.getServer()));
        components.register(bus);
        blocks.register(bus);
        items.register(bus);
        tabs.register(bus);
        menus.register(bus);
        entities.register(bus);
        recipeTypes.register(bus);
        serializers.register(bus);
    }
}
