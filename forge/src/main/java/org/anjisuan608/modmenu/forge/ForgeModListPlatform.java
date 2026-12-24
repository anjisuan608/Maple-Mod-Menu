package org.anjisuan608.modmenu.forge;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.VersionChecker;
import net.minecraftforge.fml.loading.FMLConfig;
import net.minecraftforge.fml.loading.FMLPaths;
import org.anjisuan608.modmenu.MapleModMenu;
import org.anjisuan608.modmenu.api.ImageResource;
import org.anjisuan608.modmenu.api.ModDisplayInfo;
import org.anjisuan608.modmenu.api.ModListPlatform;
import org.anjisuan608.modmenu.client.gui.ModListScreen;
import org.anjisuan608.modmenu.compat.TextureCompat;
import org.anjisuan608.modmenu.compat.VersionCheckInfo;
import org.jspecify.annotations.Nullable;

/**
 * Forge implementation of {@link ModListPlatform}.
 * Owns the Forge-exclusive compliant {@code logoFile}-to-icon fallback loader.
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
        return parent -> {
            try {
                return factory.screenFunction().apply(Minecraft.getInstance(), parent);
            } catch (Throwable t) {
                MapleModMenu.LOGGER.error("Failed to create config screen for mod '{}'", displayInfo.id(), t);
                return null;
            }
        };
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
        return FMLConfig.getBoolConfigValue(FMLConfig.ConfigValue.VERSION_CHECK);
    }

    @Override
    public boolean shouldPinUpdatesToTop() {
        return ForgeConfigManager.pinUpdatesToTop();
    }

    @Override
    public boolean shouldRememberSearchQuery() {
        return ForgeConfigManager.rememberSearchQuery();
    }

    @Override
    public TextureCompat.@Nullable LoadedImage loadFallbackIcon(
            TextureManager textureManager,
            ResourceManager resourceManager,
            ModDisplayInfo displayInfo
    ) {
        if (!ForgeConfigManager.useLogoAsIconFallback()) {
            return null;
        }
        if (!(displayInfo instanceof ForgeModDisplayInfo forgeInfo)) {
            return null;
        }
        ImageResource logoResource = forgeInfo.logoFallback();
        if (logoResource == null) {
            return null;
        }

        final int maxBytes = ForgeConfigManager.maxLogoFileSizeBytes();
        final int maxDim = ForgeConfigManager.maxLogoDimension();
        final boolean requireSquare = ForgeConfigManager.requireSquareLogo();
        final double maxRatio = ForgeConfigManager.maxLogoAspectRatio();

        final IoSupplier<InputStream> resource = logoResource.get(resourceManager);
        if (resource == null) {
            return null;
        }

        final byte[] bytes;
        try (InputStream stream = resource.get()) {
            bytes = readLimitedBytes(stream, maxBytes);
        } catch (IOException e) {
            MapleModMenu.LOGGER.debug("Failed to read logo fallback {} for mod ID {}", logoResource, displayInfo.id(), e);
            return null;
        }
        if (bytes == null || bytes.length == 0) {
            MapleModMenu.LOGGER.debug("Skipping logo fallback {} for mod ID {}: exceeds max file size ({} bytes)",
                    logoResource, displayInfo.id(), maxBytes);
            return null;
        }

        final NativeImage image;
        try (InputStream stream = new ByteArrayInputStream(bytes)) {
            image = NativeImage.read(stream);
        } catch (IOException e) {
            MapleModMenu.LOGGER.debug("Failed to decode logo fallback {} for mod ID {}", logoResource, displayInfo.id(), e);
            return null;
        }

        int w = image.getWidth();
        int h = image.getHeight();
        boolean compliant = w > 0 && h > 0 && w <= maxDim && h <= maxDim;
        if (compliant && requireSquare) {
            compliant = w == h;
        } else if (compliant) {
            double ratio = Math.max((double) w / h, (double) h / w);
            compliant = ratio <= maxRatio;
        }

        if (!compliant) {
            image.close();
            MapleModMenu.LOGGER.debug("Skipping logo fallback {} ({}x{}) for mod ID {}: dimensions or aspect ratio not compliant",
                    logoResource, w, h, displayInfo.id());
            return null;
        }

        final Identifier sprite = Identifier.fromNamespaceAndPath(
                MapleModMenu.MOD_ID,
                "mod/icon/" + ModListScreen.sanitizeId(displayInfo.id())
        );
        return TextureCompat.register(textureManager, sprite, image, displayInfo.iconBlur());
    }

    private static byte @Nullable [] readLimitedBytes(InputStream stream, int maxBytes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(maxBytes, 8192));
        byte[] buffer = new byte[4096];
        int total = 0;
        int read;
        while ((read = stream.read(buffer)) != -1) {
            total += read;
            if (total > maxBytes) {
                return null;
            }
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }
}
