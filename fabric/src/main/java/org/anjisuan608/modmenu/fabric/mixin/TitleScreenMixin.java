package org.anjisuan608.modmenu.fabric.mixin;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.language.I18n;
import org.anjisuan608.modmenu.fabric.FabricModListPlatform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fabric-only mixin replacing the vanilla "(Modded)" / "（已修改）" suffix in the bottom-left
 * corner of {@link TitleScreen} with the loaded mod count (matching Mod Menu).
 */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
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
}
