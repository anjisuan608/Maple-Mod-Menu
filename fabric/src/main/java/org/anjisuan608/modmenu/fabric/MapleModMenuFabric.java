package org.anjisuan608.modmenu.fabric;

import org.anjisuan608.modmenu.MapleModMenu;
import org.anjisuan608.modmenu.client.gui.ModListScreen;
import org.anjisuan608.modmenu.client.gui.TitleScreenButtonLayout;
import org.anjisuan608.modmenu.compat.WidgetCompat;
import java.lang.ref.WeakReference;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

import org.jspecify.annotations.Nullable;

public class MapleModMenuFabric implements ClientModInitializer {
    private static @Nullable WeakReference<Button> titleScreenModsButtonRef;

    public static @Nullable Button getTitleScreenModsButton() {
        return titleScreenModsButtonRef != null ? titleScreenModsButtonRef.get() : null;
    }
    @Override
    public void onInitializeClient() {
        FabricConfigManager.loadAndRegister();
        FabricModListPlatform platform = new FabricModListPlatform();
        MapleModMenu.setPlatform(platform);
        platform.triggerUpdateChecksOnStartup();

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen) {
                addTitleScreenButton(client, screen, scaledWidth, scaledHeight);
            } else if (screen instanceof PauseScreen) {
                addPauseScreenButton(client, screen, scaledWidth, scaledHeight);
            }
        });
    }

    private static void addTitleScreenButton(Minecraft client, Screen screen, int scaledWidth, int scaledHeight) {
        List<AbstractWidget> buttons = getScreenWidgets(screen);
        Button modsButton = TitleScreenButtonLayout.addModsButton(client, screen, buttons, scaledWidth, scaledHeight);
        if (modsButton != null) {
            buttons.add(modsButton);
            titleScreenModsButtonRef = new WeakReference<>(modsButton);
        } else {
            for (AbstractWidget widget : buttons) {
                if (widget instanceof Button button && TitleScreenButtonLayout.isModsButton(widget)) {
                    titleScreenModsButtonRef = new WeakReference<>(button);
                    break;
                }
            }
        }
    }

    private static void addPauseScreenButton(Minecraft client, Screen screen, int scaledWidth, int scaledHeight) {
        List<AbstractWidget> buttons = getScreenWidgets(screen);
        Button modsButton = TitleScreenButtonLayout.addModsButton(client, screen, buttons, scaledWidth, scaledHeight);
        if (modsButton != null) {
            buttons.add(modsButton);
        }
    }

    @SuppressWarnings("unchecked")
    private static List<AbstractWidget> getScreenWidgets(Screen screen) {
        try {
            return Screens.getWidgets(screen);
        } catch (NoSuchMethodError ignored) {
            try {
                java.lang.reflect.Method getButtons = Screens.class.getMethod("getButtons", Screen.class);
                return (List<AbstractWidget>) getButtons.invoke(null, screen);
            } catch (Throwable t) {
                MapleModMenu.LOGGER.error("Failed to retrieve screen widgets", t);
                return List.of();
            }
        }
    }
}
