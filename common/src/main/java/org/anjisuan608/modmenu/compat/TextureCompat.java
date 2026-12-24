package org.anjisuan608.modmenu.compat;

import org.anjisuan608.modmenu.MapleModMenu;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.function.Supplier;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Runtime compatibility bridge for dynamic texture registration across Minecraft 26.1 ~ 26.4.1.
 *
 * <ul>
 *   <li>26.4 ~ 26.4.1: {@code TextureResources.from2dImage} + {@code ExternalTextureProvider} + renderpearl {@code GpuSampler}</li>
 *   <li>26.1 ~ 26.3: {@code DynamicTexture} registered via {@code TextureManager.register}</li>
 * </ul>
 */
public final class TextureCompat {
    public record LoadedImage(Identifier sprite, int width, int height, @Nullable AutoCloseable closeable) implements AutoCloseable {
        @Override
        public void close() {
            if (closeable != null) {
                try {
                    closeable.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static final @Nullable Method REGISTER_PROVIDER_METHOD;
    private static final @Nullable Method TEXTURE_RESOURCES_FROM_2D;
    private static final @Nullable Constructor<?> EXTERNAL_TEXTURE_PROVIDER_CTOR;
    private static final @Nullable Method GET_SAMPLER_CACHE;
    private static final @Nullable Method GET_CLAMP_TO_EDGE;
    private static final @Nullable Object FILTER_LINEAR;
    private static final @Nullable Object FILTER_NEAREST;

    private static final @Nullable Constructor<?> DYNAMIC_TEXTURE_CTOR_SUPPLIER;
    private static final @Nullable Method REGISTER_TEXTURE_METHOD;

    static {
        Method registerProvider = null;
        Method from2d = null;
        Constructor<?> externalCtor = null;
        Method getSamplerCache = null;
        Method getClampToEdge = null;
        Object filterLinear = null;
        Object filterNearest = null;

        // Probe FilterMode (26.3+: renderpearl, 26.1~26.2: blaze3d)
        Class<?> filterModeClass = null;
        try {
            filterModeClass = Class.forName("com.mojang.renderpearl.api.textures.FilterMode");
        } catch (ClassNotFoundException ignored) {
            try {
                filterModeClass = Class.forName("com.mojang.blaze3d.textures.FilterMode");
            } catch (ClassNotFoundException ignored2) {
            }
        }
        if (filterModeClass != null) {
            try {
                filterLinear = filterModeClass.getField("LINEAR").get(null);
                filterNearest = filterModeClass.getField("NEAREST").get(null);
                getSamplerCache = RenderSystem.class.getMethod("getSamplerCache");
                Class<?> samplerCacheClass = getSamplerCache.getReturnType();
                getClampToEdge = samplerCacheClass.getMethod("getClampToEdge", filterModeClass);
            } catch (Throwable ignored) {
            }
        }

        // Probe 26.4+ TextureResources + ExternalTextureProvider
        try {
            Class<?> textureResourcesClass = Class.forName("net.minecraft.client.renderer.texture.TextureResources");
            Class<?> externalProviderClass = Class.forName("net.minecraft.client.renderer.texture.ExternalTextureProvider");
            Class<?> textureProviderInterface = Class.forName("net.minecraft.client.renderer.texture.TextureProvider");
            Class<?> gpuSamplerClass = getClampToEdge != null ? getClampToEdge.getReturnType() : null;
            if (gpuSamplerClass != null) {
                from2d = textureResourcesClass.getMethod("from2dImage", Supplier.class, NativeImage.class, gpuSamplerClass);
                externalCtor = externalProviderClass.getConstructor(textureResourcesClass);
                registerProvider = TextureManager.class.getMethod("registerProvider", Identifier.class, textureProviderInterface);
            }
        } catch (Throwable ignored) {
            registerProvider = null;
            from2d = null;
            externalCtor = null;
        }

        // Probe 26.1~26.3 DynamicTexture
        Constructor<?> dynamicCtor = null;
        Method registerTexture = null;
        try {
            Class<?> dynamicTextureClass = Class.forName("net.minecraft.client.renderer.texture.DynamicTexture");
            Class<?> abstractTextureClass = Class.forName("net.minecraft.client.renderer.texture.AbstractTexture");
            dynamicCtor = dynamicTextureClass.getConstructor(Supplier.class, NativeImage.class);
            registerTexture = TextureManager.class.getMethod("register", Identifier.class, abstractTextureClass);
        } catch (Throwable ignored) {
        }

        REGISTER_PROVIDER_METHOD = registerProvider;
        TEXTURE_RESOURCES_FROM_2D = from2d;
        EXTERNAL_TEXTURE_PROVIDER_CTOR = externalCtor;
        GET_SAMPLER_CACHE = getSamplerCache;
        GET_CLAMP_TO_EDGE = getClampToEdge;
        FILTER_LINEAR = filterLinear;
        FILTER_NEAREST = filterNearest;
        DYNAMIC_TEXTURE_CTOR_SUPPLIER = dynamicCtor;
        REGISTER_TEXTURE_METHOD = registerTexture;
    }

    private TextureCompat() {}

    public static @Nullable LoadedImage register(
            TextureManager textureManager,
            Identifier sprite,
            NativeImage image,
            boolean blurred
    ) {
        int width = image.getWidth();
        int height = image.getHeight();

        // 1) Try 26.4+ TextureResources + ExternalTextureProvider
        if (REGISTER_PROVIDER_METHOD != null && TEXTURE_RESOURCES_FROM_2D != null && EXTERNAL_TEXTURE_PROVIDER_CTOR != null
                && GET_SAMPLER_CACHE != null && GET_CLAMP_TO_EDGE != null) {
            Object resources = null;
            try {
                Object samplerCache = GET_SAMPLER_CACHE.invoke(null);
                Object filterMode = blurred ? FILTER_LINEAR : FILTER_NEAREST;
                Object sampler = GET_CLAMP_TO_EDGE.invoke(samplerCache, filterMode);
                Supplier<String> nameSupplier = sprite::toString;
                resources = TEXTURE_RESOURCES_FROM_2D.invoke(null, nameSupplier, image, sampler);
                Object provider = EXTERNAL_TEXTURE_PROVIDER_CTOR.newInstance(resources);
                REGISTER_PROVIDER_METHOD.invoke(textureManager, sprite, provider);
                AutoCloseable closeable = resources instanceof AutoCloseable c ? c : null;
                return new LoadedImage(sprite, width, height, closeable);
            } catch (Throwable t) {
                if (resources instanceof AutoCloseable c) {
                    try {
                        c.close();
                    } catch (Exception ignored) {
                    }
                }
                MapleModMenu.LOGGER.warn("Failed to register texture {} via TextureResources API", sprite, t);
            }
        }

        // 2) Fallback to 26.1~26.3 DynamicTexture
        if (DYNAMIC_TEXTURE_CTOR_SUPPLIER != null && REGISTER_TEXTURE_METHOD != null) {
            try {
                Supplier<String> nameSupplier = sprite::toString;
                Object dynamicTexture = DYNAMIC_TEXTURE_CTOR_SUPPLIER.newInstance(nameSupplier, image);
                if (GET_SAMPLER_CACHE != null && GET_CLAMP_TO_EDGE != null) {
                    try {
                        Field samplerField = dynamicTexture.getClass().getSuperclass().getDeclaredField("sampler");
                        samplerField.setAccessible(true);
                        Object samplerCache = GET_SAMPLER_CACHE.invoke(null);
                        Object sampler = GET_CLAMP_TO_EDGE.invoke(samplerCache, blurred ? FILTER_LINEAR : FILTER_NEAREST);
                        samplerField.set(dynamicTexture, sampler);
                    } catch (Throwable ignored) {
                    }
                }
                REGISTER_TEXTURE_METHOD.invoke(textureManager, sprite, dynamicTexture);
                return new LoadedImage(sprite, width, height, null);
            } catch (Throwable t) {
                MapleModMenu.LOGGER.warn("Failed to register texture {} via DynamicTexture API", sprite, t);
            }
        }

        image.close();
        return null;
    }

    public static void release(TextureManager textureManager, @Nullable LoadedImage image) {
        if (image == null) {
            return;
        }
        try {
            textureManager.release(image.sprite());
        } catch (Throwable ignored) {
        }
        image.close();
    }
}
