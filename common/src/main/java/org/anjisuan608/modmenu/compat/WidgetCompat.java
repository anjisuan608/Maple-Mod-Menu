package org.anjisuan608.modmenu.compat;

import org.anjisuan608.modmenu.MapleModMenu;
import java.io.File;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.narration.NarrationSupplier;
import net.minecraft.client.gui.narration.NarrationThunk;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Runtime compatibility bridge for widget visibility, screen switching, logo rendering,
 * and platform file opening across Minecraft 26.1 ~ 26.4.1.
 */
public final class WidgetCompat {
    private static final @Nullable Method SET_VISIBLE_METHOD;
    private static final @Nullable Method IS_VISIBLE_METHOD;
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
    private static final @Nullable MethodHandle MOUSE_IS_RIGHT;
    private static final int LEFT_MOUSE_BUTTON;
    private static final int RIGHT_MOUSE_BUTTON;
    private static final @Nullable MethodHandle KEY_SHORTCUT;
    private static final int KEY_F;
    private static final @Nullable Object NARRATION_TRIGGER_SYSTEM;

    static {
        Method setVisible = null;
        Method isVisible = null;
        Field visibleField = null;
        try {
            setVisible = AbstractWidget.class.getMethod("setVisible", boolean.class);
        } catch (NoSuchMethodException ignored) {
        }
        try {
            isVisible = AbstractWidget.class.getMethod("isVisible");
        } catch (NoSuchMethodException ignored) {
        }
        if (setVisible == null || isVisible == null) {
            try {
                visibleField = AbstractWidget.class.getField("visible");
            } catch (NoSuchFieldException ignored) {
            }
        }
        SET_VISIBLE_METHOD = setVisible;
        IS_VISIBLE_METHOD = isVisible;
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

        MethodHandle mouseIsRight = null;
        try {
            Method m = MouseButtonEvent.class.getMethod("isRightMouse");
            mouseIsRight = MethodHandles.lookup().unreflect(m);
        } catch (Throwable ignored) {
        }
        MOUSE_IS_RIGHT = mouseIsRight;

        int leftButton = 0;
        int rightButton = 1;
        try {
            Class<?> inputConstants = Class.forName("com.mojang.blaze3d.platform.InputConstants");
            leftButton = inputConstants.getField("MOUSE_BUTTON_LEFT").getInt(null);
            rightButton = inputConstants.getField("MOUSE_BUTTON_RIGHT").getInt(null);
        } catch (Throwable ignored) {
        }
        LEFT_MOUSE_BUTTON = leftButton;
        RIGHT_MOUSE_BUTTON = rightButton;

        MethodHandle keyShortcut = null;
        try {
            Method m = KeyEvent.class.getMethod("shortcutKey");
            keyShortcut = MethodHandles.lookup().unreflect(m);
        } catch (Throwable ignored) {
        }
        KEY_SHORTCUT = keyShortcut;

        int keyF = 'f';
        try {
            Class<?> inputConstants = Class.forName("com.mojang.blaze3d.platform.InputConstants");
            keyF = inputConstants.getField("KEY_F").getInt(null);
        } catch (Throwable ignored) {
        }
        KEY_F = keyF;

        Object triggerSystem = null;
        try {
            Class<?> triggerClass = Class.forName("net.minecraft.client.gui.narration.NarrationTrigger");
            triggerSystem = triggerClass.getField("SYSTEM").get(null);
        } catch (Throwable ignored) {
        }
        NARRATION_TRIGGER_SYSTEM = triggerSystem;
    }

    public static boolean isCopyShortcut(KeyEvent event) {
        return event.isCopy();
    }

    public static boolean isFindShortcut(KeyEvent event) {
        if (!event.hasControlDownWithQuirk() || event.hasShiftDown() || event.hasAltDown()) {
            return false;
        }
        int key = event.input();
        if (KEY_SHORTCUT != null) {
            try {
                key = (int) KEY_SHORTCUT.invoke(event);
            } catch (Throwable ignored) {
            }
        }
        return key == KEY_F || key == 'f' || key == 'F';
    }

    public static @Nullable GuiEventListener resolveFocusedLeaf(ContainerEventHandler root) {
        GuiEventListener current = root.getFocused();
        while (current instanceof ContainerEventHandler handler) {
            GuiEventListener child = handler.getFocused();
            if (child == null || child == current) {
                break;
            }
            current = child;
        }
        return current;
    }

    public static @Nullable String extractFocusedNarrationText(ContainerEventHandler root) {
        GuiEventListener current = resolveFocusedLeaf(root);
        if (current instanceof NarrationSupplier supplier) {
            String narrated = collectNarrationText(supplier);
            if (narrated != null && !narrated.isEmpty()) {
                return narrated;
            }
        }
        if (current instanceof AbstractWidget widget) {
            String msg = widget.getMessage().getString();
            if (!msg.isEmpty()) {
                return msg;
            }
        }
        return null;
    }

    /**
     * Collects the text that a {@link NarrationSupplier} provides to the screen reader.
     * Uses a dynamic {@link Proxy} so it remains binary-compatible across MC 26.1~26.2
     * (no {@code NarrationTrigger}) and MC 26.3+ (has {@code NarrationTrigger}).
     */
    public static @Nullable String collectNarrationText(NarrationSupplier supplier) {
        List<String> titles = new ArrayList<>();
        List<String> others = new ArrayList<>();
        Consumer<String> collectorForTitle = text -> {
            if (text != null && !text.isBlank()) {
                titles.add(text);
            }
        };
        Consumer<String> collectorForOther = text -> {
            if (text != null && !text.isBlank()) {
                others.add(text);
            }
        };

        try {
            NarrationElementOutput[] holder = new NarrationElementOutput[1];
            NarrationElementOutput proxy = (NarrationElementOutput) Proxy.newProxyInstance(
                    NarrationElementOutput.class.getClassLoader(),
                    new Class<?>[]{NarrationElementOutput.class},
                    (obj, method, args) -> {
                        String name = method.getName();
                        if ("equals".equals(name) && args != null && args.length == 1) {
                            return obj == args[0];
                        }
                        if ("hashCode".equals(name)) {
                            return System.identityHashCode(obj);
                        }
                        if ("toString".equals(name)) {
                            return "NarrationElementOutputProxy";
                        }
                        if ("nest".equals(name)) {
                            return holder[0];
                        }
                        if ("narrationTrigger".equals(name)) {
                            return NARRATION_TRIGGER_SYSTEM;
                        }
                        if ("add".equals(name) && args != null && args.length == 2 && args[0] instanceof NarratedElementType type) {
                            if (type == NarratedElementType.USAGE || type == NarratedElementType.POSITION) {
                                return null;
                            }
                            Consumer<String> sink = (type == NarratedElementType.TITLE) ? collectorForTitle : collectorForOther;
                            Object value = args[1];
                            if (value instanceof NarrationThunk<?> thunk) {
                                thunk.getText(sink);
                            } else if (value instanceof Component comp) {
                                sink.accept(comp.getString());
                            } else if (value instanceof String str) {
                                sink.accept(str);
                            } else if (value instanceof Component[] comps) {
                                for (Component comp : comps) {
                                    if (comp != null) {
                                        sink.accept(comp.getString());
                                    }
                                }
                            }
                            return null;
                        }
                        return null;
                    }
            );
            holder[0] = proxy;
            supplier.updateNarration(proxy);
        } catch (Throwable t) {
            MapleModMenu.LOGGER.debug("Failed to collect narration text from {}", supplier, t);
            return null;
        }

        List<String> chosen = !titles.isEmpty() ? titles : others;
        return chosen.isEmpty() ? null : String.join("\n", chosen);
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

    public static boolean isRightMouse(MouseButtonEvent event) {
        if (MOUSE_IS_RIGHT != null) {
            try {
                return (boolean) MOUSE_IS_RIGHT.invoke(event);
            } catch (Throwable ignored) {
            }
        }
        return event.button() == RIGHT_MOUSE_BUTTON;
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

    public static boolean isVisible(AbstractWidget widget) {
        try {
            if (IS_VISIBLE_METHOD != null) {
                return (boolean) IS_VISIBLE_METHOD.invoke(widget);
            }
            if (VISIBLE_FIELD != null) {
                return VISIBLE_FIELD.getBoolean(widget);
            }
        } catch (Throwable t) {
            MapleModMenu.LOGGER.debug("Failed to read widget visibility", t);
        }
        return true;
    }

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
