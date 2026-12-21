package org.anjisuan608.modmenu;

import org.anjisuan608.modmenu.api.ModListPlatform;
import com.mojang.logging.LogUtils;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class MapleModMenu {
    public static final String MOD_ID = "maplemodmenu";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static @Nullable ModListPlatform platform;

    private MapleModMenu() {}

    public static void setPlatform(ModListPlatform platform) {
        MapleModMenu.platform = platform;
    }

    public static ModListPlatform platform() {
        if (platform == null) {
            throw new IllegalStateException("MapleModMenu platform has not been initialized yet");
        }
        return platform;
    }

    public static boolean isInitialized() {
        return platform != null;
    }
}
