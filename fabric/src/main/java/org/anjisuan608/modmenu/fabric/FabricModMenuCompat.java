package org.anjisuan608.modmenu.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Exposes Maple Mod Menu's own configuration screen to Mod Menu and our built-in Mod List Screen.
 */
public class FabricModMenuCompat implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return FabricConfigManager::createConfigScreen;
    }
}
