package org.anjisuan608.modmenu.api;

import java.net.URI;
import java.util.List;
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

    default boolean iconBlur() {
        return false;
    }

    @Nullable
    URI displayUrl();

    @Nullable
    URI issuesUrl();

    /**
     * Optional badges (e.g. Client, Library) shown below the mod ID and version.
     */
    default List<ModBadge> badges() {
        return List.of();
    }

    /**
     * Optional parent mod ID used for child mod folding (Fabric Mod Menu compatibility).
     */
    default @Nullable String parentId() {
        return null;
    }

    /**
     * Whether this mod is considered a library / prerequisite mod.
     */
    default boolean isLibrary() {
        return false;
    }

    /**
     * Whether this entry is a built-in / virtual mod (e.g. Java, Minecraft, Fabric Loader, Quilt Loader).
     */
    default boolean isBuiltin() {
        return false;
    }
}
