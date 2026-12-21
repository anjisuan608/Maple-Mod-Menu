package org.anjisuan608.modmenu.client.gui.widget;

import org.anjisuan608.modmenu.compat.RenderCompat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

/**
 * Renders a solid color rectangle with a text-style drop shadow.
 * Ported from NeoForge PR #3073 ({@code SolidColorWidget}).
 */
public class SolidColorWidget extends AbstractWidget {
    private int color;
    private int shadowColor;

    public SolidColorWidget(int x, int y, int width, int height) {
        super(x, y, width, height, Component.empty());
    }

    public SolidColorWidget(int width, int height) {
        this(0, 0, width, height);
    }

    public SolidColorWidget setColor(int color) {
        this.color = color;
        return this;
    }

    public int getColor() {
        return color;
    }

    public SolidColorWidget setShadowColor(int shadowColor) {
        this.shadowColor = shadowColor;
        return this;
    }

    public int getShadowColor() {
        return shadowColor;
    }

    public SolidColorWidget calculateShadow() {
        return setShadowColor(ARGB.scaleRGB(this.getColor(), 0.25F));
    }

    // MC 26.4+
    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        renderSolid(graphics);
    }

    // MC 26.1 ~ 26.3
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        renderSolid(graphics);
    }

    private void renderSolid(GuiGraphicsExtractor graphics) {
        RenderCompat.fill(graphics, getX() + 1, getY() + 1, getX() + 1 + getWidth(), getY() + 1 + getHeight(), shadowColor);
        RenderCompat.fill(graphics, getX(), getY(), getX() + getWidth(), getY() + getHeight(), color);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {}

    @Override
    public boolean shouldTakeFocusAfterInteraction() {
        return false;
    }

    @Override
    public boolean isActive() {
        return false;
    }

    @Override
    protected void handleCursor(GuiGraphicsExtractor graphics) {}
}
