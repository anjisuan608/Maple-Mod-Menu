package org.anjisuan608.modmenu.client.gui.widget;

import org.anjisuan608.modmenu.compat.RenderCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Renders the background and top/bottom piping matching vanilla {@code AbstractSelectionList}.
 * Ported from NeoForge PR #3073 ({@code BackgroundWithPipingWidget}).
 */
public class BackgroundWithPipingWidget extends AbstractWidget {
    private static final Identifier INWORLD_MENU_LIST_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/inworld_menu_list_background.png");
    private static final Identifier MENU_LIST_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/menu_list_background.png");
    private static final Identifier INWORLD_HEADER_SEPARATOR = Identifier.withDefaultNamespace("textures/gui/inworld_header_separator.png");
    private static final Identifier INWORLD_FOOTER_SEPARATOR = Identifier.withDefaultNamespace("textures/gui/inworld_footer_separator.png");

    @Nullable
    private final Minecraft minecraft;

    public BackgroundWithPipingWidget(@Nullable Minecraft minecraft, int x, int y, int width, int height) {
        super(x, y, width, height, Component.empty());
        this.minecraft = minecraft;
    }

    public BackgroundWithPipingWidget(int x, int y, int width, int height) {
        this(null, x, y, width, height);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return false;
    }

    // MC 26.4+
    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        renderBackground(graphics);
    }

    // MC 26.1 ~ 26.3
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
    }

    private void renderBackground(GuiGraphicsExtractor graphics) {
        boolean inWorld = this.minecraft == null || this.minecraft.level == null;
        Identifier headerSeparator = inWorld ? INWORLD_HEADER_SEPARATOR : Screen.HEADER_SEPARATOR;
        Identifier footerSeparator = inWorld ? INWORLD_FOOTER_SEPARATOR : Screen.FOOTER_SEPARATOR;
        RenderCompat.blit(graphics, headerSeparator, this.getX(), this.getY() - 2, 0.0F, 0.0F, this.getWidth(), 2, 32, 2);
        RenderCompat.blit(graphics, footerSeparator, this.getX(), this.getBottom(), 0.0F, 0.0F, this.getWidth(), 2, 32, 2);

        Identifier menuListBackground = inWorld ? INWORLD_MENU_LIST_BACKGROUND : MENU_LIST_BACKGROUND;
        RenderCompat.blit(
                graphics,
                menuListBackground,
                this.getX(),
                this.getY(),
                (float) this.getRight(),
                (float) this.getBottom(),
                this.getWidth(),
                this.getHeight(),
                32,
                32);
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
}
