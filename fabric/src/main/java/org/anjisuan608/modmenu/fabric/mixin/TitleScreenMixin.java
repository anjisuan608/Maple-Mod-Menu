package org.anjisuan608.modmenu.fabric.mixin;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.anjisuan608.modmenu.MapleModMenu;
import org.anjisuan608.modmenu.compat.RenderCompat;
import org.anjisuan608.modmenu.compat.WidgetCompat;
import org.anjisuan608.modmenu.fabric.FabricModListPlatform;
import org.anjisuan608.modmenu.fabric.MapleModMenuFabric;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric-only mixin that:
 * <ul>
 *   <li>Replaces the vanilla "(Modded)" / "（已修改）" suffix on {@link TitleScreen} with the loaded mod count</li>
 *   <li>Draws the update indicator badge on the TitleScreen Mods button when any update is available</li>
 * </ul>
 */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
    private static final Identifier UPDATE_INDICATOR_ICON =
            Identifier.fromNamespaceAndPath(MapleModMenu.MOD_ID, "update_indicator");

    @Redirect(
            method = "extractRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/resources/language/I18n;get(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"
            ),
            require = 0
    )
    private String maplemodmenu$replaceModdedWithCount(String key, Object[] args) {
        if ("menu.modded".equals(key) && !FabricLoader.getInstance().isModLoaded("modmenu")) {
            int count = FabricModListPlatform.getDisplayedModCount();
            if (count == 1) {
                return I18n.get("maplemodmenu.modded.one");
            }
            return I18n.get("maplemodmenu.modded", count);
        }
        return I18n.get(key, args);
    }

    // MC 26.4+
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("TAIL"), require = 0)
    private void maplemodmenu$renderUpdateIndicator264(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        drawUpdateIndicator(graphics);
    }

    // MC 26.1 ~ 26.3
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("TAIL"), require = 0)
    private void maplemodmenu$renderUpdateIndicator261(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        drawUpdateIndicator(graphics);
    }

    private static void drawUpdateIndicator(GuiGraphicsExtractor graphics) {
        if (!MapleModMenu.isInitialized() || !(MapleModMenu.platform() instanceof FabricModListPlatform fabricPlatform)) {
            return;
        }
        if (!fabricPlatform.hasAnyUpdate()) {
            return;
        }
        Button modsButton = MapleModMenuFabric.getTitleScreenModsButton();
        if (modsButton == null || !WidgetCompat.isVisible(modsButton)) {
            return;
        }

        float alpha = modsButton.getAlpha();
        if (alpha <= 0.02F) {
            return;
        }
        int bx = modsButton.getX();
        int by = modsButton.getY();
        int bw = modsButton.getWidth();
        int bh = modsButton.getHeight();

        int drawX;
        int drawY;
        if (bw <= 24) {
            drawX = bx + bw - 6;
            drawY = by - 2;
        } else {
            drawX = bx + bw - 11;
            drawY = by + (bh - 8) / 2;
        }
        RenderCompat.blitSprite(graphics, UPDATE_INDICATOR_ICON, drawX, drawY, 8, 8, ARGB.white(alpha));
    }
}
