package com.terraformersmc.modmenu.api;

import org.anjisuan608.modmenu.client.gui.ModListScreen;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Compatibility API contract matching Mod Menu's public entrypoint interface.
 */
public interface ModMenuApi {
    static Screen createModsScreen(Screen previous) {
        return ModListScreen.create(previous);
    }

    static Component createModsButtonText() {
        return Component.translatable("maplemodmenu.button.mods");
    }

    default ConfigScreenFactory<?> getModConfigScreenFactory() {
        return screen -> null;
    }

    default UpdateChecker getUpdateChecker() {
        return null;
    }

    default Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
        return Map.of();
    }

    default Map<String, UpdateChecker> getProvidedUpdateCheckers() {
        return Map.of();
    }

    default void attachModpackBadges(Consumer<String> consumer) {}
}
