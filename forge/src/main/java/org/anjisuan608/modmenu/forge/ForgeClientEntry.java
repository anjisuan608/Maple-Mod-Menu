package org.anjisuan608.modmenu.forge;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.anjisuan608.modmenu.MapleModMenu;
import org.anjisuan608.modmenu.client.gui.ModListScreen;
import org.anjisuan608.modmenu.client.gui.TitleScreenButtonLayout;

/**
 * Isolated client-only initializer for Forge so dedicated servers never load client classes.
 */
final class ForgeClientEntry {
    private ForgeClientEntry() {}

    static void init(FMLJavaModLoadingContext context) {
        ForgeConfigManager.register(context);
        context.registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((_, parent) -> ForgeConfigManager.createConfigScreen(parent))
        );
        MapleModMenu.setPlatform(new ForgeModListPlatform());
        ScreenEvent.Opening.BUS.addListener(ForgeClientEntry::onScreenOpening);
        ScreenEvent.Init.Post.BUS.addListener(ForgeClientEntry::onScreenInitPost);
    }

    private static void onScreenOpening(ScreenEvent.Opening event) {
        Screen newScreen = event.getNewScreen();
        if (newScreen != null && newScreen.getClass().getName().equals("net.minecraftforge.client.gui.ModListScreen")) {
            Screen parent = extractLastScreen(newScreen);
            if (parent == null) {
                parent = event.getCurrentScreen();
            }
            event.setNewScreen(ModListScreen.create(parent));
        }
    }

    private static void onScreenInitPost(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (!(screen instanceof TitleScreen) && !(screen instanceof PauseScreen)) {
            return;
        }

        List<AbstractWidget> widgets = new ArrayList<>();
        AbstractWidget removedForgeMods = null;
        for (GuiEventListener listener : event.getListenersList()) {
            if (listener instanceof AbstractWidget widget) {
                if (TitleScreenButtonLayout.isForgeModsButton(widget)) {
                    removedForgeMods = widget;
                } else {
                    widgets.add(widget);
                }
            }
        }

        if (removedForgeMods != null) {
            event.removeListener(removedForgeMods);
            // If Forge shrunk a sibling button (e.g. Realms on TitleScreen) to share the row with Mods, restore its full width
            int removedY = removedForgeMods.getY();
            if (screen instanceof TitleScreen) {
                for (AbstractWidget widget : widgets) {
                    if (Math.abs(widget.getY() - removedY) <= 2 && widget.getWidth() > 20 && widget.getWidth() <= 100) {
                        widget.setWidth(200);
                        widget.setX((screen.width - 200) / 2);
                    }
                }
            }
        }

        Button modsButton = TitleScreenButtonLayout.addModsButton(
                Minecraft.getInstance(),
                screen,
                widgets,
                screen.width,
                screen.height
        );
        if (modsButton != null) {
            event.addListener(modsButton);
        }
    }

    private static Screen extractLastScreen(Screen forgeModListScreen) {
        try {
            Field lastScreen = forgeModListScreen.getClass().getDeclaredField("parentScreen");
            lastScreen.setAccessible(true);
            Object val = lastScreen.get(forgeModListScreen);
            if (val instanceof Screen s) {
                return s;
            }
        } catch (Throwable ignored) {
        }
        return Minecraft.getInstance().gui.screen();
    }
}
