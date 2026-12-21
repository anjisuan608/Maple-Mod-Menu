package org.anjisuan608.modmenu.client.gui.widget;

import org.anjisuan608.modmenu.compat.RenderCompat;
import org.anjisuan608.modmenu.compat.WidgetCompat;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Variable-size texture image widget with special support for the Minecraft logo.
 * Ported from NeoForge PR #3073 ({@code ResizableTextureImageWidget}).
 */
public class ResizableTextureImageWidget extends AbstractWidget {
    private @Nullable LogoRenderer logoRenderer;
    private Identifier texture;
    private int textureWidth;
    private int textureHeight;

    public ResizableTextureImageWidget(int x, int y, int width, int height, Identifier texture, int textureWidth, int textureHeight) {
        super(x, y, width, height, CommonComponents.EMPTY);
        this.texture = texture;
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {}

    @Override
    public void playDownSound(SoundManager soundManager) {}

    @Override
    public boolean isActive() {
        return false;
    }

    @Override
    public @Nullable ComponentPath nextFocusPath(FocusNavigationEvent navigationEvent) {
        return null;
    }

    // MC 26.4+
    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        renderImage(graphics);
    }

    // MC 26.1 ~ 26.3
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        renderImage(graphics);
    }

    private void renderImage(GuiGraphicsExtractor graphics) {
        if (logoRenderer != null) {
            graphics.pose().pushMatrix();
            float adjust = 6;
            graphics.pose().translate(this.getX() + adjust / 2, this.getY());
            graphics.pose().scale(((float) LogoRenderer.LOGO_WIDTH - adjust) / LogoRenderer.LOGO_WIDTH);
            WidgetCompat.renderMinecraftLogo(logoRenderer, graphics, this.getWidth(), 1.0F, 0);
            graphics.pose().popMatrix();
        } else if (this.getWidth() > 0 && this.getHeight() > 0) {
            RenderCompat.blit(
                    graphics,
                    this.texture,
                    this.getX(),
                    this.getY(),
                    0.0F,
                    0.0F,
                    this.getWidth(),
                    this.getHeight(),
                    this.textureWidth,
                    this.textureHeight);
        }
    }

    public void updateResource(Identifier identifier, int textureWidth, int textureHeight) {
        this.texture = identifier;
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
        this.logoRenderer = null;
        this.setSize(textureWidth, textureHeight);
    }

    public void useMinecraftLogo(int width) {
        this.logoRenderer = new LogoRenderer(true);
        this.textureWidth = width;
        this.textureHeight = LogoRenderer.LOGO_HEIGHT + 7;
        this.setSize(textureWidth, textureHeight);
    }
}
