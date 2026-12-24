package org.anjisuan608.modmenu.client.gui.widget;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.anjisuan608.modmenu.api.ModBadge;
import org.anjisuan608.modmenu.compat.RenderCompat;

/**
 * Renders a centered horizontal row of bordered pill badges (e.g. Client, Library)
 * matching Mod Menu's badge style within the PR #3073 info panel.
 */
public class BadgeRowWidget extends AbstractWidget {
    private static final int PADDING_X = 4;
    private static final int BADGE_HEIGHT = 11;
    private static final int BADGE_GAP = 4;
    private static final int FOCUS_PADDING = 2;

    private final Font font;
    private List<ModBadge> badges = List.of();

    public BadgeRowWidget(Font font, int width) {
        super(0, 0, width, 0, Component.empty());
        this.font = font;
    }

    public void setBadges(List<ModBadge> badges) {
        this.badges = badges == null ? List.of() : badges;
        this.setHeight(this.badges.isEmpty() ? 0 : BADGE_HEIGHT + FOCUS_PADDING * 2);
        this.setMessage(buildNarrationMessage(this.badges));
    }

    private static Component buildNarrationMessage(List<ModBadge> badges) {
        if (badges.isEmpty()) {
            return Component.empty();
        }
        MutableComponent message = Component.empty();
        for (int i = 0; i < badges.size(); i++) {
            if (i > 0) {
                message.append(Component.literal(", "));
            }
            message.append(badges.get(i).text());
        }
        return message;
    }

    // MC 26.4+
    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        renderBadges(graphics);
    }

    // MC 26.1 ~ 26.3
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        renderBadges(graphics);
    }

    private void renderBadges(GuiGraphicsExtractor graphics) {
        if (badges.isEmpty()) {
            return;
        }
        int totalWidth = 0;
        for (int i = 0; i < badges.size(); i++) {
            int textWidth = font.width(badges.get(i).text());
            totalWidth += textWidth + PADDING_X * 2;
            if (i > 0) {
                totalWidth += BADGE_GAP;
            }
        }

        int startX = this.getX() + (this.getWidth() - totalWidth) / 2;
        int x = startX;
        int y = this.getY() + FOCUS_PADDING;

        for (ModBadge badge : badges) {
            int textWidth = font.width(badge.text());
            int pillWidth = textWidth + PADDING_X * 2;
            // Outline
            RenderCompat.fill(graphics, x, y, x + pillWidth, y + BADGE_HEIGHT, badge.outlineColor());
            // Fill
            RenderCompat.fill(graphics, x + 1, y + 1, x + pillWidth - 1, y + BADGE_HEIGHT - 1, badge.fillColor());
            // Centered text
            graphics.text(font, badge.text(), x + PADDING_X, y + 2, 0xFFE8E8E8);
            x += pillWidth + BADGE_GAP;
        }

        if (this.isFocused()) {
            int left = this.getX();
            int top = this.getY();
            int right = this.getRight();
            int bottom = this.getBottom();
            RenderCompat.fill(graphics, left, top, right, top + 1, 0xFFFFFFFF);
            RenderCompat.fill(graphics, left, bottom - 1, right, bottom, 0xFFFFFFFF);
            RenderCompat.fill(graphics, left, top, left + 1, bottom, 0xFFFFFFFF);
            RenderCompat.fill(graphics, right - 1, top, right, bottom, 0xFFFFFFFF);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        if (!badges.isEmpty()) {
            output.add(NarratedElementType.TITLE, this.getMessage());
        }
    }

    @Override
    public void playDownSound(SoundManager soundManager) {}

    @Override
    public boolean isActive() {
        return !badges.isEmpty();
    }

    @Override
    public boolean shouldTakeFocusAfterInteraction() {
        return !badges.isEmpty();
    }

    @Override
    protected void handleCursor(GuiGraphicsExtractor graphics) {}
}
