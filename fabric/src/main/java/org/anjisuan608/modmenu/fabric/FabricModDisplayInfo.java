package org.anjisuan608.modmenu.fabric;

import org.anjisuan608.modmenu.MapleModMenu;
import org.anjisuan608.modmenu.api.ImageResource;
import org.anjisuan608.modmenu.api.ModBadge;
import org.anjisuan608.modmenu.api.ModDisplayInfo;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ContactInformation;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModEnvironment;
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
    private static final String JAVA_ID = "java";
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
        if (FabricConfigManager.get().translateModNames()) {
            Language lang = Language.getInstance();
            String nfKey = "neoforge.screen.mods.info.name." + id();
            if (lang.has(nfKey)) {
                return Component.translatable(nfKey);
            }
            String mmKey = "modmenu.nameTranslation." + id();
            if (lang.has(mmKey)) {
                return Component.translatable(mmKey);
            }
        }
        String name = metadata.getName();
        return Component.literal(name == null || name.isEmpty() ? id() : name);
    }

    @Override
    public String version() {
        if (id().equals(JAVA_ID)) {
            String javaVersion = System.getProperty("java.version");
            if (javaVersion != null && !javaVersion.isBlank()) {
                return javaVersion;
            }
        }
        return metadata.getVersion().getFriendlyString();
    }

    @Override
    public Component authors() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return Component.literal("Mojang Studios");
        }
        if (id().equals(JAVA_ID)) {
            String vendor = System.getProperty("java.vendor");
            return (vendor == null || vendor.isBlank()) ? Component.empty() : Component.literal(vendor);
        }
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
        Component base = resolveBaseDescription();
        if (id().equals(JAVA_ID)) {
            String distName = metadata.getName();
            if (distName == null || distName.isEmpty()) {
                distName = id();
            }
            Component runningLine = Component.translatable("modmenu.javaDistributionName", distName);
            if (base.getString().isEmpty()) {
                return runningLine;
            }
            return base.copy().append("\n").append(runningLine);
        }
        return base;
    }

    private Component resolveBaseDescription() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE) && (metadata.getDescription() == null || metadata.getDescription().isEmpty())) {
            return Component.empty();
        }
        if (FabricConfigManager.get().translateModDescriptions()) {
            Language lang = Language.getInstance();
            String nfKey = "neoforge.screen.mods.info.description." + id();
            if (lang.has(nfKey)) {
                return Component.translatable(nfKey);
            }
            String mmKey = "modmenu.descriptionTranslation." + id();
            if (lang.has(mmKey)) {
                return Component.translatable(mmKey);
            }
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
        if (bannerPath.isPresent()) {
            return resolveImage(bannerPath.get());
        }
        return FabricConfigManager.get().useIconAsBannerFallback() ? icon() : null;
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
    public boolean iconBlur() {
        return getCustomBoolean("maplemodmenu", "iconBlur").orElse(false);
    }

    @Override
    public @Nullable URI displayUrl() {
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            return URI.create("https://minecraft.net");
        }
        if (id().equals(JAVA_ID)) {
            return parseUri(System.getProperty("java.vendor.url"), "java.vendor.url");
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

    @Override
    public boolean isLibrary() {
        if (id().equals("fabric-api")) {
            return true;
        }
        if (metadata.containsCustomValue("fabric-api:module-lifecycle")
                || metadata.containsCustomValue("fabric-loom:generated")) {
            return true;
        }
        if (metadata.containsCustomValue("modmenu")) {
            CustomValue mm = metadata.getCustomValue("modmenu");
            if (mm.getType() == CustomValue.CvType.OBJECT) {
                CustomValue badgesVal = mm.getAsObject().get("badges");
                if (badgesVal != null && badgesVal.getType() == CustomValue.CvType.ARRAY) {
                    for (CustomValue entry : badgesVal.getAsArray()) {
                        if (entry.getType() == CustomValue.CvType.STRING
                                && "library".equalsIgnoreCase(entry.getAsString())) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    @Override
    public boolean isBuiltin() {
        return FabricModListPlatform.isBuiltinMod(id());
    }

    public boolean isHidden() {
        if (metadata.containsCustomValue("fabric-loom:generated")) {
            return true;
        }
        return getCustomBoolean("modmenu", "hidden").orElse(false);
    }

    @Override
    public List<ModBadge> badges() {
        List<ModBadge> result = new ArrayList<>(2);
        if (id().equals(Identifier.DEFAULT_NAMESPACE)) {
            result.add(ModBadge.MINECRAFT);
            return result;
        }
        if (id().equals(JAVA_ID)) {
            result.add(ModBadge.JVM);
            return result;
        }
        if (id().equals("fabricloader") || id().equals("quilt_loader")) {
            result.add(ModBadge.LOADER);
            return result;
        }
        if (isLibrary()) {
            result.add(ModBadge.LIBRARY);
        }
        if (metadata.getEnvironment() == ModEnvironment.CLIENT) {
            result.add(ModBadge.CLIENT);
        }
        return result;
    }

    @Override
    public @Nullable String parentId() {
        if (metadata.containsCustomValue("modmenu")) {
            CustomValue mm = metadata.getCustomValue("modmenu");
            if (mm.getType() == CustomValue.CvType.OBJECT) {
                CustomValue parentVal = mm.getAsObject().get("parent");
                if (parentVal != null) {
                    String resolved = null;
                    if (parentVal.getType() == CustomValue.CvType.STRING) {
                        resolved = parentVal.getAsString();
                    } else if (parentVal.getType() == CustomValue.CvType.OBJECT) {
                        CustomValue idVal = parentVal.getAsObject().get("id");
                        if (idVal != null && idVal.getType() == CustomValue.CvType.STRING) {
                            resolved = idVal.getAsString();
                        }
                    }
                    if (resolved != null && !resolved.isBlank() && !resolved.equals(id())) {
                        return resolved;
                    }
                }
            }
        }
        if (metadata.containsCustomValue("fabric-api:module-lifecycle") && !id().equals("fabric-api")) {
            return "fabric-api";
        }
        // Fallback: treat nested Jar-in-Jar sub-mods (e.g. bundled common/library jars) as children of their containing mod
        Optional<ModContainer> containing = container.getContainingMod();
        if (containing.isPresent()) {
            String containingId = containing.get().getMetadata().getId();
            if (containingId != null && !containingId.isBlank() && !containingId.equals(id())) {
                return containingId;
            }
        }
        return null;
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
