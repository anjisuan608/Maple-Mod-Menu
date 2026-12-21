package org.anjisuan608.modmenu.forge;

import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.anjisuan608.modmenu.client.gui.MapleModMenuConfigScreen;
import org.anjisuan608.modmenu.config.MapleModMenuConfig;
import org.jspecify.annotations.Nullable;

/**
 * TOML-backed client configuration manager for Forge ({@code config/maplemodmenu-client.toml}).
 */
public final class ForgeConfigManager implements MapleModMenuConfig {
    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.BooleanValue USE_LOGO_AS_ICON_FALLBACK;
    private static final ForgeConfigSpec.IntValue MAX_LOGO_FILE_SIZE_BYTES;
    private static final ForgeConfigSpec.IntValue MAX_LOGO_DIMENSION;
    private static final ForgeConfigSpec.BooleanValue REQUIRE_SQUARE_LOGO;
    private static final ForgeConfigSpec.DoubleValue MAX_LOGO_ASPECT_RATIO;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("iconFallback");

        USE_LOGO_AS_ICON_FALLBACK = builder
                .comment("Use a mod's logoFile as its mod list icon when iconFile is not specified and the image meets size/dimension requirements.")
                .define("useLogoAsIconFallback", DEFAULT_USE_LOGO_AS_ICON_FALLBACK);

        MAX_LOGO_FILE_SIZE_BYTES = builder
                .comment("Maximum allowed file size (in bytes) for a logoFile to be used as an icon.")
                .defineInRange("maxLogoFileSizeBytes", DEFAULT_MAX_LOGO_FILE_SIZE_BYTES, 1024, 10 * 1024 * 1024);

        MAX_LOGO_DIMENSION = builder
                .comment("Maximum allowed width and height (in pixels) for a logoFile to be used as an icon.")
                .defineInRange("maxLogoDimension", DEFAULT_MAX_LOGO_DIMENSION, 16, 4096);

        REQUIRE_SQUARE_LOGO = builder
                .comment("Whether a logoFile must be strictly square (width == height) to be used as an icon.")
                .define("requireSquareLogo", DEFAULT_REQUIRE_SQUARE_LOGO);

        MAX_LOGO_ASPECT_RATIO = builder
                .comment("Maximum allowed aspect ratio (max(width/height, height/width)) when requireSquareLogo is false.")
                .defineInRange("maxLogoAspectRatio", DEFAULT_MAX_LOGO_ASPECT_RATIO, 1.0, 8.0);

        builder.pop();

        SPEC = builder.build();
    }

    private ForgeConfigManager() {}

    public static void register(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.CLIENT, SPEC, "maplemodmenu-client.toml");
        MapleModMenuConfig.set(new ForgeConfigManager());
    }

    public static Screen createConfigScreen(@Nullable Screen parent) {
        return new MapleModMenuConfigScreen(parent, values -> {
            USE_LOGO_AS_ICON_FALLBACK.set(values.useLogoAsIconFallback());
            MAX_LOGO_FILE_SIZE_BYTES.set(values.maxLogoFileSizeBytes());
            MAX_LOGO_DIMENSION.set(values.maxLogoDimension());
            REQUIRE_SQUARE_LOGO.set(values.requireSquareLogo());
            MAX_LOGO_ASPECT_RATIO.set(values.maxLogoAspectRatio());
            SPEC.save();
        });
    }

    @Override
    public boolean useLogoAsIconFallback() {
        return SPEC.isLoaded() ? USE_LOGO_AS_ICON_FALLBACK.get() : DEFAULT_USE_LOGO_AS_ICON_FALLBACK;
    }

    @Override
    public int maxLogoFileSizeBytes() {
        return SPEC.isLoaded() ? MAX_LOGO_FILE_SIZE_BYTES.get() : DEFAULT_MAX_LOGO_FILE_SIZE_BYTES;
    }

    @Override
    public int maxLogoDimension() {
        return SPEC.isLoaded() ? MAX_LOGO_DIMENSION.get() : DEFAULT_MAX_LOGO_DIMENSION;
    }

    @Override
    public boolean requireSquareLogo() {
        return SPEC.isLoaded() ? REQUIRE_SQUARE_LOGO.get() : DEFAULT_REQUIRE_SQUARE_LOGO;
    }

    @Override
    public double maxLogoAspectRatio() {
        return SPEC.isLoaded() ? MAX_LOGO_ASPECT_RATIO.get() : DEFAULT_MAX_LOGO_ASPECT_RATIO;
    }
}
