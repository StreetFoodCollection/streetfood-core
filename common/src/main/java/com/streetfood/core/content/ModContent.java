package com.streetfood.core.content;

import com.streetfood.core.StreetFoodCore;
import com.streetfood.core.fireworks.RegionalFireworkData;
import com.streetfood.core.fireworks.RegionalFireworkStarRecipe;
import com.streetfood.core.recipe.MixingRecipe;
import com.streetfood.core.recipe.CookingRecipe;
import com.streetfood.core.recipe.SaltSmeltingRecipe;
import com.streetfood.core.recipe.FryingRecipe;
import com.streetfood.core.recipe.GrillingRecipe;
import com.streetfood.core.recipe.GrindingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.RecipeSerializer;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Content definitions are shared; only the registry lifecycle belongs to a loader. */
public final class ModContent {
    public static Supplier<RecipeSerializer<RegionalFireworkStarRecipe>> REGIONAL_FIREWORK_STAR;
    public static Supplier<DataComponentType<RegionalFireworkData>> REGIONAL_FIREWORK;
    public static Supplier<net.minecraft.core.component.DataComponentType<com.streetfood.core.roasting.SkewerBatch>> SKEWER_BATCH;
    public static Supplier<Item> LOADED_SKEWER,ROASTED_SKEWER;
    public static Supplier<RecipeType<com.streetfood.core.recipe.RoastingRecipe>> ROASTING_TYPE;
    public static Supplier<RecipeSerializer<com.streetfood.core.recipe.RoastingRecipe>> ROASTING_SERIALIZER;
    public static Supplier<RecipeSerializer<com.streetfood.core.recipe.LoadSkewerRecipe>> LOAD_SKEWER_SERIALIZER;
    public static Supplier<Block> VERTICAL_ROASTER;
    public static Supplier<Item> VERTICAL_ROASTER_ITEM;
    public static Supplier<BlockEntityType<VerticalRoasterBlockEntity>> VERTICAL_ROASTER_ENTITY;
    public static Supplier<Item> KITCHEN_KNIFE, METAL_SKEWER;
    public static Supplier<Block> PAN;
    public static Supplier<Block> COOKING_POT;
    public static Supplier<Item> COOKING_POT_ITEM;
    public static Supplier<BlockEntityType<CookingPotBlockEntity>> COOKING_POT_ENTITY;
    public static Supplier<net.minecraft.world.inventory.MenuType<CookingPotMenu>> COOKING_POT_MENU;
    public static Supplier<RecipeType<CookingRecipe>> COOKING_TYPE;
    public static Supplier<RecipeSerializer<CookingRecipe>> COOKING_SERIALIZER;
    public static Supplier<Block> CHILI_RISTRA;
    public static Supplier<Item> CHILI_RISTRA_ITEM;
    public static Supplier<Block> GRILL;
    public static Supplier<Item> GRILL_ITEM;
    public static Supplier<BlockEntityType<GrillBlockEntity>> GRILL_ENTITY;
    public static Supplier<RecipeType<GrillingRecipe>> GRILLING_TYPE;
    public static Supplier<RecipeSerializer<GrillingRecipe>> GRILLING_SERIALIZER;
    public static Supplier<Item> PAN_ITEM, CORN_TORTILLA, WHEAT_TORTILLA;
    public static Supplier<BlockEntityType<PanBlockEntity>> PAN_ENTITY;
    public static Supplier<RecipeType<FryingRecipe>> FRYING_TYPE;
    public static Supplier<RecipeSerializer<FryingRecipe>> FRYING_SERIALIZER;
    public static Supplier<Block> STOVE;
    public static Supplier<Item> STOVE_ITEM;
    public static Supplier<BlockEntityType<StoveBlockEntity>> STOVE_ENTITY;
    public static Supplier<Block> GRINDER;
    public static Supplier<Item> GRINDER_ITEM, COOKED_CORN, CORN_HUSK, CORN_FLOUR, WHEAT_FLOUR, CORN_DOUGH, WHEAT_DOUGH;
    public static Supplier<BlockEntityType<GrinderBlockEntity>> GRINDER_ENTITY;
    public static Supplier<RecipeType<GrindingRecipe>> GRINDING_TYPE;
    public static Supplier<RecipeSerializer<GrindingRecipe>> GRINDING_SERIALIZER;
    public static Supplier<Block> HIBISCUS_CROP, WILD_HIBISCUS;
    public static Supplier<Item> HIBISCUS, HIBISCUS_SEEDS;
    public static Supplier<Item> RICE, CINNAMON_BARK;
    public static Supplier<Block> RICE_CROP, RICE_CROP_UPPER;
    public static Supplier<Block> CORN_CROP, WILD_CORN;
    public static Supplier<Item> CORN, WILD_CORN_ITEM;
    public static Supplier<Item> CORN_SEEDS;
    public static Supplier<Block> PINEAPPLE_CROP, WILD_PINEAPPLE;
    public static Supplier<Item> PINEAPPLE, WILD_PINEAPPLE_ITEM;
    public static Supplier<Item> PINEAPPLE_SEEDLING;
    public static Supplier<Block> OIL_PRESS;
    public static Supplier<net.minecraft.world.inventory.MenuType<OilPressMenu>> OIL_PRESS_MENU;
    public static Supplier<net.minecraft.world.inventory.MenuType<MixingBowlMenu>> MIXING_BOWL_MENU;
    public static Supplier<BlockEntityType<OilPressBlockEntity>> OIL_PRESS_ENTITY;
    public static Supplier<Item> OIL_PRESS_ITEM, SUNFLOWER_OIL_BOTTLE, SUNFLOWER_OIL_BUCKET;
    public static Supplier<Block> LEMON_LEAVES;
    public static Supplier<Item> LEMON, LEMON_LEAVES_ITEM;
    public static Supplier<Block> LIME_SAPLING, LIME_LOG, LIME_LEAVES;
    public static Supplier<Item> LIME, LIME_SAPLING_ITEM, LIME_LOG_ITEM, LIME_LEAVES_ITEM;
    public static Supplier<Block> GARLIC_CROP, WILD_GARLIC;
    public static Supplier<Item> GARLIC, WILD_GARLIC_ITEM;
    public static Supplier<Block> CILANTRO_CROP, WILD_CILANTRO;
    public static Supplier<Item> CILANTRO, WILD_CILANTRO_ITEM;
    public static Supplier<Item> CILANTRO_SEEDS;
    public static Supplier<Block> WILD_CHILI;
    public static Supplier<Block> WILD_ONION;
    public static Supplier<Item> WILD_CHILI_ITEM;
    public static Supplier<Item> WILD_ONION_ITEM;
    public static Supplier<Block> CHILI_CROP;
    public static Supplier<Block> ONION_CROP;
    public static Supplier<Item> WOODEN_SPOON;
    public static Supplier<Item> VEGETABLE_SALAD, MAYONNAISE, SOUR_CREAM, FRESH_CHEESE;
    public static Supplier<Item> SALT, MELTING_CHEESE;
    public static Supplier<RecipeSerializer<SaltSmeltingRecipe>> SALT_SMELTING_SERIALIZER;
    public static Supplier<RecipeType<MixingRecipe>> MIXING_TYPE;
    public static Supplier<RecipeSerializer<MixingRecipe>> MIXING_SERIALIZER;
    public static Supplier<Item> CHILI;
    public static Supplier<Item> CHILI_SEEDS;
    public static Supplier<Item> ONION;
    public static Supplier<Item> ONION_SEEDS;
    public static Supplier<Block> MIXING_BOWL;
    public static Supplier<Item> MIXING_BOWL_ITEM;
    public static Supplier<BlockEntityType<MixingBowlBlockEntity>> MIXING_BOWL_ENTITY;

    private ModContent() {
    }

    public static void register(Registrar registry) {
        WILD_CHILI = registry.block("wild_chili", () -> new WildCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)));
        WILD_ONION = registry.block("wild_onion", () -> new WildCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)));
        WILD_CHILI_ITEM = registry.item("wild_chili", () -> new BlockItem(WILD_CHILI.get(), new Item.Properties()));
        WILD_ONION_ITEM = registry.item("wild_onion", () -> new BlockItem(WILD_ONION.get(), new Item.Properties()));
        CHILI_CROP = registry.block("chili_crop", () -> new ChiliCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
        ONION_CROP = registry.block("onion_crop", () -> new OnionCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
        CHILI_RISTRA = registry.block("chili_ristra", () -> new ChiliRistraBlock(BlockBehaviour.Properties.of()
            .strength(0.2F).sound(SoundType.WOOL).noCollission().pushReaction(PushReaction.DESTROY)));
        CHILI_RISTRA_ITEM = registry.item("chili_ristra", () -> new BlockItem(CHILI_RISTRA.get(), new Item.Properties()));
        CHILI = registry.item("chili", () -> new Item(foodProperties()));
        ONION = registry.item("onion", () -> new Item(foodProperties()));
        CHILI_SEEDS = registry.item("chili_seeds", () -> new ItemNameBlockItem(CHILI_CROP.get(), new Item.Properties()));
        ONION_SEEDS = registry.item("onion_seeds", () -> new ItemNameBlockItem(ONION_CROP.get(), new Item.Properties()));
        MIXING_BOWL = registry.block("mixing_bowl", () -> new MixingBowlBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD).strength(1.0F, 2.5F).sound(SoundType.WOOD)
                .noOcclusion().pushReaction(PushReaction.DESTROY)));
        MIXING_BOWL_ITEM = registry.item("mixing_bowl", () -> new BlockItem(MIXING_BOWL.get(), new Item.Properties()));
        MIXING_BOWL_ENTITY = registry.blockEntity("mixing_bowl", MixingBowlBlockEntity::new, MIXING_BOWL);
        WOODEN_SPOON = registry.item("wooden_spoon", () -> new WoodenSpoonItem(new Item.Properties().stacksTo(1)));
        MAYONNAISE = registry.item("mayonnaise", () -> new Item(new Item.Properties()));
        SOUR_CREAM = registry.item("sour_cream", () -> new Item(new Item.Properties()));
        SALT = registry.item("salt", () -> new Item(new Item.Properties()));
        MELTING_CHEESE = registry.item("melting_cheese", () -> new Item(new Item.Properties()));
        SALT_SMELTING_SERIALIZER = registry.recipeSerializer("salt_smelting", SaltSmeltingRecipe.Serializer::new);
        FRESH_CHEESE = registry.item("fresh_cheese", () -> new Item(new Item.Properties()));
        VEGETABLE_SALAD = registry.item("vegetable_salad", () -> new Item(new Item.Properties().food(
                new FoodProperties.Builder().nutrition(4).saturationModifier(0.3F).build())));
        MIXING_TYPE = registry.recipeType("mixing", () -> new RecipeType<MixingRecipe>() {
            @Override public String toString() { return "streetfood_core:mixing"; }
        });
        MIXING_SERIALIZER = registry.recipeSerializer("mixing", MixingRecipe.Serializer::new);
        HIBISCUS_CROP = registry.block("hibiscus", () -> new HibiscusCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
        WILD_HIBISCUS = registry.block("wild_hibiscus", () -> new WildCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)));
        HIBISCUS = registry.item("hibiscus", () -> new Item(new Item.Properties()));
        HIBISCUS_SEEDS = registry.item("hibiscus_seeds", () -> new ItemNameBlockItem(HIBISCUS_CROP.get(), new Item.Properties()));

        RICE_CROP = registry.block("rice_crop", () -> new RiceCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
        RICE_CROP_UPPER = registry.block("rice_crop_upper", () -> new RiceCropUpperBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
        RICE = registry.item("rice", () -> new RiceItem(RICE_CROP.get(), new Item.Properties()));
        CINNAMON_BARK = registry.item("cinnamon_bark", () -> new Item(new Item.Properties()));
        CORN_CROP = registry.block("corn_crop", () -> new CornCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
        WILD_CORN = registry.block("wild_corn", () -> new TallWildCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LARGE_FERN)));
        WILD_CORN_ITEM = registry.item("wild_corn", () -> new BlockItem(WILD_CORN.get(), new Item.Properties()));
        CORN = registry.item("corn", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).build())));
        CORN_SEEDS = registry.item("corn_seeds", () -> new ItemNameBlockItem(CORN_CROP.get(), new Item.Properties()));
        PINEAPPLE_CROP = registry.block("pineapple_crop", () -> new PineappleCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
        WILD_PINEAPPLE = registry.block("wild_pineapple", () -> new WildCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)));
        WILD_PINEAPPLE_ITEM = registry.item("wild_pineapple", () -> new BlockItem(WILD_PINEAPPLE.get(), new Item.Properties()));
        PINEAPPLE = registry.item("pineapple", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.3F).build())));
        PINEAPPLE_SEEDLING = registry.item("pineapple_seedling", () -> new ItemNameBlockItem(PINEAPPLE_CROP.get(), new Item.Properties()));
        GARLIC_CROP = registry.block("garlic_crop", () -> new GarlicCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
        WILD_GARLIC = registry.block("wild_garlic", () -> new WildCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)));
        WILD_GARLIC_ITEM = registry.item("wild_garlic", () -> new BlockItem(WILD_GARLIC.get(), new Item.Properties()));
        GARLIC = registry.item("garlic", () -> new ItemNameBlockItem(GARLIC_CROP.get(), new Item.Properties().food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.25F).build())));
        CILANTRO_CROP = registry.block("cilantro_crop", () -> new CilantroCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
        WILD_CILANTRO = registry.block("wild_cilantro", () -> new WildCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)));
        WILD_CILANTRO_ITEM = registry.item("wild_cilantro", () -> new BlockItem(WILD_CILANTRO.get(), new Item.Properties()));
        CILANTRO = registry.item("cilantro", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.25F).build())));
        CILANTRO_SEEDS = registry.item("cilantro_seeds", () -> new ItemNameBlockItem(CILANTRO_CROP.get(), new Item.Properties()));
        OIL_PRESS = registry.block("oil_press", () -> new OilPressBlock(BlockBehaviour.Properties.of()
                .strength(3.0F).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.BLOCK)));
        MIXING_BOWL_MENU = registry.mixingBowlMenu();
        OIL_PRESS_MENU = registry.oilPressMenu();
        OIL_PRESS_ENTITY = registry.blockEntity("oil_press", OilPressBlockEntity::new, OIL_PRESS);
        OIL_PRESS_ITEM = registry.item("oil_press", () -> new OilPressItem(OIL_PRESS.get(), new Item.Properties().stacksTo(1)));
        SUNFLOWER_OIL_BOTTLE = registry.item("sunflower_oil_bottle",
                () -> new Item(new Item.Properties().stacksTo(16).craftRemainder(net.minecraft.world.item.Items.GLASS_BOTTLE)));
        SUNFLOWER_OIL_BUCKET = registry.item("sunflower_oil_bucket",
                () -> new Item(new Item.Properties().stacksTo(1).craftRemainder(net.minecraft.world.item.Items.BUCKET)));
        LIME = registry.item("lime", () -> new CitrusItem(foodProperties(), () -> LIME_LEAVES.get()));
        LEMON = registry.item("lemon", () -> new CitrusItem(foodProperties(), () -> LEMON_LEAVES.get()));
        LIME_SAPLING = registry.block("lime_sapling", () -> new FruitSaplingBlock(TreeGrower.OAK,
                BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING)));
        LIME_LOG = registry.block("lime_log", () -> new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG)));
        LIME_LEAVES = registry.block("lime_leaves", () -> new FruitLeavesBlock(LIME, FruitGrowthSettings.DEFAULT,
                BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)));
        LEMON_LEAVES = registry.block("lemon_leaves", () -> new FruitLeavesBlock(LEMON, FruitGrowthSettings.DEFAULT,
                BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)));
        LEMON_LEAVES_ITEM = registry.item("lemon_leaves", () -> new BlockItem(LEMON_LEAVES.get(), new Item.Properties()));
        LIME_SAPLING_ITEM = registry.item("lime_sapling", () -> new BlockItem(LIME_SAPLING.get(), new Item.Properties()));
        LIME_LOG_ITEM = registry.item("lime_log", () -> new BlockItem(LIME_LOG.get(), new Item.Properties()));
        LIME_LEAVES_ITEM = registry.item("lime_leaves", () -> new BlockItem(LIME_LEAVES.get(), new Item.Properties()));
        REGIONAL_FIREWORK_STAR = registry.recipeSerializer("regional_firework_star", RegionalFireworkStarRecipe.Serializer::new);
        REGIONAL_FIREWORK = registry.component("regional_firework", () -> DataComponentType
                .<RegionalFireworkData>builder().persistent(RegionalFireworkData.CODEC)
                .networkSynchronized(RegionalFireworkData.STREAM).build());
        SKEWER_BATCH=registry.component("skewer_batch",()->net.minecraft.core.component.DataComponentType.<com.streetfood.core.roasting.SkewerBatch>builder().persistent(com.streetfood.core.roasting.SkewerBatch.CODEC).networkSynchronized(com.streetfood.core.roasting.SkewerBatch.STREAM).build());
        LOADED_SKEWER=registry.item("loaded_skewer",()->new Item(new Item.Properties().stacksTo(1)));
        ROASTED_SKEWER=registry.item("roasted_skewer",()->new Item(new Item.Properties().stacksTo(1)));
        ROASTING_TYPE=registry.recipeType("roasting",()->new RecipeType<com.streetfood.core.recipe.RoastingRecipe>(){public String toString(){return "streetfood_core:roasting";}});
        ROASTING_SERIALIZER=registry.recipeSerializer("roasting",com.streetfood.core.recipe.RoastingRecipe.Serializer::new);
        LOAD_SKEWER_SERIALIZER=registry.recipeSerializer("load_skewer",()->new net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer<>(com.streetfood.core.recipe.LoadSkewerRecipe::new));
        VERTICAL_ROASTER = registry.block("vertical_roaster", () -> new VerticalRoasterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .strength(3.5F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK)));
        VERTICAL_ROASTER_ITEM = registry.item("vertical_roaster", () -> new VerticalRoasterItem(VERTICAL_ROASTER.get(),new Item.Properties()));
        VERTICAL_ROASTER_ENTITY = registry.blockEntity("vertical_roaster",VerticalRoasterBlockEntity::new,VERTICAL_ROASTER);
        KITCHEN_KNIFE = registry.item("kitchen_knife", KitchenKnifeItem::new);
        METAL_SKEWER = registry.item("metal_skewer", () -> new Item(new Item.Properties().stacksTo(16)));
        PAN = registry.block("pan", () -> new PanBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2F).sound(SoundType.METAL).noOcclusion()));
        PAN_ITEM = registry.item("pan", () -> new BlockItem(PAN.get(), new Item.Properties()));
        PAN_ENTITY = registry.blockEntity("pan", PanBlockEntity::new, PAN);
        CORN_TORTILLA = registry.item("corn_tortilla", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(.3F).build())));
        WHEAT_TORTILLA = registry.item("wheat_tortilla", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(.3F).build())));
        FRYING_TYPE = registry.recipeType("frying", () -> new RecipeType<FryingRecipe>() { @Override public String toString(){return "streetfood_core:frying";} });
        FRYING_SERIALIZER = registry.recipeSerializer("frying", FryingRecipe.Serializer::new);
        COOKING_POT = registry.block("cooking_pot", () -> new CookingPotBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(2F).sound(SoundType.METAL).noOcclusion()));
        COOKING_POT_ITEM = registry.item("cooking_pot", () -> new BlockItem(COOKING_POT.get(), new Item.Properties()));
        COOKING_POT_ENTITY = registry.blockEntity("cooking_pot", CookingPotBlockEntity::new, COOKING_POT);
        COOKING_POT_MENU = registry.cookingPotMenu();
        COOKING_TYPE = registry.recipeType("cooking", () -> new RecipeType<CookingRecipe>() {
            @Override public String toString() { return StreetFoodCore.id("cooking").toString(); }
        });
        COOKING_SERIALIZER = registry.recipeSerializer("cooking", CookingRecipe.Serializer::new);
        GRILL = registry.block("grill", () -> new GrillBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2F).sound(SoundType.METAL).noOcclusion()));
        GRILL_ITEM = registry.item("grill", () -> new BlockItem(GRILL.get(), new Item.Properties()));
        GRILL_ENTITY = registry.blockEntity("grill", GrillBlockEntity::new, GRILL);
        GRILLING_TYPE = registry.recipeType("grilling", () -> new RecipeType<GrillingRecipe>() {
            @Override public String toString() { return "streetfood_core:grilling"; }
        });
        GRILLING_SERIALIZER = registry.recipeSerializer("grilling", GrillingRecipe.Serializer::new);
        STOVE = registry.block("stove", () -> new StoveBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .strength(3.5F).sound(SoundType.METAL).noOcclusion().lightLevel(state -> state.getValue(StoveBlock.LIT) ? 10 : 0)));
        STOVE_ITEM = registry.item("stove", () -> new BlockItem(STOVE.get(), new Item.Properties()));
        STOVE_ENTITY = registry.blockEntity("stove", StoveBlockEntity::new, STOVE);
        GRINDER = registry.block("grinder", () -> new GrinderBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion()));
        GRINDER_ITEM = registry.item("grinder", () -> new BlockItem(GRINDER.get(), new Item.Properties()));
        CORN_FLOUR = registry.item("corn_flour", () -> new Item(new Item.Properties()));
        WHEAT_FLOUR = registry.item("wheat_flour", () -> new Item(new Item.Properties()));
        COOKED_CORN = registry.item("cooked_corn", () -> new Item(new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F).build())));
        CORN_HUSK = registry.item("corn_husk", () -> new Item(new Item.Properties()));
        CORN_DOUGH = registry.item("corn_dough", () -> new Item(new Item.Properties()));
        WHEAT_DOUGH = registry.item("wheat_dough", () -> new Item(new Item.Properties()));
        GRINDER_ENTITY = registry.blockEntity("grinder", GrinderBlockEntity::new, GRINDER);
        GRINDING_TYPE = registry.recipeType("grinding", () -> new RecipeType<GrindingRecipe>() {
            @Override public String toString() { return "streetfood_core:grinding"; }
        });
        GRINDING_SERIALIZER = registry.recipeSerializer("grinding", GrindingRecipe.Serializer::new);
        registry.creativeTab("main", builder -> builder
                .title(Component.translatable("itemGroup.streetfood_core"))
                .icon(() -> new ItemStack(CHILI.get()))
                .displayItems((parameters, output) -> {
                    output.accept(CHILI.get());
                    output.accept(CHILI_RISTRA_ITEM.get());
                    output.accept(CHILI_SEEDS.get());
                    output.accept(ONION.get());
                    output.accept(ONION_SEEDS.get());
                    output.accept(WILD_CHILI_ITEM.get());
                    output.accept(WILD_ONION_ITEM.get());
                    output.accept(CORN.get());
                    output.accept(CORN_SEEDS.get());
                    output.accept(WILD_CORN_ITEM.get());
                    output.accept(PINEAPPLE.get());
                    output.accept(PINEAPPLE_SEEDLING.get());
                    output.accept(WILD_PINEAPPLE_ITEM.get());
                    output.accept(GARLIC.get());
                    output.accept(WILD_GARLIC_ITEM.get());
                    output.accept(CILANTRO.get());
                    output.accept(OIL_PRESS_ITEM.get());
                    output.accept(SUNFLOWER_OIL_BOTTLE.get());
                    output.accept(SUNFLOWER_OIL_BUCKET.get());
                    output.accept(LIME.get());
                    output.accept(LEMON.get());
                    output.accept(CILANTRO_SEEDS.get());
                    output.accept(WILD_CILANTRO_ITEM.get());
                    output.accept(MIXING_BOWL_ITEM.get());
                    output.accept(WOODEN_SPOON.get());
                    output.accept(VEGETABLE_SALAD.get());
                    output.accept(MAYONNAISE.get());
                    output.accept(SOUR_CREAM.get());
                    output.accept(FRESH_CHEESE.get());
                    output.accept(SALT.get());
                    output.accept(MELTING_CHEESE.get());
                    output.accept(GRINDER_ITEM.get());
                    output.accept(STOVE_ITEM.get());
                    output.accept(PAN_ITEM.get());
                    output.accept(GRILL_ITEM.get());
                    output.accept(COOKING_POT_ITEM.get());
                    output.accept(VERTICAL_ROASTER_ITEM.get());
                    output.accept(LOADED_SKEWER.get());output.accept(ROASTED_SKEWER.get());
                    output.accept(KITCHEN_KNIFE.get());
                    output.accept(METAL_SKEWER.get());
                    output.accept(CORN_TORTILLA.get());
                    output.accept(WHEAT_TORTILLA.get());
                    output.accept(CORN_FLOUR.get());
                    output.accept(WHEAT_FLOUR.get());
                    output.accept(CORN_DOUGH.get());
                    output.accept(HIBISCUS.get());
                    output.accept(HIBISCUS_SEEDS.get());
                    output.accept(RICE.get());
                    output.accept(CINNAMON_BARK.get());
                    output.accept(CORN_HUSK.get());
                    output.accept(COOKED_CORN.get());
                    output.accept(WHEAT_DOUGH.get());
                }).build());
    }

    private static Item.Properties foodProperties() {
        return new Item.Properties().food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.25F).build());
    }

    /** The registry operations used by this content, not a general platform API. */
    public interface Registrar {
        Supplier<net.minecraft.world.inventory.MenuType<OilPressMenu>> oilPressMenu();
        Supplier<net.minecraft.world.inventory.MenuType<MixingBowlMenu>> mixingBowlMenu();
        Supplier<net.minecraft.world.inventory.MenuType<CookingPotMenu>> cookingPotMenu();
        Supplier<Block> block(String name, Supplier<Block> factory);
        Supplier<Item> item(String name, Supplier<Item> factory);
        <T extends BlockEntity> Supplier<BlockEntityType<T>> blockEntity(
                String name, BiFunction<BlockPos, BlockState, T> factory, Supplier<Block> block);
        <T extends Recipe<?>> Supplier<RecipeType<T>> recipeType(String name, Supplier<RecipeType<T>> factory);
        <T extends Recipe<?>> Supplier<RecipeSerializer<T>> recipeSerializer(String name, Supplier<RecipeSerializer<T>> factory);
        <T> Supplier<net.minecraft.core.component.DataComponentType<T>> component(String name,Supplier<net.minecraft.core.component.DataComponentType<T>> factory);
        void creativeTab(String name, Function<CreativeModeTab.Builder, CreativeModeTab> factory);
    }
}
