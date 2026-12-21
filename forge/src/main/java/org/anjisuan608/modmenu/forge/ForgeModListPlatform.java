package org.anjisuan608.modmenu.forge;

import org.anjisuan608.modmenu.api.ModDisplayInfo;
import org.anjisuan608.modmenu.api.ModListPlatform;
import org.anjisuan608.modmenu.compat.VersionCheckInfo;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.VersionChecker;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jspecify.annotations.Nullable;

/**
 * Forge implementation of {@link ModListPlatform}.
 */
public class ForgeModListPlatform implements ModListPlatform {
    @Override
    public List<ModDisplayInfo> collectMods() {
        List<ModDisplayInfo> result = new ArrayList<>();
        for (ModContainer container : ModList.getLoadedMods()) {
            result.add(new ForgeModDisplayInfo(container));
        }
        return result;
    }

    @Override
    public Path getModsFolder() {
        return FMLPaths.MODSDIR.get();
    }

    @Override
    public @Nullable UnaryOperator<Screen> createConfigScreenFactory(ModDisplayInfo displayInfo) {
        Optional<? extends ModContainer> containerOpt = ModList.getModContainerById(displayInfo.id());
        if (containerOpt.isEmpty()) {
            return null;
        }
        ModContainer container = containerOpt.get();
        Optional<ConfigScreenHandler.ConfigScreenFactory> factoryOpt =
                container.getCustomExtension(ConfigScreenHandler.ConfigScreenFactory.class);
        if (factoryOpt.isEmpty()) {
            return null;
        }
        ConfigScreenHandler.ConfigScreenFactory factory = factoryOpt.get();
        return parent -> factory.screenFunction().apply(Minecraft.getInstance(), parent);
    }

    @Override
    public @Nullable VersionCheckInfo getVersionCheckResult(String modId) {
        return ModList.getModContainerById(modId)
                .map(ModContainer::getModInfo)
                .map(VersionChecker::getResult)
                .filter(result -> result.status() == VersionChecker.Status.OUTDATED
                        || result.status() == VersionChecker.Status.BETA_OUTDATED)
                .map(result -> {
                    Map<String, String> changes = new LinkedHashMap<>();
                    result.changes().forEach((version, text) -> changes.put(version.toString(), text));
                    return new VersionCheckInfo(
                            result.target() != null ? result.target().toString() : null,
                            result.url(),
                            result.status().shouldDraw(),
                            changes
                    );
                })
                .orElse(null);
    }

    @Override
    public boolean isVersionCheckEnabled() {
        return true;
    }
}
