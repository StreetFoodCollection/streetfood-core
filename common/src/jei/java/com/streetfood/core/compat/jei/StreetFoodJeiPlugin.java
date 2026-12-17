package com.streetfood.core.compat.jei;

import com.streetfood.core.StreetFoodCore;
import com.streetfood.core.content.ModContent;
import com.streetfood.core.content.OilPressVessel;
import com.streetfood.core.fireworks.RegionalFireworkStarRecipe;
import com.streetfood.core.recipe.LoadSkewerRecipe;
import com.streetfood.core.recipe.SaltSmeltingRecipe;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.category.extensions.IRecipeCategoryDecorator;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.streetfood.core.compat.jei.DeviceRecipe.label;
import static com.streetfood.core.compat.jei.DeviceRecipe.project;

public class StreetFoodJeiPlugin implements IModPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger(StreetFoodJeiPlugin.class);

    private enum Device {
        MIXING("mixing", () -> ModContent.MIXING_BOWL_ITEM.get()),
        GRINDING("grinding", () -> ModContent.GRINDER_ITEM.get()),
        OIL_PRESSING("oil_pressing", () -> ModContent.OIL_PRESS_ITEM.get()),
        FRYING("frying", () -> ModContent.PAN_ITEM.get()),
        GRILLING("grilling", () -> ModContent.GRILL_ITEM.get()),
        ROASTING("roasting", () -> ModContent.VERTICAL_ROASTER_ITEM.get()),
        COOKING("cooking", () -> ModContent.COOKING_POT_ITEM.get());

        private final RecipeType<DeviceRecipe> type;
        private final Supplier<Item> item;

        Device(String id, Supplier<Item> item) {
            this.type = RecipeType.create(StreetFoodCore.MOD_ID, id, DeviceRecipe.class);
            this.item = item;
        }
    }

    @Override
    public ResourceLocation getPluginUid() {
        return StreetFoodCore.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        for (var device : Device.values()) {
            registration.addRecipeCategories(new DeviceCategory(device.type, new ItemStack(device.item.get()),
                gui, device == Device.ROASTING));
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (var device : Device.values()) {
            registration.addRecipeCatalyst(new ItemStack(device.item.get()), device.type);
        }
        registration.addRecipeCatalyst(new ItemStack(ModContent.STOVE_ITEM.get()),
            Device.FRYING.type, Device.GRILLING.type, Device.COOKING.type);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        // JEI invokes this again when it rebuilds its runtime after recipe sync.
        var manager = level.getRecipeManager();
        var registries = level.registryAccess();
        registerRegionalFireworks(registration, manager.getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING));
        register(registration, Device.MIXING, project(manager, ModContent.MIXING_TYPE.get(),
            holder -> DeviceRecipe.mixing(holder.id(), holder.value())));
        register(registration, Device.GRINDING, project(manager, ModContent.GRINDING_TYPE.get(),
            holder -> DeviceRecipe.single(holder.id(), holder.value().getIngredients().getFirst(),
                holder.value().result(), DeviceRecipe.turns(holder.value().turns()))));
        register(registration, Device.OIL_PRESSING, Arrays.stream(OilPressVessel.values())
            .filter(vessel -> vessel != OilPressVessel.NONE)
            .map(vessel -> DeviceRecipe.oil(StreetFoodCore.id("oil_pressing/" + vessel.getSerializedName()), vessel)).toList());
        register(registration, Device.FRYING, project(manager, ModContent.FRYING_TYPE.get(),
            holder -> DeviceRecipe.single(holder.id(), holder.value().getIngredients().getFirst(),
                holder.value().getResultItem(registries), label("stove"), DeviceRecipe.time("heated_time", holder.value().duration()))));
        register(registration, Device.GRILLING, project(manager, ModContent.GRILLING_TYPE.get(),
            holder -> DeviceRecipe.single(holder.id(), holder.value().getIngredients().getFirst(),
                holder.value().getResultItem(registries), label("stove"), DeviceRecipe.time("heated_time", holder.value().duration()),
                label("quadrants"))));
        var roasting = manager.getAllRecipesFor(ModContent.ROASTING_TYPE.get());
        boolean hasLoadingRecipe = manager.getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING)
            .stream().anyMatch(holder -> holder.value() instanceof LoadSkewerRecipe);
        register(registration, Device.ROASTING, roasting.stream()
            .map(holder -> DeviceRecipe.roasting(holder, roasting, hasLoadingRecipe)).toList());
        register(registration, Device.COOKING, project(manager, ModContent.COOKING_TYPE.get(),
            holder -> DeviceRecipe.cooking(holder.id(), holder.value())));
    }

    private static void registerRegionalFireworks(IRecipeRegistration registration,
            List<RecipeHolder<CraftingRecipe>> crafting) {
        var displays = new ArrayList<RecipeHolder<CraftingRecipe>>();
        for (var holder : crafting) {
            if (!(holder.value() instanceof RegionalFireworkStarRecipe recipe)) {
                continue;
            }
            for (int modifiers = 0; modifiers < 4; modifiers++) {
                boolean trail = (modifiers & 1) != 0;
                boolean twinkle = (modifiers & 2) != 0;
                var output = recipe.star(trail, twinkle);
                if (output.isEmpty()) {
                    continue;
                }
                var ingredients = NonNullList.<Ingredient>create();
                ingredients.add(Ingredient.of(recipe.tokenItem()));
                ingredients.add(Ingredient.of(Items.GUNPOWDER));
                if (trail) {
                    ingredients.add(Ingredient.of(Items.DIAMOND));
                }
                if (twinkle) {
                    ingredients.add(Ingredient.of(Items.GLOWSTONE_DUST));
                }
                var display = new ShapelessRecipe("", CraftingBookCategory.MISC, output, ingredients);
                displays.add(new RecipeHolder<>(holder.id().withSuffix("/streetfood_display_" + modifiers), display));
            }
        }
        registration.addRecipes(RecipeTypes.CRAFTING, displays);
    }

    private static void register(IRecipeRegistration registration, Device device, List<DeviceRecipe> recipes) {
        registration.addRecipes(device.type, recipes);
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("JEI {} projected {} recipes: {}", device.type.getUid(), recipes.size(),
                recipes.stream().map(DeviceRecipe::id).sorted().toList());
        }
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        registration.addRecipeCategoryDecorator(RecipeTypes.SMELTING, new IRecipeCategoryDecorator<>() {
            @Override
            public void decorateTooltips(ITooltipBuilder tooltip, RecipeHolder<SmeltingRecipe> holder,
                    IRecipeCategory<RecipeHolder<SmeltingRecipe>> category, IRecipeSlotsView slots, double mouseX, double mouseY) {
                if (holder.id().equals(SaltSmeltingRecipe.ID) && holder.value() instanceof SaltSmeltingRecipe) {
                    tooltip.add(label("salt_remainder"));
                }
            }
        });
    }
}
