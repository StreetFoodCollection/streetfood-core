package com.streetfood.core.client;

import com.streetfood.core.StreetFoodCore;
import com.streetfood.core.content.CookingPotMenu;
import com.streetfood.core.recipe.CookingRecipe.Action;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class CookingPotScreen extends AbstractContainerScreen<CookingPotMenu> {
    private static final ResourceLocation PANEL = StreetFoodCore.id("textures/gui/cooking_pot.png");
    private static final ResourceLocation SPRITES = StreetFoodCore.id("textures/gui/cooking_pot_sprites.png");
    private static final ResourceLocation FURNACE_PANEL = ResourceLocation.withDefaultNamespace("textures/gui/container/furnace.png");
    private static final ResourceLocation FURNACE_FLAME = ResourceLocation.withDefaultNamespace("container/furnace/lit_progress");
    private static final int FLAME_SIZE = 14;
    private static final ResourceLocation BUTTON = ResourceLocation.withDefaultNamespace("widget/button");
    private static final ResourceLocation DISABLED = ResourceLocation.withDefaultNamespace("widget/button_disabled");
    private static final ResourceLocation HIGHLIGHTED = ResourceLocation.withDefaultNamespace("widget/button_highlighted");
    private static final String LABEL = "container.streetfood_core.cooking_pot.";
    private Button start;

    public CookingPotScreen(CookingPotMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override protected void init() {
        super.init();
        start = addRenderableWidget(new Button(leftPos + 94, topPos + 59, 51, 15, Component.empty(),
                button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0), narration -> narration.get()) {
            @Override protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
                graphics.blitSprite(!active ? DISABLED : isHoveredOrFocused() ? HIGHLIGHTED : BUTTON,
                    getX(), getY(), getWidth(), getHeight());
                int textWidth = font.width(getMessage());
                float scale = Math.min(1f, (getWidth() - 6f) / Math.max(1, textWidth));
                var pose = graphics.pose();
                pose.pushPose();
                pose.translate(getX() + getWidth() / 2f - textWidth * scale / 2f,
                    getY() + (getHeight() - font.lineHeight * scale) / 2f, 0);
                pose.scale(scale, scale, 1);
                graphics.drawString(font, getMessage(), 0, 0, active ? 0xFFFFFF : 0xA0A0A0, true);
                pose.popPose();
            }
        });
        refreshButton();
    }

    @Override protected void containerTick() {
        super.containerTick();
        refreshButton();
    }

    private void refreshButton() {
        var choices = Action.values();
        var action = menu.action() < choices.length ? choices[menu.action()].getSerializedName() : "start";
        start.setMessage(Component.translatable(LABEL + "action." + action));
        start.active = menu.blocked() == 0;
        start.setTooltip(start.active ? null : Tooltip.create(Component.translatable(LABEL + "blocked." + menu.blocked())));
    }

    @Override public void render(GuiGraphics graphics, int x, int y, float partial) {
        super.render(graphics, x, y, partial);
        renderTooltip(graphics, x, y);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partial, int x, int y) {
        graphics.blit(PANEL, leftPos, topPos, 0, 0, 176, 166, 176, 166);
        boolean lit = menu.heatAvailable();
        // The gray flame has one blank column on the left. The lit flame spans the full width.
        int leftPadding = lit ? 0 : 1;
        int visibleWidth = FLAME_SIZE - leftPadding;
        float flameX = leftPos + menu.bufferCenterX() - visibleWidth / 2.0F - leftPadding;
        int flameY = topPos + 19;
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(flameX, 0, 0);
        // Vanilla draws its lit sprite over the unlit flame baked into the Furnace panel.
        graphics.blit(FURNACE_PANEL, 0, flameY, 56, 36, FLAME_SIZE, FLAME_SIZE, 256, 256);
        if (lit) graphics.blitSprite(FURNACE_FLAME, 0, flameY, FLAME_SIZE, FLAME_SIZE);
        pose.popPose();
        graphics.blit(SPRITES, leftPos + 116, topPos + 41, 0, 16, 28, 7, 64, 32);
        int width = menu.progress();
        if (width > 0) graphics.blit(SPRITES, leftPos + 116, topPos + 41, 0, 24, width, 7, 64, 32);
    }
}
