package org.anjisuan608.modmenu.config;

import org.jspecify.annotations.Nullable;

/**
 * Loader-neutral configuration contract for Maple Mod Menu.
 *
 * <p>Fabric stores these options in {@code config/maplemodmenu.json}, and Forge
 * stores them in {@code config/maplemodmenu-client.toml}.
 */
public interface MapleModMenuConfig {
    boolean DEFAULT_USE_LOGO_AS_ICON_FALLBACK = true;
    int DEFAULT_MAX_LOGO_FILE_SIZE_BYTES = 262_144; // 256 KiB
    int DEFAULT_MAX_LOGO_DIMENSION = 512;
    boolean DEFAULT_REQUIRE_SQUARE_LOGO = false;
    double DEFAULT_MAX_LOGO_ASPECT_RATIO = 2.0;

    MapleModMenuConfig DEFAULT = new MapleModMenuConfig() {};

    final class Holder {
        private static @Nullable MapleModMenuConfig instance;

        private Holder() {}
    }

    static void set(MapleModMenuConfig config) {
        Holder.instance = config;
    }

    static MapleModMenuConfig get() {
        return Holder.instance != null ? Holder.instance : DEFAULT;
    }

    /**
     * Whether to fall back to a mod's {@code logoFile} as its list icon when {@code iconFile}
     * is not provided and the logo meets the size and dimension constraints below.
     */
    default boolean useLogoAsIconFallback() {
        return DEFAULT_USE_LOGO_AS_ICON_FALLBACK;
    }

    /**
     * Maximum allowed file size in bytes for a {@code logoFile} to be used as a list icon.
     */
    default int maxLogoFileSizeBytes() {
        return DEFAULT_MAX_LOGO_FILE_SIZE_BYTES;
    }

    /**
     * Maximum allowed width and height (in pixels) for a {@code logoFile} to be used as a list icon.
     */
    default int maxLogoDimension() {
        return DEFAULT_MAX_LOGO_DIMENSION;
    }

    /**
     * Whether a {@code logoFile} must be strictly square (width == height) to be used as a list icon.
     */
    default boolean requireSquareLogo() {
        return DEFAULT_REQUIRE_SQUARE_LOGO;
    }

    /**
     * Maximum allowed aspect ratio (max(width/height, height/width)) when {@link #requireSquareLogo()} is {@code false}.
     */
    default double maxLogoAspectRatio() {
        return DEFAULT_MAX_LOGO_ASPECT_RATIO;
    }
}
