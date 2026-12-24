package org.anjisuan608.modmenu.api;

import java.nio.file.Path;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.server.packs.resources.ResourceManager;
import org.anjisuan608.modmenu.compat.TextureCompat;
import org.anjisuan608.modmenu.compat.VersionCheckInfo;
import org.jspecify.annotations.Nullable;

/**
 * Platform abstraction implemented separately by the Fabric and Forge modules.
 */
public interface ModListPlatform {
    List<ModDisplayInfo> collectMods();

    Path getModsFolder();

    @Nullable
    UnaryOperator<Screen> createConfigScreenFactory(ModDisplayInfo displayInfo);

    @Nullable
    VersionCheckInfo getVersionCheckResult(String modId);

    boolean isVersionCheckEnabled();

    /**
     * Whether library / prerequisite mods should be visible in the list.
     */
    default boolean shouldShowLibraries() {
        return true;
    }

    /**
     * Whether built-in / virtual mods (e.g. Java, Minecraft, Fabric Loader, Quilt Loader) should be visible in the list.
     */
    default boolean shouldShowBuiltinMods() {
        return true;
    }

    /**
     * Whether mods with available updates should be pinned to the top of the mod list.
     */
    default boolean shouldPinUpdatesToTop() {
        return false;
    }

    /**
     * Whether the last search box query should be remembered in memory until the game restarts.
     */
    default boolean shouldRememberSearchQuery() {
        return true;
    }

    /**
     * Optional platform-specific fallback icon loader invoked when {@link ModDisplayInfo#icon()} is {@code null}.
     * Used exclusively by the Forge module for compliant {@code logoFile} fallback.
     */
    default TextureCompat.@Nullable LoadedImage loadFallbackIcon(
            TextureManager textureManager,
            ResourceManager resourceManager,
            ModDisplayInfo displayInfo
    ) {
        return null;
    }
}
