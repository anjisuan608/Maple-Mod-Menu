package org.anjisuan608.modmenu.forge;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraftforge.client.gui.TitleScreenModUpdateIndicator;
import net.minecraftforge.client.loading.ClientModLoader;
import net.minecraftforge.fml.VersionChecker;
import net.minecraftforge.fml.loading.FMLConfig;
import org.anjisuan608.modmenu.compat.RenderCompat;
import org.anjisuan608.modmenu.compat.WidgetCompat;
import org.jspecify.annotations.Nullable;

/**
 * Custom Forge update indicator bound to our Mods button.
 *
 * <p>Reads {@code modButton.getX()/getY()/getWidth()/getHeight()} every frame so the badge
 * automatically follows the button if other mods shift the icon row.
 */
final class ForgeUpdateIndicator extends TitleScreenModUpdateIndicator {
    private static final Identifier VERSION_CHECK_ICONS =
            Identifier.fromNamespaceAndPath("forge", "textures/gui/version_check_icons.png");

    private final Button trackedButton;
    private VersionChecker.@Nullable Status status;
    private boolean checked = false;

    ForgeUpdateIndicator(Button trackedButton) {
        super(trackedButton);
        this.trackedButton = trackedButton;
    }

    @Override
    public void init() {
        if (!checked) {
            checked = true;
            status = ClientModLoader.checkForUpdates();
        }
    }

    // MC 26.4+
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        renderIndicator(graphics);
    }

    // MC 26.1 ~ 26.3
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        renderIndicator(graphics);
    }

    private void renderIndicator(GuiGraphicsExtractor graphics) {
        if (!checked) {
            checked = true;
            status = ClientModLoader.checkForUpdates();
        }
        if (status == null || !status.shouldDraw()) {
            return;
        }
        if (!FMLConfig.getBoolConfigValue(FMLConfig.ConfigValue.VERSION_CHECK)) {
            return;
        }

        if (!WidgetCompat.isVisible(trackedButton)) {
            return;
        }

        float alpha = trackedButton.getAlpha();
        if (alpha <= 0.02F) {
            return;
        }

        int bx = trackedButton.getX();
        int by = trackedButton.getY();
        int bw = trackedButton.getWidth();
        int bh = trackedButton.getHeight();

        // Compact corner placement on the 20x20 "M" button; classic trailing placement on the wide 26.1.x button
        int drawX;
        int drawY;
        if (bw <= 24) {
            drawX = bx + bw - 6;
            drawY = by - 2;
        } else {
            drawX = bx + bw - 11;
            drawY = by + (bh - 8) / 2;
        }

        float u = status.getSheetOffset() * 8;
        float v = (status.isAnimated() && ((System.currentTimeMillis() / 800 & 1) == 1)) ? 8 : 0;
        RenderCompat.blit(graphics, VERSION_CHECK_ICONS, drawX, drawY, u, v, 8, 8, 64, 16, ARGB.white(alpha));
    }
}
