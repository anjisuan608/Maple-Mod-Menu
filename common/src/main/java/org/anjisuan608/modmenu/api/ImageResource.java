package org.anjisuan608.modmenu.api;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.Nullable;

/**
 * An image resource used by {@link ModDisplayInfo} for mod icons and banners.
 * Ported from NeoForge PR #3073 ({@code ImageResource}), extended with
 * direct path/stream helpers for Fabric and Forge root resource fallback.
 */
public sealed interface ImageResource {
    @Nullable
    IoSupplier<InputStream> get(ResourceManager resourceManager);

    static ImageResource packRoot(String packId, String path) {
        return new PackRoot(packId, path);
    }

    static ImageResource packAsset(Identifier id) {
        return new PackAsset(id);
    }

    static ImageResource nioPath(Path path, String description) {
        return new NioPathResource(path, description);
    }

    static ImageResource stream(Supplier<@Nullable IoSupplier<InputStream>> supplier, String description) {
        return new StreamResource(supplier, description);
    }

    record PackRoot(String packId, String path) implements ImageResource {
        private static final Pattern PATH_SPLITTER = Pattern.compile("[/\\\\]");

        @Override
        public @Nullable IoSupplier<InputStream> get(ResourceManager resourceManager) {
            PackResources packResources = resourceManager.listPacks()
                    .filter(resource -> resource.packId().equals(packId))
                    .findAny()
                    .orElse(null);
            if (packResources == null) {
                return null;
            }
            return packResources.getRootResource(PATH_SPLITTER.split(path));
        }

        @Override
        public String toString() {
            return packId + "[" + path + "]";
        }
    }

    record PackAsset(Identifier path) implements ImageResource {
        @Override
        public @Nullable IoSupplier<InputStream> get(ResourceManager resourceManager) {
            Resource resource = resourceManager.getResource(path).orElse(null);
            if (resource == null) {
                return null;
            }
            return resource::open;
        }

        @Override
        public String toString() {
            return path.toString();
        }
    }

    record NioPathResource(Path path, String description) implements ImageResource {
        @Override
        public @Nullable IoSupplier<InputStream> get(ResourceManager resourceManager) {
            if (!Files.exists(path)) {
                return null;
            }
            return () -> {
                try {
                    return Files.newInputStream(path);
                } catch (IOException e) {
                    throw new IOException("Failed to open image resource: " + description, e);
                }
            };
        }

        @Override
        public String toString() {
            return description;
        }
    }

    record StreamResource(Supplier<@Nullable IoSupplier<InputStream>> supplier, String description) implements ImageResource {
        @Override
        public @Nullable IoSupplier<InputStream> get(ResourceManager resourceManager) {
            return supplier.get();
        }

        @Override
        public String toString() {
            return description;
        }
    }
}
