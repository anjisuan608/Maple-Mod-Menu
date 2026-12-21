package org.anjisuan608.modmenu.api;

import org.anjisuan608.modmenu.compat.VersionCheckInfo;
import java.nio.file.Path;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.client.gui.screens.Screen;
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
}
