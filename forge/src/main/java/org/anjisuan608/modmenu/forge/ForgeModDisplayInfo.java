package org.anjisuan608.modmenu.forge;

import org.anjisuan608.modmenu.MapleModMenu;
import org.anjisuan608.modmenu.api.ImageResource;
import org.anjisuan608.modmenu.api.ModDisplayInfo;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.CommonLinks;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.forgespi.language.IModInfo;
import org.jspecify.annotations.Nullable;

/**
 * {@link ModDisplayInfo} backed by Forge's {@code META-INF/mods.toml} metadata,
 * matching NeoForge PR #3073 properties:
 * {@code bannerFile}, {@code logoFile} (fallback), {@code iconFile}, {@code iconBlur},
 * {@code licenseURL}, {@code displayURL}, {@code modUrl}, {@code issueTrackerURL}.
 */
public class ForgeModDisplayInfo implements ModDisplayInfo {
    private static final Identifier BUILTIN_FORGE_ICON =
            Identifier.fromNamespaceAndPath(MapleModMenu.MOD_ID, "textures/gui/minecraftforge_icon.png");

    private final ModContainer container;
    private final IModInfo modInfo;

    public ForgeModDisplayInfo(ModContainer container) {
        this.container = container;
        this.modInfo = container.getModInfo();
    }

    @Override
    public String id() {
        return container.getModId();
    }

    @Override
    public Component displayName() {
        return Component.literal(modInfo.getDisplayName());
    }

    @Override
    public String version() {
        return modInfo.getVersion().toString();
    }

    @Override
    public Component authors() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return Component.literal("Mojang Studios");
        }
        return modInfo.getConfig().<String>getConfigElement("authors")
                .filter(s -> !s.isEmpty())
                .map(Component::literal)
                .orElseGet(Component::empty);
    }

    @Override
    public Component credits() {
        return modInfo.getConfig().<String>getConfigElement("credits")
                .filter(s -> !s.isEmpty())
                .map(Component::literal)
                .orElseGet(Component::empty);
    }

    @Override
    public Component description() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return Component.empty();
        }
        return Component.translatableWithFallback("neoforge.screen.mods.info.description." + id(), modInfo.getDescription());
    }

    @Override
    public Component license() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return Component.literal("Minecraft EULA").withStyle(style -> style
                    .withUnderlined(true)
                    .withClickEvent(new ClickEvent.OpenUrl(CommonLinks.EULA)));
        }
        MutableComponent licenseText = Component.literal(modInfo.getOwningFile().getLicense());
        Object rawUrl = modInfo.getOwningFile().getConfig().getConfigElement("licenseURL").orElse(null);
        if (rawUrl instanceof String licenseURL && !licenseURL.isBlank()) {
            URI uri = parseUri(licenseURL, "licenseURL");
            if (uri != null) {
                return licenseText.withStyle(style -> style
                        .withUnderlined(true)
                        .withClickEvent(new ClickEvent.OpenUrl(uri)));
            }
        }
        return licenseText;
    }

    @Override
    public @Nullable ImageResource banner() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return ImageResource.packAsset(LogoRenderer.MINECRAFT_LOGO);
        }
        Object rawBanner = modInfo.getConfig().getConfigElement("bannerFile")
                .or(() -> modInfo.getOwningFile().getConfig().getConfigElement("bannerFile"))
                .or(() -> modInfo.getLogoFile())
                .or(() -> modInfo.getOwningFile().getConfig().getConfigElement("logoFile"))
                .orElse(null);
        if (rawBanner instanceof String bannerFile && !bannerFile.isBlank()) {
            return convertPath(bannerFile);
        }
        return null;
    }

    @Override
    public @Nullable ImageResource icon() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return ImageResource.packRoot("vanilla", "pack.png");
        }
        Object rawIcon = modInfo.getConfig().getConfigElement("iconFile")
                .or(() -> modInfo.getOwningFile().getConfig().getConfigElement("iconFile"))
                .orElse(null);
        if (rawIcon instanceof String iconFile && !iconFile.isBlank()) {
            return convertPath(iconFile);
        }
        if (id().equals("forge")) {
            return ImageResource.packAsset(BUILTIN_FORGE_ICON);
        }
        return null;
    }

    public @Nullable ImageResource logoFallback() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return null;
        }
        Object rawLogo = modInfo.getLogoFile()
                .or(() -> modInfo.getOwningFile().getConfig().getConfigElement("logoFile"))
                .orElse(null);
        if (rawLogo instanceof String logoFile && !logoFile.isBlank()) {
            return convertPath(logoFile);
        }
        return null;
    }

    @Override
    public boolean iconBlur() {
        Optional<Boolean> configured = modInfo.getConfig().<Boolean>getConfigElement("iconBlur")
                .or(() -> modInfo.getOwningFile().getConfig().getConfigElement("iconBlur"));
        if (configured.isPresent()) {
            return configured.get();
        }
        return id().equals("forge");
    }

    @Override
    public @Nullable URI displayUrl() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return URI.create("https://minecraft.net");
        }
        return modInfo.getConfig().<String>getConfigElement("displayURL")
                .or(() -> modInfo.getConfig().getConfigElement("modUrl"))
                .map(raw -> parseUri(raw, "displayURL"))
                .orElse(null);
    }

    @Override
    public @Nullable URI issuesUrl() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return URI.create("https://bugs.mojang.com");
        }
        return modInfo.getConfig().<String>getConfigElement("issueTrackerURL")
                .or(() -> modInfo.getOwningFile().getConfig().getConfigElement("issueTrackerURL"))
                .map(raw -> parseUri(raw, "issueTrackerURL"))
                .orElse(null);
    }

    public ModContainer container() {
        return container;
    }

    private ImageResource convertPath(String path) {
        if (path.indexOf('#') > 0) {
            String[] split = path.split("#", 2);
            return ImageResource.packRoot(split[0], split[1]);
        }
        if (path.indexOf(Identifier.NAMESPACE_SEPARATOR) > 0) {
            Identifier parsed = Identifier.tryParse(path);
            if (parsed != null) {
                return ImageResource.packAsset(parsed);
            }
        }
        Optional<Path> filePath = Optional.ofNullable(modInfo.getOwningFile().getFile().findResource(path));
        if (filePath.isPresent()) {
            return ImageResource.nioPath(filePath.get(), id() + "[" + path + "]");
        }
        return ImageResource.packRoot("mod:" + id(), path);
    }

    private @Nullable URI parseUri(@Nullable String raw, String fieldName) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            URI uri = new URI(raw);
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                MapleModMenu.LOGGER.warn("Ignoring {} URI with unsupported scheme '{}' for mod ID {}", fieldName, raw, id());
                return null;
            }
            return uri;
        } catch (URISyntaxException e) {
            MapleModMenu.LOGGER.warn("Failed to parse {} URI '{}' for mod ID {}", fieldName, raw, id());
            return null;
        }
    }
}
