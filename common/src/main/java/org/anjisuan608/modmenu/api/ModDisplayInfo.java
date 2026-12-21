package org.anjisuan608.modmenu.api;

import java.net.URI;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Display information for a mod entry shown on the mod list screen.
 * Ported from NeoForge PR #3073 ({@code ModDisplayInfo}).
 */
public interface ModDisplayInfo {
    String id();

    Component displayName();

    String version();

    Component authors();

    Component credits();

    Component description();

    Component license();

    @Nullable
    ImageResource banner();

    @Nullable
    ImageResource icon();

    /**
     * Optional fallback logo resource (such as {@code logoFile} in {@code mods.toml})
     * used as the mod list icon when {@link #icon()} is absent and the user enables
     * the logo-as-icon fallback option with a compliant image.
     */
    @Nullable
    default ImageResource logoFallback() {
        return null;
    }

    default boolean iconBlur() {
        return false;
    }

    @Nullable
    URI displayUrl();

    @Nullable
    URI issuesUrl();
}
