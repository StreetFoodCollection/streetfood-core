package com.streetfood.core.client;

import com.streetfood.core.StreetFoodCore;
import com.streetfood.core.content.MixingBowlMenu;
import com.streetfood.core.recipe.BowlRecipeRules;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class MixingBowlScreen extends AbstractContainerScreen<MixingBowlMenu> {
    private static final ResourceLocation PANEL = StreetFoodCore.id("textures/gui/container/mixing_bowl.png");
    private static final ResourceLocation VESSEL = StreetFoodCore.id("textures/gui/container/mixing_bowl_vessel_hint.png");
    private Button start;

    public MixingBowlScreen(MixingBowlMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override protected void init() {
        super.init();
        start = addRenderableWidget(Button.builder(Component.empty(),
            button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0))
            .bounds(leftPos + 73, topPos + 59, 63, 15).build());
        refreshButton();
    }

    @Override protected void containerTick() {
        super.containerTick();
        refreshButton();
    }

    private void refreshButton() {
        var action = BowlRecipeRules.Action.values()[menu.action()];
        start.setMessage(Component.translatable("container.streetfood_core.mixing_bowl.action." + action.getSerializedName()));
        start.active = menu.blocked() == 0;
        start.setTooltip(start.active ? null : Tooltip.create(
            Component.translatable("container.streetfood_core.mixing_bowl.blocked." + menu.blocked())));
    }

    @Override public void render(GuiGraphics graphics, int x, int y, float partial) {
        super.render(graphics, x, y, partial);
        renderTooltip(graphics, x, y);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partial, int x, int y) {
        graphics.blit(PANEL, leftPos, topPos, 0, 0, 176, 166, 176, 166);
        if (!menu.getSlot(10).hasItem()) graphics.blit(VESSEL, leftPos + 148, topPos + 19, 0, 0, 16, 16, 16, 16);
        // The blank final Furnace column would cover the adjacent buffer border.
        FurnaceArrow.render(graphics, leftPos + 66, topPos + 36, menu.progress(), FurnaceArrow.WIDTH - 1);
    }
}
