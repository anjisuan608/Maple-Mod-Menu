package org.anjisuan608.modmenu.forge;

import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.jspecify.annotations.Nullable;

/**
 * TOML-backed client configuration manager for Forge ({@code config/maplemodmenu-client.toml}).
 * Contains Forge-exclusive {@code iconFile} / {@code logoFile} fallback settings.
 */
public final class ForgeConfigManager {
    public static final boolean DEFAULT_PIN_UPDATES_TO_TOP = false;
    public static final boolean DEFAULT_REMEMBER_SEARCH_QUERY = true;
    public static final boolean DEFAULT_USE_LOGO_AS_ICON_FALLBACK = true;
    public static final int DEFAULT_MAX_LOGO_FILE_SIZE_BYTES = 262_144; // 256 KiB
    public static final int DEFAULT_MAX_LOGO_DIMENSION = 512;
    public static final boolean DEFAULT_REQUIRE_SQUARE_LOGO = false;
    public static final double DEFAULT_MAX_LOGO_ASPECT_RATIO = 2.0;

    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.BooleanValue PIN_UPDATES_TO_TOP;
    private static final ForgeConfigSpec.BooleanValue REMEMBER_SEARCH_QUERY;
    private static final ForgeConfigSpec.BooleanValue USE_LOGO_AS_ICON_FALLBACK;
    private static final ForgeConfigSpec.IntValue MAX_LOGO_FILE_SIZE_BYTES;
    private static final ForgeConfigSpec.IntValue MAX_LOGO_DIMENSION;
    private static final ForgeConfigSpec.BooleanValue REQUIRE_SQUARE_LOGO;
    private static final ForgeConfigSpec.DoubleValue MAX_LOGO_ASPECT_RATIO;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("general");

        PIN_UPDATES_TO_TOP = builder
                .comment("Show mods with available updates at the top of the mod list with a dark green background.")
                .define("pinUpdatesToTop", DEFAULT_PIN_UPDATES_TO_TOP);

        REMEMBER_SEARCH_QUERY = builder
                .comment("Remember the last search box query in memory while the game is running.")
                .define("rememberSearchQuery", DEFAULT_REMEMBER_SEARCH_QUERY);

        builder.pop();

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
    }

    public static Screen createConfigScreen(@Nullable Screen parent) {
        return new ForgeConfigScreen(parent, values -> {
            PIN_UPDATES_TO_TOP.set(values.pinUpdatesToTop());
            REMEMBER_SEARCH_QUERY.set(values.rememberSearchQuery());
            USE_LOGO_AS_ICON_FALLBACK.set(values.useLogoAsIconFallback());
            MAX_LOGO_FILE_SIZE_BYTES.set(values.maxLogoFileSizeBytes());
            MAX_LOGO_DIMENSION.set(values.maxLogoDimension());
            REQUIRE_SQUARE_LOGO.set(values.requireSquareLogo());
            MAX_LOGO_ASPECT_RATIO.set(values.maxLogoAspectRatio());
            SPEC.save();
        });
    }

    public static boolean pinUpdatesToTop() {
        return SPEC.isLoaded() ? PIN_UPDATES_TO_TOP.get() : DEFAULT_PIN_UPDATES_TO_TOP;
    }

    public static boolean rememberSearchQuery() {
        return SPEC.isLoaded() ? REMEMBER_SEARCH_QUERY.get() : DEFAULT_REMEMBER_SEARCH_QUERY;
    }

    public static boolean useLogoAsIconFallback() {
        return SPEC.isLoaded() ? USE_LOGO_AS_ICON_FALLBACK.get() : DEFAULT_USE_LOGO_AS_ICON_FALLBACK;
    }

    public static int maxLogoFileSizeBytes() {
        return SPEC.isLoaded() ? MAX_LOGO_FILE_SIZE_BYTES.get() : DEFAULT_MAX_LOGO_FILE_SIZE_BYTES;
    }

    public static int maxLogoDimension() {
        return SPEC.isLoaded() ? MAX_LOGO_DIMENSION.get() : DEFAULT_MAX_LOGO_DIMENSION;
    }

    public static boolean requireSquareLogo() {
        return SPEC.isLoaded() ? REQUIRE_SQUARE_LOGO.get() : DEFAULT_REQUIRE_SQUARE_LOGO;
    }

    public static double maxLogoAspectRatio() {
        return SPEC.isLoaded() ? MAX_LOGO_ASPECT_RATIO.get() : DEFAULT_MAX_LOGO_ASPECT_RATIO;
    }
}
