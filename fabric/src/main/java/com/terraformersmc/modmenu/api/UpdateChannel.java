package com.terraformersmc.modmenu.api;

import org.anjisuan608.modmenu.fabric.FabricConfigManager;

public enum UpdateChannel {
    ALPHA,
    BETA,
    RELEASE;

    public static UpdateChannel getUserPreference() {
        FabricConfigManager config = FabricConfigManager.get();
        if (config.checkAlphaUpdates()) {
            return ALPHA;
        }
        if (config.checkBetaUpdates()) {
            return BETA;
        }
        return RELEASE;
    }
}
