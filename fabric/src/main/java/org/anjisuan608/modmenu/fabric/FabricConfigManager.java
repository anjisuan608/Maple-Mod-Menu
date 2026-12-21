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
import org.anjisuan608.modmenu.client.gui.MapleModMenuConfigScreen;
import org.anjisuan608.modmenu.config.MapleModMenuConfig;
import org.jspecify.annotations.Nullable;

/**
 * JSON-backed configuration manager for Fabric ({@code config/maplemodmenu.json}).
 */
public final class FabricConfigManager implements MapleModMenuConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String FILE_NAME = MapleModMenu.MOD_ID + ".json";

    private Data data = new Data();

    public static final class Data {
        public boolean useLogoAsIconFallback = DEFAULT_USE_LOGO_AS_ICON_FALLBACK;
        public int maxLogoFileSizeBytes = DEFAULT_MAX_LOGO_FILE_SIZE_BYTES;
        public int maxLogoDimension = DEFAULT_MAX_LOGO_DIMENSION;
        public boolean requireSquareLogo = DEFAULT_REQUIRE_SQUARE_LOGO;
        public double maxLogoAspectRatio = DEFAULT_MAX_LOGO_ASPECT_RATIO;
    }

    private static @Nullable FabricConfigManager instance;

    public static FabricConfigManager loadAndRegister() {
        FabricConfigManager manager = new FabricConfigManager();
        manager.load();
        instance = manager;
        MapleModMenuConfig.set(manager);
        return manager;
    }

    public static Screen createConfigScreen(@Nullable Screen parent) {
        FabricConfigManager manager = instance != null ? instance : loadAndRegister();
        return new MapleModMenuConfigScreen(parent, values -> {
            manager.data.useLogoAsIconFallback = values.useLogoAsIconFallback();
            manager.data.maxLogoFileSizeBytes = values.maxLogoFileSizeBytes();
            manager.data.maxLogoDimension = values.maxLogoDimension();
            manager.data.requireSquareLogo = values.requireSquareLogo();
            manager.data.maxLogoAspectRatio = values.maxLogoAspectRatio();
            sanitize(manager.data);
            manager.save();
        });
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
                this.data = sanitize(loaded);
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

    private static Data sanitize(Data input) {
        if (input.maxLogoFileSizeBytes < 1024) {
            input.maxLogoFileSizeBytes = DEFAULT_MAX_LOGO_FILE_SIZE_BYTES;
        }
        if (input.maxLogoDimension < 16) {
            input.maxLogoDimension = DEFAULT_MAX_LOGO_DIMENSION;
        }
        if (input.maxLogoAspectRatio < 1.0 || Double.isNaN(input.maxLogoAspectRatio)) {
            input.maxLogoAspectRatio = DEFAULT_MAX_LOGO_ASPECT_RATIO;
        }
        return input;
    }

    @Override
    public boolean useLogoAsIconFallback() {
        return data.useLogoAsIconFallback;
    }

    @Override
    public int maxLogoFileSizeBytes() {
        return data.maxLogoFileSizeBytes;
    }

    @Override
    public int maxLogoDimension() {
        return data.maxLogoDimension;
    }

    @Override
    public boolean requireSquareLogo() {
        return data.requireSquareLogo;
    }

    @Override
    public double maxLogoAspectRatio() {
        return data.maxLogoAspectRatio;
    }
}
