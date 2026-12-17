package com.streetfood.core.fabric;

import net.minecraft.world.inventory.MenuType;
import com.streetfood.core.content.OilPressMenu;
import com.streetfood.core.content.MixingBowlMenu;
import com.streetfood.core.content.CookingPotMenu;
import com.streetfood.core.StreetFoodCore;
import com.streetfood.core.content.ModContent;
import com.streetfood.core.content.CinnamonHarvest;
import com.streetfood.core.worldgen.CitrusFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import com.streetfood.core.worldgen.FruitTreeGeneration;
import com.streetfood.core.worldgen.WildCropGeneration;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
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
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class StreetFoodCoreFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        var citrusFoliage = Registry.register(BuiltInRegistries.FOLIAGE_PLACER_TYPE,
            StreetFoodCore.id("citrus_fruit"), new FoliagePlacerType<>(CitrusFoliagePlacer.CODEC));
        CitrusFoliagePlacer.type = () -> citrusFoliage;
        StreetFoodCore.init(new ModContent.Registrar() {
            @Override public Supplier<MenuType<OilPressMenu>> oilPressMenu() {
                var menu = Registry.register(BuiltInRegistries.MENU, StreetFoodCore.id("oil_press"),
                    new MenuType<OilPressMenu>(OilPressMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
                return () -> menu;
            }
            @Override public Supplier<MenuType<MixingBowlMenu>> mixingBowlMenu() {
                var menu = Registry.register(BuiltInRegistries.MENU, StreetFoodCore.id("mixing_bowl"),
                    new MenuType<MixingBowlMenu>(MixingBowlMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
                return () -> menu;
            }
            @Override public Supplier<MenuType<CookingPotMenu>> cookingPotMenu() {
                var menu = Registry.register(BuiltInRegistries.MENU, StreetFoodCore.id("cooking_pot"),
                    new MenuType<CookingPotMenu>(CookingPotMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
                return () -> menu;
            }

            @Override public <T> Supplier<net.minecraft.core.component.DataComponentType<T>> component(String name,Supplier<net.minecraft.core.component.DataComponentType<T>> factory){var type=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,StreetFoodCore.id(name),factory.get());return ()->type;}
            @Override
            public Supplier<Block> block(String name, Supplier<Block> factory) {
                Block block = Registry.register(BuiltInRegistries.BLOCK, StreetFoodCore.id(name), factory.get());
                return () -> block;
            }
            @Override
            public Supplier<Item> item(String name, Supplier<Item> factory) {
                Item item = Registry.register(BuiltInRegistries.ITEM, StreetFoodCore.id(name), factory.get());
                return () -> item;
            }
            @Override
            public <T extends BlockEntity> Supplier<BlockEntityType<T>> blockEntity(
                    String name, BiFunction<BlockPos, BlockState, T> factory, Supplier<Block> block) {
                BlockEntityType<T> type = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, StreetFoodCore.id(name),
                        FabricBlockEntityTypeBuilder.create(factory::apply, block.get()).build());
                return () -> type;
            }
            @Override
            public <T extends Recipe<?>> Supplier<RecipeType<T>> recipeType(String name, Supplier<RecipeType<T>> factory) {
                RecipeType<T> type = Registry.register(BuiltInRegistries.RECIPE_TYPE, StreetFoodCore.id(name), factory.get());
                return () -> type;
            }
            @Override
            public <T extends Recipe<?>> Supplier<RecipeSerializer<T>> recipeSerializer(String name, Supplier<RecipeSerializer<T>> factory) {
                RecipeSerializer<T> serializer = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, StreetFoodCore.id(name), factory.get());
                return () -> serializer;
            }
            @Override
            public void creativeTab(String name, Function<CreativeModeTab.Builder, CreativeModeTab> factory) {
                Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, StreetFoodCore.id(name), factory.apply(FabricItemGroup.builder()));
            }
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(com.streetfood.core.recipe.LoadSkewerRecipe::bind);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server->com.streetfood.core.recipe.LoadSkewerRecipe.unbind(server));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.CHUNK_LOAD.register((world,chunk) -> com.streetfood.core.content.VerticalRoasterBlock.loadedChunk(chunk));
        com.streetfood.core.heat.StoveFuel.configure(stack -> {
            Integer ticks = net.fabricmc.fabric.api.registry.FuelRegistry.INSTANCE.get(stack.getItem());
            return ticks == null ? 0 : ticks;
        }, stack -> ((net.fabricmc.fabric.api.item.v1.FabricItemStack)(Object)stack).getRecipeRemainder());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_WORLD_TICK.register(level -> { com.streetfood.core.content.StoveBlockEntity.endServerTick(level); com.streetfood.core.content.PanBlockEntity.endServerTick(level); com.streetfood.core.content.VerticalRoasterBlockEntity.endServerTick(level); });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_WORLD_TICK.register(CinnamonHarvest::expire);
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            var cinnamon = CinnamonHarvest.interact(level, player, hand, hit);
            if (cinnamon.consumesAction()) return cinnamon;
            var roast=com.streetfood.core.content.VerticalRoasterBlock.interact(level,player,hand,hit);if(roast.consumesAction())return roast;
            var result = com.streetfood.core.content.StoveBlock.shiftedInteraction(level,player,hand,hit);
            if (!result.consumesAction()) result = com.streetfood.core.content.PanBlock.shiftedInteraction(level,player,hand,hit);
            return result.consumesAction() ? result : com.streetfood.core.content.MixingBowlBlock.shiftedInteraction(level,player,hand,hit);
        });
        net.fabricmc.fabric.api.item.v1.EnchantmentEvents.ALLOW_ENCHANTING.register((enchantment, target, context) ->
                target.getItem() instanceof com.streetfood.core.content.KitchenKnifeItem ? net.fabricmc.fabric.api.util.TriState.FALSE : net.fabricmc.fabric.api.util.TriState.DEFAULT);
        BiomeModifications.addFeature(BiomeSelectors.tag(WildCropGeneration.RICE_BIOMES),
                WildCropGeneration.STEP, WildCropGeneration.RICE_PATCH);
        for (var placement : FruitTreeGeneration.PLACEMENTS) {
            BiomeModifications.addFeature(BiomeSelectors.tag(placement.biomes()),
                WildCropGeneration.STEP, placement.feature());
        }
        for (var distribution : WildCropGeneration.DISTRIBUTIONS) {
            var primary = BiomeSelectors.tag(distribution.primary());
            var secondary = BiomeSelectors.tag(distribution.secondary()).and(primary.negate());
            BiomeModifications.addFeature(primary,
                    WildCropGeneration.STEP, distribution.primaryFeature());
            BiomeModifications.addFeature(secondary,
                    WildCropGeneration.STEP, distribution.secondaryFeature());
        }
    }
}
