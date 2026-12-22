package org.anjisuan608.modmenu.compat;

import org.anjisuan608.modmenu.MapleModMenu;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Runtime compatibility bridge for GUI rendering across Minecraft 26.1 ~ 26.4.1.
 *
 * <p>Handles the pipeline refactor between:
 * <ul>
 *   <li>26.1 ~ 26.3: {@code RenderPipelines.GUI_TEXTURED} (RenderPipeline)</li>
 *   <li>26.4 ~ 26.4.1: {@code GuiPipeline.TEXTURED} / {@code GuiPipeline.DEFAULT}</li>
 * </ul>
 */
public final class RenderCompat {
    private static final @Nullable Object TEXTURED_PIPELINE;
    private static final @Nullable Object DEFAULT_PIPELINE;

    private static final @Nullable MethodHandle BLIT_WITH_PIPELINE;
    private static final @Nullable MethodHandle BLIT_COLOR_WITH_PIPELINE;
    private static final @Nullable MethodHandle BLIT_NO_PIPELINE;
    private static final @Nullable MethodHandle BLIT_SPRITE_WITH_PIPELINE;
    private static final @Nullable MethodHandle BLIT_SPRITE_COLOR_WITH_PIPELINE;
    private static final @Nullable MethodHandle BLIT_SPRITE_NO_PIPELINE;
    private static final @Nullable MethodHandle FILL_WITH_PIPELINE;
    private static final @Nullable MethodHandle FILL_NO_PIPELINE;

    static {
        Object textured = null;
        Object def = null;
        Class<?> pipelineType = null;

        // 1) Try 26.4+: net.minecraft.client.gui.GuiPipeline
        try {
            Class<?> guiPipelineClass = Class.forName("net.minecraft.client.gui.GuiPipeline");
            textured = guiPipelineClass.getField("TEXTURED").get(null);
            def = guiPipelineClass.getField("DEFAULT").get(null);
            pipelineType = guiPipelineClass;
        } catch (Throwable ignored) {
            // 2) Fallback to 26.1 ~ 26.3: net.minecraft.client.renderer.RenderPipelines
            try {
                Class<?> renderPipelinesClass = Class.forName("net.minecraft.client.renderer.RenderPipelines");
                Field guiTextured = renderPipelinesClass.getField("GUI_TEXTURED");
                textured = guiTextured.get(null);
                pipelineType = guiTextured.getType();
            } catch (Throwable t) {
                MapleModMenu.LOGGER.debug("No GUI render pipeline class found, will use direct GuiGraphics methods", t);
            }
        }

        TEXTURED_PIPELINE = textured;
        DEFAULT_PIPELINE = def;

        MethodHandles.Lookup lookup = MethodHandles.lookup();
        Class<?> g = GuiGraphicsExtractor.class;

        MethodHandle blitWith = null;
        MethodHandle blitColorWith = null;
        MethodHandle blitNo = null;
        MethodHandle blitSpriteWith = null;
        MethodHandle blitSpriteColorWith = null;
        MethodHandle blitSpriteNo = null;
        MethodHandle fillWith = null;
        MethodHandle fillNo = null;

        if (pipelineType != null) {
            blitWith = findMethod(lookup, g, "blit",
                    pipelineType, Identifier.class,
                    int.class, int.class,
                    float.class, float.class,
                    int.class, int.class,
                    int.class, int.class);
            blitColorWith = findMethod(lookup, g, "blit",
                    pipelineType, Identifier.class,
                    int.class, int.class,
                    float.class, float.class,
                    int.class, int.class,
                    int.class, int.class,
                    int.class);
            blitSpriteWith = findMethod(lookup, g, "blitSprite",
                    pipelineType, Identifier.class,
                    int.class, int.class,
                    int.class, int.class);
            blitSpriteColorWith = findMethod(lookup, g, "blitSprite",
                    pipelineType, Identifier.class,
                    int.class, int.class,
                    int.class, int.class,
                    int.class);
            fillWith = findMethod(lookup, g, "fill",
                    pipelineType,
                    int.class, int.class, int.class, int.class, int.class);
        }

        blitNo = findMethod(lookup, g, "blit",
                Identifier.class,
                int.class, int.class,
                float.class, float.class,
                int.class, int.class,
                int.class, int.class);
        blitSpriteNo = findMethod(lookup, g, "blitSprite",
                Identifier.class,
                int.class, int.class,
                int.class, int.class);
        fillNo = findMethod(lookup, g, "fill",
                int.class, int.class, int.class, int.class, int.class);

        BLIT_WITH_PIPELINE = blitWith;
        BLIT_COLOR_WITH_PIPELINE = blitColorWith;
        BLIT_NO_PIPELINE = blitNo;
        BLIT_SPRITE_WITH_PIPELINE = blitSpriteWith;
        BLIT_SPRITE_COLOR_WITH_PIPELINE = blitSpriteColorWith;
        BLIT_SPRITE_NO_PIPELINE = blitSpriteNo;
        FILL_WITH_PIPELINE = fillWith;
        FILL_NO_PIPELINE = fillNo;
    }

    private RenderCompat() {}

    public static void blit(
            GuiGraphicsExtractor graphics,
            Identifier texture,
            int x, int y,
            float u, float v,
            int width, int height,
            int textureWidth, int textureHeight
    ) {
        try {
            if (BLIT_WITH_PIPELINE != null && TEXTURED_PIPELINE != null) {
                BLIT_WITH_PIPELINE.invoke(graphics, TEXTURED_PIPELINE, texture, x, y, u, v, width, height, textureWidth, textureHeight);
                return;
            }
            if (BLIT_NO_PIPELINE != null) {
                BLIT_NO_PIPELINE.invoke(graphics, texture, x, y, u, v, width, height, textureWidth, textureHeight);
                return;
            }
        } catch (Throwable t) {
            MapleModMenu.LOGGER.error("Failed to call GuiGraphics blit for {}", texture, t);
        }
    }

    public static void blit(
            GuiGraphicsExtractor graphics,
            Identifier texture,
            int x, int y,
            float u, float v,
            int width, int height,
            int textureWidth, int textureHeight,
            int color
    ) {
        if ((color >>> 24) == 0) {
            return;
        }
        try {
            if (BLIT_COLOR_WITH_PIPELINE != null && TEXTURED_PIPELINE != null) {
                BLIT_COLOR_WITH_PIPELINE.invoke(graphics, TEXTURED_PIPELINE, texture, x, y, u, v, width, height, textureWidth, textureHeight, color);
                return;
            }
        } catch (Throwable t) {
            MapleModMenu.LOGGER.error("Failed to call tinted GuiGraphics blit for {}", texture, t);
        }
        blit(graphics, texture, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    public static void blitSprite(
            GuiGraphicsExtractor graphics,
            Identifier sprite,
            int x, int y,
            int width, int height
    ) {
        try {
            if (BLIT_SPRITE_WITH_PIPELINE != null && TEXTURED_PIPELINE != null) {
                BLIT_SPRITE_WITH_PIPELINE.invoke(graphics, TEXTURED_PIPELINE, sprite, x, y, width, height);
                return;
            }
            if (BLIT_SPRITE_NO_PIPELINE != null) {
                BLIT_SPRITE_NO_PIPELINE.invoke(graphics, sprite, x, y, width, height);
                return;
            }
        } catch (Throwable t) {
            MapleModMenu.LOGGER.error("Failed to call GuiGraphics blitSprite for {}", sprite, t);
        }
    }

    public static void blitSprite(
            GuiGraphicsExtractor graphics,
            Identifier sprite,
            int x, int y,
            int width, int height,
            int color
    ) {
        if ((color >>> 24) == 0) {
            return;
        }
        try {
            if (BLIT_SPRITE_COLOR_WITH_PIPELINE != null && TEXTURED_PIPELINE != null) {
                BLIT_SPRITE_COLOR_WITH_PIPELINE.invoke(graphics, TEXTURED_PIPELINE, sprite, x, y, width, height, color);
                return;
            }
        } catch (Throwable t) {
            MapleModMenu.LOGGER.error("Failed to call tinted GuiGraphics blitSprite for {}", sprite, t);
        }
        blitSprite(graphics, sprite, x, y, width, height);
    }

    public static void fill(
            GuiGraphicsExtractor graphics,
            int minX, int minY,
            int maxX, int maxY,
            int color
    ) {
        try {
            if (FILL_WITH_PIPELINE != null && DEFAULT_PIPELINE != null) {
                FILL_WITH_PIPELINE.invoke(graphics, DEFAULT_PIPELINE, minX, minY, maxX, maxY, color);
                return;
            }
            if (FILL_NO_PIPELINE != null) {
                FILL_NO_PIPELINE.invoke(graphics, minX, minY, maxX, maxY, color);
                return;
            }
        } catch (Throwable t) {
            MapleModMenu.LOGGER.error("Failed to call GuiGraphics fill", t);
        }
    }

    private static @Nullable MethodHandle findMethod(MethodHandles.Lookup lookup, Class<?> owner, String name, Class<?>... params) {
        try {
            Method method = owner.getMethod(name, params);
            return lookup.unreflect(method);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
