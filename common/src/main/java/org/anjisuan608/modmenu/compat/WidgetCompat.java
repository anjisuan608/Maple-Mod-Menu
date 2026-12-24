package org.anjisuan608.modmenu.compat;

import org.anjisuan608.modmenu.MapleModMenu;
import java.io.File;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import org.jspecify.annotations.Nullable;

/**
 * Runtime compatibility bridge for widget visibility, screen switching, logo rendering,
 * and platform file opening across Minecraft 26.1 ~ 26.4.1.
 */
public final class WidgetCompat {
    private static final @Nullable Method SET_VISIBLE_METHOD;
    private static final @Nullable Field VISIBLE_FIELD;

    private static final @Nullable Method BLAZE3D_OPEN_PATH;
    private static final @Nullable Method UTIL_GET_PLATFORM;
    private static final @Nullable Method PLATFORM_OPEN_PATH;
    private static final @Nullable Method PLATFORM_OPEN_FILE;

    private static final @Nullable Field MINECRAFT_GUI_FIELD;
    private static final @Nullable Method GUI_SET_SCREEN_METHOD;
    private static final @Nullable Method MINECRAFT_SET_SCREEN_METHOD;

    private static final @Nullable Method LOGO_EXTRACT_3;
    private static final @Nullable Method LOGO_EXTRACT_4;
    private static final @Nullable MethodHandle MOUSE_IS_LEFT;
    private static final int LEFT_MOUSE_BUTTON;

    static {
        Method setVisible = null;
        Field visibleField = null;
        try {
            setVisible = AbstractWidget.class.getMethod("setVisible", boolean.class);
        } catch (NoSuchMethodException ignored) {
            try {
                visibleField = AbstractWidget.class.getField("visible");
            } catch (NoSuchFieldException ignored2) {
            }
        }
        SET_VISIBLE_METHOD = setVisible;
        VISIBLE_FIELD = visibleField;

        Method blazeOpenPath = null;
        try {
            Class<?> blaze3d = Class.forName("com.mojang.blaze3d.Blaze3D");
            blazeOpenPath = blaze3d.getMethod("openPath", Path.class);
        } catch (Throwable ignored) {
        }
        BLAZE3D_OPEN_PATH = blazeOpenPath;

        Method utilGetPlatform = null;
        Method platformOpenPath = null;
        Method platformOpenFile = null;
        try {
            Class<?> utilClass = Class.forName("net.minecraft.util.Util");
            utilGetPlatform = utilClass.getMethod("getPlatform");
            Class<?> osClass = utilGetPlatform.getReturnType();
            try {
                platformOpenPath = osClass.getMethod("openPath", Path.class);
            } catch (NoSuchMethodException ignored) {
            }
            try {
                platformOpenFile = osClass.getMethod("openFile", File.class);
            } catch (NoSuchMethodException ignored) {
            }
        } catch (Throwable ignored) {
        }
        UTIL_GET_PLATFORM = utilGetPlatform;
        PLATFORM_OPEN_PATH = platformOpenPath;
        PLATFORM_OPEN_FILE = platformOpenFile;

        Field guiField = null;
        Method guiSetScreen = null;
        Method mcSetScreen = null;
        try {
            guiField = Minecraft.class.getField("gui");
            guiSetScreen = guiField.getType().getMethod("setScreen", Screen.class);
        } catch (Throwable ignored) {
            try {
                mcSetScreen = Minecraft.class.getMethod("setScreen", Screen.class);
            } catch (Throwable ignored2) {
            }
        }
        MINECRAFT_GUI_FIELD = guiField;
        GUI_SET_SCREEN_METHOD = guiSetScreen;
        MINECRAFT_SET_SCREEN_METHOD = mcSetScreen;

        Method logo4 = null;
        Method logo3 = null;
        try {
            logo4 = LogoRenderer.class.getMethod("extractRenderState", GuiGraphicsExtractor.class, int.class, float.class, int.class);
        } catch (Throwable ignored) {
            try {
                logo3 = LogoRenderer.class.getMethod("extractRenderState", GuiGraphicsExtractor.class, int.class, float.class);
            } catch (Throwable ignored2) {
            }
        }
        LOGO_EXTRACT_4 = logo4;
        LOGO_EXTRACT_3 = logo3;

        MethodHandle mouseIsLeft = null;
        try {
            Method m = MouseButtonEvent.class.getMethod("isLeftMouse");
            mouseIsLeft = MethodHandles.lookup().unreflect(m);
        } catch (Throwable ignored) {
        }
        MOUSE_IS_LEFT = mouseIsLeft;

        int leftButton = 0;
        try {
            Class<?> inputConstants = Class.forName("com.mojang.blaze3d.platform.InputConstants");
            leftButton = inputConstants.getField("MOUSE_BUTTON_LEFT").getInt(null);
        } catch (Throwable ignored) {
        }
        LEFT_MOUSE_BUTTON = leftButton;
    }

    public static boolean isLeftMouse(MouseButtonEvent event) {
        if (MOUSE_IS_LEFT != null) {
            try {
                return (boolean) MOUSE_IS_LEFT.invoke(event);
            } catch (Throwable ignored) {
            }
        }
        return event.button() == LEFT_MOUSE_BUTTON;
    }

    public static @Nullable Screen createOptionsScreen(Minecraft minecraft, Screen parent) {
        try {
            Class<?> optionsScreenClass = Class.forName("net.minecraft.client.gui.screens.options.OptionsScreen");
            Class<?> optionsClass = minecraft.options.getClass();
            try {
                return (Screen) optionsScreenClass.getConstructor(Screen.class, optionsClass)
                        .newInstance(parent, minecraft.options);
            } catch (NoSuchMethodException ignored) {
                return (Screen) optionsScreenClass.getConstructor(Screen.class, optionsClass, boolean.class)
                        .newInstance(parent, minecraft.options, minecraft.level != null);
            }
        } catch (Throwable t) {
            MapleModMenu.LOGGER.error("Failed to create Minecraft OptionsScreen", t);
            return null;
        }
    }

    private WidgetCompat() {}

    public static void setVisible(AbstractWidget widget, boolean visible) {
        try {
            if (SET_VISIBLE_METHOD != null) {
                SET_VISIBLE_METHOD.invoke(widget, visible);
                return;
            }
            if (VISIBLE_FIELD != null) {
                VISIBLE_FIELD.setBoolean(widget, visible);
            }
        } catch (Throwable t) {
            MapleModMenu.LOGGER.debug("Failed to toggle widget visibility", t);
        }
    }

    public static void openPath(Path path) {
        try {
            if (BLAZE3D_OPEN_PATH != null) {
                BLAZE3D_OPEN_PATH.invoke(null, path);
                return;
            }
            if (UTIL_GET_PLATFORM != null && PLATFORM_OPEN_PATH != null) {
                Object platform = UTIL_GET_PLATFORM.invoke(null);
                PLATFORM_OPEN_PATH.invoke(platform, path);
                return;
            }
            if (UTIL_GET_PLATFORM != null && PLATFORM_OPEN_FILE != null) {
                Object platform = UTIL_GET_PLATFORM.invoke(null);
                PLATFORM_OPEN_FILE.invoke(platform, path.toFile());
            }
        } catch (Throwable t) {
            MapleModMenu.LOGGER.warn("Failed to open path {}", path, t);
        }
    }

    public static void setScreen(Minecraft minecraft, @Nullable Screen screen) {
        try {
            if (MINECRAFT_GUI_FIELD != null && GUI_SET_SCREEN_METHOD != null) {
                Object gui = MINECRAFT_GUI_FIELD.get(minecraft);
                GUI_SET_SCREEN_METHOD.invoke(gui, screen);
                return;
            }
            if (MINECRAFT_SET_SCREEN_METHOD != null) {
                MINECRAFT_SET_SCREEN_METHOD.invoke(minecraft, screen);
            }
        } catch (Throwable t) {
            MapleModMenu.LOGGER.error("Failed to switch screen to {}", screen, t);
        }
    }

    public static void renderMinecraftLogo(LogoRenderer logoRenderer, GuiGraphicsExtractor graphics, int width, float transparency, int y) {
        try {
            if (LOGO_EXTRACT_4 != null) {
                LOGO_EXTRACT_4.invoke(logoRenderer, graphics, width, transparency, y);
                return;
            }
            if (LOGO_EXTRACT_3 != null) {
                LOGO_EXTRACT_3.invoke(logoRenderer, graphics, width, transparency);
            }
        } catch (Throwable t) {
            MapleModMenu.LOGGER.debug("Failed to render Minecraft logo", t);
        }
    }
}
