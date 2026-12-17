package com.streetfood.core.compat.jei;

import java.util.ArrayList;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import static com.streetfood.core.compat.jei.DeviceRecipe.label;
import static mezz.jei.api.recipe.RecipeIngredientRole.CATALYST;
import static mezz.jei.api.recipe.RecipeIngredientRole.INPUT;
import static mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;

final class DeviceCategory implements IRecipeCategory<DeviceRecipe> {
    private static final int HEADER_HEIGHT = 11;
    private final RecipeType<DeviceRecipe> type;
    private final Component title;
    private final IDrawable icon;
    private final IDrawable arrow;
    private final boolean roasting;

    DeviceCategory(RecipeType<DeviceRecipe> type, ItemStack device, IGuiHelper gui, boolean roasting) {
        this.type = type;
        this.title = device.getHoverName();
        this.icon = gui.createDrawableItemStack(device);
        this.arrow = gui.getRecipeArrowFilled();
        this.roasting = roasting;
    }

    @Override public RecipeType<DeviceRecipe> getRecipeType() { return type; }
    @Override public Component getTitle() { return title; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return 166; }
    @Override public int getHeight() { return (roasting ? 126 : 112) + HEADER_HEIGHT; }
    @Override public ResourceLocation getRegistryName(DeviceRecipe recipe) { return recipe.id(); }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, DeviceRecipe recipe, IFocusGroup focuses) {
        var linked = new ArrayList<IRecipeSlotBuilder>();
        var inputs = recipe.inputs();
        int columns = roasting ? 3 : 6;
        for (int i = 0; i < inputs.size(); i++) {
            var input = slot(builder, INPUT, inputs.get(i), 1 + i % columns * 18, 1 + i / columns * 18);
            if (roasting && i > 0) linked.add(input);
        }

        var skewers = recipe.skewers();
        if (skewers != null && !skewers.loaded().isEmpty()) {
            linked.add(slot(builder, OUTPUT, new DeviceRecipe.Slot(skewers.loaded(), label("loaded")), 58, 19));
            linked.add(slot(builder, OUTPUT, new DeviceRecipe.Slot(skewers.roasted(), label("roasted")), 100, 19));
            builder.addInvisibleIngredients(INPUT).addItemStacks(skewers.loaded());
            builder.addInvisibleIngredients(INPUT).addItemStacks(skewers.roasted());
            builder.createFocusLink(linked.toArray(IRecipeSlotBuilder[]::new));
        }
        for (int i = 0; i < recipe.requirements().size(); i++) {
            slot(builder, CATALYST, recipe.requirements().get(i), 145 - i * 18, roasting ? 43 : 1);
        }
        slot(builder, OUTPUT, recipe.output(), 145, 19);
    }

    private static IRecipeSlotBuilder slot(IRecipeLayoutBuilder builder,
            RecipeIngredientRole role, DeviceRecipe.Slot slot, int x, int y) {
        return builder.addSlot(role, x, y + HEADER_HEIGHT).setStandardSlotBackground().addItemStacks(slot.stacks())
            .addRichTooltipCallback((view, tooltip) -> tooltip.addAll(slot.notes()));
    }

    @Override
    public void draw(DeviceRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        if (roasting) {
            if (!recipe.skewers().loaded().isEmpty()) {
                arrow.draw(graphics, 75, 19 + HEADER_HEIGHT);
                arrow.draw(graphics, 117, 19 + HEADER_HEIGHT);
            }
        } else {
            arrow.draw(graphics, 114, 19 + HEADER_HEIGHT);
        }
        var font = Minecraft.getInstance().font;
        var output = recipe.output().stacks().getFirst().getHoverName();
        int width = font.width(output);
        float scale = width > getWidth() - 2 ? (float) (getWidth() - 2) / width : 1;
        graphics.pose().pushPose();
        graphics.pose().translate(1, 0, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, output, 0, 0, 0xff404040, false);
        graphics.pose().popPose();

        int y = 57 + HEADER_HEIGHT;
        for (var detail : recipe.details()) {
            for (var line : font.split(detail, getWidth())) {
                graphics.drawString(font, line, 0, y, 0xff404040, false);
                y += 10;
            }
        }
    }
}
