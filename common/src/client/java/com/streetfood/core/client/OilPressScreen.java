package com.streetfood.core.client;

import com.streetfood.core.StreetFoodCore;
import com.streetfood.core.content.OilPressBlockEntity;
import com.streetfood.core.content.OilPressMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class OilPressScreen extends AbstractContainerScreen<OilPressMenu> {
    private static final ResourceLocation PANEL = StreetFoodCore.id("textures/gui/container/oil_press.png");
    private static final ResourceLocation VESSEL = StreetFoodCore.id("textures/gui/container/oil_press_vessel_hint.png");

    public OilPressScreen(OilPressMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(PANEL, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        var input = menu.getSlot(0);
        var vessel = menu.getSlot(1);
        var output = menu.getSlot(2);
        if (!vessel.hasItem()) graphics.blit(VESSEL, leftPos + vessel.x, topPos + vessel.y, 0, 0, 16, 16, 16, 16);
        int width = (output.hasItem() || menu.hasReadyOil()) ? FurnaceArrow.WIDTH
            : FurnaceArrow.WIDTH * menu.elapsedTicks() / OilPressBlockEntity.DURATION;
        int centerX = (input.x + output.x + 17) / 2;
        FurnaceArrow.render(graphics, leftPos + centerX - FurnaceArrow.WIDTH / 2, topPos + output.y, width, FurnaceArrow.WIDTH);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        var input = menu.getSlot(0);
        if (!input.hasItem()) {
            graphics.drawString(font, "4", input.x + 17 - font.width("4"), input.y + 9, 0xBBBBBB, true);
        }
    }
}
