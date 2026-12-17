package com.streetfood.core.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

final class FurnaceArrow {
    static final int WIDTH = 24;
    static final int HEIGHT = 16;
    private static final ResourceLocation PANEL = ResourceLocation.withDefaultNamespace("textures/gui/container/furnace.png");
    private static final ResourceLocation PROGRESS = ResourceLocation.withDefaultNamespace("container/furnace/burn_progress");

    private FurnaceArrow() {}

    static void render(GuiGraphics graphics, int x, int y, int width, int panelWidth) {
        graphics.blit(PANEL, x, y, 79, 35, panelWidth, HEIGHT, 256, 256);
        if (width > 0) graphics.blitSprite(PROGRESS, WIDTH, HEIGHT, 0, 0, x, y, Math.min(width, panelWidth), HEIGHT);
    }
}
