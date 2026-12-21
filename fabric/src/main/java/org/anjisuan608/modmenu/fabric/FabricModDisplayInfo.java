package org.anjisuan608.modmenu.fabric;

import org.anjisuan608.modmenu.MapleModMenu;
import org.anjisuan608.modmenu.api.ImageResource;
import org.anjisuan608.modmenu.api.ModDisplayInfo;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Optional;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ContactInformation;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.Person;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.CommonLinks;
import org.jspecify.annotations.Nullable;

/**
 * {@link ModDisplayInfo} backed by Fabric's {@code fabric.mod.json} metadata,
 * with full compatibility for Mod Menu's metadata fields ({@code contact.homepage},
 * {@code contact.issues}, {@code custom.modmenu.*}, {@code modmenu.descriptionTranslation.*}).
 */
public class FabricModDisplayInfo implements ModDisplayInfo {
    private static final int PREFERRED_ICON_SIZE = 64;
    private final ModContainer container;
    private final ModMetadata metadata;

    public FabricModDisplayInfo(ModContainer container) {
        this.container = container;
        this.metadata = container.getMetadata();
    }

    @Override
    public String id() {
        return metadata.getId();
    }

    @Override
    public Component displayName() {
        String name = metadata.getName();
        return Component.literal(name == null || name.isEmpty() ? id() : name);
    }

    @Override
    public String version() {
        return metadata.getVersion().getFriendlyString();
    }

    @Override
    public Component authors() {
        return joinPeople(metadata.getAuthors());
    }

    @Override
    public Component credits() {
        return joinPeople(metadata.getContributors());
    }

    private static Component joinPeople(Collection<Person> people) {
        if (people.isEmpty()) {
            return Component.empty();
        }
        String joined = people.stream()
                .map(Person::getName)
                .filter(name -> name != null && !name.isBlank())
                .collect(Collectors.joining(", "));
        return joined.isEmpty() ? Component.empty() : Component.literal(joined);
    }

    @Override
    public Component description() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE) && (metadata.getDescription() == null || metadata.getDescription().isEmpty())) {
            return Component.empty();
        }
        Language lang = Language.getInstance();
        String nfKey = "neoforge.screen.mods.info.description." + id();
        if (lang.has(nfKey)) {
            return Component.translatable(nfKey);
        }
        String mmKey = "modmenu.descriptionTranslation." + id();
        if (lang.has(mmKey)) {
            return Component.translatable(mmKey);
        }
        String desc = metadata.getDescription();
        return desc == null || desc.isEmpty() ? Component.empty() : Component.literal(desc);
    }

    @Override
    public Component license() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return Component.literal("Minecraft EULA").withStyle(style -> style
                    .withUnderlined(true)
                    .withClickEvent(new ClickEvent.OpenUrl(CommonLinks.EULA)));
        }
        Collection<String> licenses = metadata.getLicense();
        String licenseStr = licenses.isEmpty() ? "" : String.join(", ", licenses);
        MutableComponent licenseText = Component.literal(licenseStr);

        URI licenseUrl = parseUri(getCustomString("maplemodmenu", "licenseURL")
                .or(() -> getCustomString("modmenu", "license_url"))
                .orElse(null), "licenseURL");
        if (licenseUrl != null) {
            return licenseText.withStyle(style -> style
                    .withUnderlined(true)
                    .withClickEvent(new ClickEvent.OpenUrl(licenseUrl)));
        }
        return licenseText;
    }

    @Override
    public @Nullable ImageResource banner() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return ImageResource.packAsset(LogoRenderer.MINECRAFT_LOGO);
        }
        Optional<String> bannerPath = getCustomString("maplemodmenu", "bannerFile")
                .or(() -> getCustomString("maplemodmenu", "banner"))
                .or(() -> getCustomString("modmenu", "banner"));
        return bannerPath.map(this::resolveImage).orElse(null);
    }

    @Override
    public @Nullable ImageResource icon() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return ImageResource.packRoot("vanilla", "pack.png");
        }
        Optional<String> iconPath = getCustomString("maplemodmenu", "iconFile")
                .or(() -> metadata.getIconPath(PREFERRED_ICON_SIZE));
        return iconPath.map(this::resolveImage).orElse(null);
    }

    @Override
    public @Nullable ImageResource logoFallback() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return null;
        }
        Optional<String> logoPath = getCustomString("maplemodmenu", "logoFile")
                .or(() -> getCustomString("modmenu", "logo"));
        return logoPath.map(this::resolveImage).orElse(null);
    }

    @Override
    public boolean iconBlur() {
        return getCustomBoolean("maplemodmenu", "iconBlur").orElse(false);
    }

    @Override
    public @Nullable URI displayUrl() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return URI.create("https://minecraft.net");
        }
        ContactInformation contact = metadata.getContact();
        return contact.get("homepage")
                .map(url -> parseUri(url, "homepage"))
                .orElse(null);
    }

    @Override
    public @Nullable URI issuesUrl() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return URI.create("https://bugs.mojang.com");
        }
        ContactInformation contact = metadata.getContact();
        return contact.get("issues")
                .map(url -> parseUri(url, "issues"))
                .orElse(null);
    }

    private @Nullable ImageResource resolveImage(String path) {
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
        Optional<Path> found = container.findPath(path);
        if (found.isPresent()) {
            return ImageResource.nioPath(found.get(), id() + "[" + path + "]");
        }
        return ImageResource.packRoot(id(), path);
    }

    private Optional<String> getCustomString(String namespace, String key) {
        if (!metadata.containsCustomValue(namespace)) {
            return Optional.empty();
        }
        CustomValue nsValue = metadata.getCustomValue(namespace);
        if (nsValue.getType() != CustomValue.CvType.OBJECT) {
            return Optional.empty();
        }
        CustomValue value = nsValue.getAsObject().get(key);
        if (value == null || value.getType() != CustomValue.CvType.STRING) {
            return Optional.empty();
        }
        String str = value.getAsString();
        return str.isEmpty() ? Optional.empty() : Optional.of(str);
    }

    private Optional<Boolean> getCustomBoolean(String namespace, String key) {
        if (!metadata.containsCustomValue(namespace)) {
            return Optional.empty();
        }
        CustomValue nsValue = metadata.getCustomValue(namespace);
        if (nsValue.getType() != CustomValue.CvType.OBJECT) {
            return Optional.empty();
        }
        CustomValue value = nsValue.getAsObject().get(key);
        if (value == null || value.getType() != CustomValue.CvType.BOOLEAN) {
            return Optional.empty();
        }
        return Optional.of(value.getAsBoolean());
    }

    private @Nullable URI parseUri(@Nullable String raw, String fieldName) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            URI uri = new URI(raw);
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                return null;
            }
            return uri;
        } catch (URISyntaxException e) {
            MapleModMenu.LOGGER.warn("Invalid {} URI '{}' for mod ID {}", fieldName, raw, id());
            return null;
        }
    }
}
