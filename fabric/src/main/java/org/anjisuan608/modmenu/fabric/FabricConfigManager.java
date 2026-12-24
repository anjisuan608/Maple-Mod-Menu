package org.anjisuan608.modmenu.fabric;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;
import org.anjisuan608.modmenu.MapleModMenu;
import org.jspecify.annotations.Nullable;

/**
 * JSON-backed configuration manager for Fabric ({@code config/maplemodmenu.json}).
 * Separated from Forge's TOML config so Fabric can host Fabric/Mod Menu-specific options.
 */
public final class FabricConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String FILE_NAME = MapleModMenu.MOD_ID + ".json";

    private static @Nullable FabricConfigManager instance;
    private Data data = new Data();

    public static final class Data {
        public boolean pinUpdatesToTop = false;
        public boolean rememberSearchQuery = true;
        public boolean useIconAsBannerFallback = true;
        public boolean enableUpdateChecks = true;
        public boolean checkBetaUpdates = false;
        public boolean checkAlphaUpdates = false;
        public boolean showLibraries = true;
        public boolean showBuiltinMods = true;
        public boolean countLibraries = true;
        public boolean countChildren = true;
        public boolean countHiddenMods = true;
        public boolean translateModNames = true;
        public boolean translateModDescriptions = true;
    }

    public static FabricConfigManager loadAndRegister() {
        FabricConfigManager manager = new FabricConfigManager();
        manager.load();
        instance = manager;
        return manager;
    }

    public static FabricConfigManager get() {
        return instance != null ? instance : loadAndRegister();
    }

    public static Screen createConfigScreen(@Nullable Screen parent) {
        FabricConfigManager manager = get();
        return new FabricConfigScreen(parent, manager);
    }

    private Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    public void load() {
        Path path = getConfigPath();
        if (!Files.exists(path)) {
            this.data = new Data();
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            Data loaded = GSON.fromJson(reader, Data.class);
            if (loaded != null) {
                this.data = loaded;
            } else {
                this.data = new Data();
                save();
            }
        } catch (IOException | JsonParseException e) {
            MapleModMenu.LOGGER.warn("Failed to read Fabric config {}, falling back to defaults", path, e);
            this.data = new Data();
        }
    }

    public void save() {
        Path path = getConfigPath();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(this.data, writer);
            }
        } catch (IOException e) {
            MapleModMenu.LOGGER.warn("Failed to save Fabric config {}", path, e);
        }
    }

    public boolean pinUpdatesToTop() {
        return data.pinUpdatesToTop;
    }

    public void setPinUpdatesToTop(boolean pinUpdatesToTop) {
        this.data.pinUpdatesToTop = pinUpdatesToTop;
        save();
    }

    public boolean rememberSearchQuery() {
        return data.rememberSearchQuery;
    }

    public void setRememberSearchQuery(boolean rememberSearchQuery) {
        this.data.rememberSearchQuery = rememberSearchQuery;
        save();
    }

    public boolean useIconAsBannerFallback() {
        return data.useIconAsBannerFallback;
    }

    public void setUseIconAsBannerFallback(boolean useIconAsBannerFallback) {
        this.data.useIconAsBannerFallback = useIconAsBannerFallback;
        save();
    }

    public boolean enableUpdateChecks() {
        return data.enableUpdateChecks;
    }

    public void setEnableUpdateChecks(boolean enableUpdateChecks) {
        this.data.enableUpdateChecks = enableUpdateChecks;
        save();
    }

    public boolean checkBetaUpdates() {
        return data.checkBetaUpdates;
    }

    public void setCheckBetaUpdates(boolean checkBetaUpdates) {
        this.data.checkBetaUpdates = checkBetaUpdates;
        save();
    }

    public boolean checkAlphaUpdates() {
        return data.checkAlphaUpdates;
    }

    public void setCheckAlphaUpdates(boolean checkAlphaUpdates) {
        this.data.checkAlphaUpdates = checkAlphaUpdates;
        save();
    }

    public boolean showLibraries() {
        return data.showLibraries;
    }

    public void setShowLibraries(boolean showLibraries) {
        this.data.showLibraries = showLibraries;
        save();
    }

    public boolean showBuiltinMods() {
        return data.showBuiltinMods;
    }

    public void setShowBuiltinMods(boolean showBuiltinMods) {
        this.data.showBuiltinMods = showBuiltinMods;
        save();
    }

    public boolean countLibraries() {
        return data.countLibraries;
    }

    public void setCountLibraries(boolean countLibraries) {
        this.data.countLibraries = countLibraries;
        save();
    }

    public boolean countChildren() {
        return data.countChildren;
    }

    public void setCountChildren(boolean countChildren) {
        this.data.countChildren = countChildren;
        save();
    }

    public boolean countHiddenMods() {
        return data.countHiddenMods;
    }

    public void setCountHiddenMods(boolean countHiddenMods) {
        this.data.countHiddenMods = countHiddenMods;
        save();
    }

    public boolean translateModNames() {
        return data.translateModNames;
    }

    public void setTranslateModNames(boolean translateModNames) {
        this.data.translateModNames = translateModNames;
        save();
    }

    public boolean translateModDescriptions() {
        return data.translateModDescriptions;
    }

    public void setTranslateModDescriptions(boolean translateModDescriptions) {
        this.data.translateModDescriptions = translateModDescriptions;
        save();
    }
}
