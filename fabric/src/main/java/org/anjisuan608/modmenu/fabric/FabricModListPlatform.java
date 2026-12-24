package org.anjisuan608.modmenu.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import com.terraformersmc.modmenu.api.UpdateChecker;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.UnaryOperator;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.client.gui.screens.Screen;
import org.anjisuan608.modmenu.MapleModMenu;
import org.anjisuan608.modmenu.api.ModDisplayInfo;
import org.anjisuan608.modmenu.api.ModListPlatform;
import org.anjisuan608.modmenu.compat.VersionCheckInfo;
import org.jspecify.annotations.Nullable;

/**
 * Fabric implementation of {@link ModListPlatform}.
 * Reads all loaded Fabric mods, resolves config screens from {@code modmenu} entrypoints,
 * and runs both custom {@link UpdateChecker}s and Modrinth SHA-512 update checks asynchronously.
 */
public class FabricModListPlatform implements ModListPlatform {
    private boolean entrypointsLoaded = false;
    private final Map<String, ConfigScreenFactory<?>> configScreenFactories = new HashMap<>();
    private final Map<String, UpdateChecker> updateCheckers = new HashMap<>();
    private final Map<String, VersionCheckInfo> updateResults = new ConcurrentHashMap<>();
    private final AtomicBoolean updateChecksStarted = new AtomicBoolean(false);
    private final AtomicInteger checkGeneration = new AtomicInteger(0);

    @Override
    public List<ModDisplayInfo> collectMods() {
        ensureEntrypointsLoaded();
        startUpdateChecksIfNeeded();
        List<ModDisplayInfo> result = new ArrayList<>();
        for (ModContainer container : FabricLoader.getInstance().getAllMods()) {
            result.add(new FabricModDisplayInfo(container));
        }
        result.sort(Comparator.comparing(info -> info.displayName().getString().toLowerCase(Locale.ROOT)));
        return result;
    }

    static boolean isBuiltinMod(String id) {
        return id.equals("java")
                || id.equals("minecraft")
                || id.equals("fabricloader")
                || id.equals("quilt_loader");
    }

    @Override
    public Path getModsFolder() {
        return FabricLoader.getInstance().getGameDir().resolve("mods");
    }

    @Override
    public @Nullable UnaryOperator<Screen> createConfigScreenFactory(ModDisplayInfo displayInfo) {
        ensureEntrypointsLoaded();
        ConfigScreenFactory<?> factory = configScreenFactories.get(displayInfo.id());
        if (factory == null) {
            return null;
        }
        return parent -> {
            try {
                return factory.create(parent);
            } catch (Throwable t) {
                MapleModMenu.LOGGER.error("Failed to create config screen for mod '{}'", displayInfo.id(), t);
                return null;
            }
        };
    }

    @Override
    public @Nullable VersionCheckInfo getVersionCheckResult(String modId) {
        if (!FabricConfigManager.get().enableUpdateChecks()) {
            return null;
        }
        ensureEntrypointsLoaded();
        startUpdateChecksIfNeeded();
        return updateResults.get(modId);
    }

    @Override
    public boolean isVersionCheckEnabled() {
        return FabricConfigManager.get().enableUpdateChecks();
    }

    public boolean hasAnyUpdate() {
        return isVersionCheckEnabled() && !updateResults.isEmpty();
    }

    @Override
    public boolean shouldShowLibraries() {
        return FabricConfigManager.get().showLibraries();
    }

    @Override
    public boolean shouldShowBuiltinMods() {
        return FabricConfigManager.get().showBuiltinMods();
    }

    @Override
    public boolean shouldPinUpdatesToTop() {
        return FabricConfigManager.get().pinUpdatesToTop();
    }

    @Override
    public boolean shouldRememberSearchQuery() {
        return FabricConfigManager.get().rememberSearchQuery();
    }

    private static volatile int cachedDisplayedModCount = -1;

    /**
     * Invalidates the cached TitleScreen mod count so it is recomputed on the next render.
     */
    static void invalidateDisplayedModCount() {
        cachedDisplayedModCount = -1;
    }

    /**
     * Computes the mod count displayed on the bottom-left of {@code TitleScreen}
     * according to {@code countLibraries}, {@code countChildren}, and {@code countHiddenMods}.
     */
    public static int getDisplayedModCount() {
        int cached = cachedDisplayedModCount;
        if (cached >= 0) {
            return cached;
        }
        FabricConfigManager config = FabricConfigManager.get();
        boolean countLibraries = config.countLibraries();
        boolean countChildren = config.countChildren();
        boolean countHiddenMods = config.countHiddenMods();

        Collection<ModContainer> allMods = FabricLoader.getInstance().getAllMods();
        List<FabricModDisplayInfo> infos = new ArrayList<>(allMods.size());
        java.util.Set<String> allIds = new java.util.HashSet<>(allMods.size());
        for (ModContainer container : allMods) {
            String id = container.getMetadata().getId();
            if (id.equals("java") || id.equals("minecraft")) {
                continue;
            }
            infos.add(new FabricModDisplayInfo(container));
            allIds.add(id);
        }

        int count = 0;
        for (FabricModDisplayInfo info : infos) {
            if (!countLibraries && info.isLibrary()) {
                continue;
            }
            if (!countHiddenMods && info.isHidden()) {
                continue;
            }
            if (!countChildren) {
                String parentId = info.parentId();
                if (parentId != null && !parentId.equals(info.id()) && allIds.contains(parentId)) {
                    continue;
                }
            }
            count++;
        }
        cachedDisplayedModCount = count;
        return count;
    }

    void triggerUpdateChecksOnStartup() {
        ensureEntrypointsLoaded();
        startUpdateChecksIfNeeded();
    }

    void retriggerUpdateChecks() {
        ensureEntrypointsLoaded();
        checkGeneration.incrementAndGet();
        updateResults.clear();
        updateChecksStarted.set(false);
        startUpdateChecksIfNeeded();
    }

    private void ensureEntrypointsLoaded() {
        if (entrypointsLoaded) {
            return;
        }
        entrypointsLoaded = true;

        List<EntrypointContainer<ModMenuApi>> containers =
                FabricLoader.getInstance().getEntrypointContainers("modmenu", ModMenuApi.class);
        for (EntrypointContainer<ModMenuApi> container : containers) {
            String providerModId = container.getProvider().getMetadata().getId();
            try {
                ModMenuApi api = container.getEntrypoint();
                if (overridesMethod(api, "getModConfigScreenFactory")) {
                    ConfigScreenFactory<?> selfFactory = api.getModConfigScreenFactory();
                    if (selfFactory != null) {
                        configScreenFactories.put(providerModId, selfFactory);
                    }
                }
                Map<String, ConfigScreenFactory<?>> provided = api.getProvidedConfigScreenFactories();
                if (provided != null) {
                    provided.forEach((targetModId, factory) -> {
                        if (targetModId != null && factory != null) {
                            configScreenFactories.putIfAbsent(targetModId, factory);
                        }
                    });
                }

                if (overridesMethod(api, "getUpdateChecker")) {
                    UpdateChecker checker = api.getUpdateChecker();
                    if (checker != null) {
                        updateCheckers.put(providerModId, checker);
                    }
                }
                Map<String, UpdateChecker> providedCheckers = api.getProvidedUpdateCheckers();
                if (providedCheckers != null) {
                    providedCheckers.forEach((targetModId, checker) -> {
                        if (targetModId != null && checker != null) {
                            updateCheckers.putIfAbsent(targetModId, checker);
                        }
                    });
                }
            } catch (Throwable t) {
                MapleModMenu.LOGGER.warn("Failed to load modmenu entrypoint from mod '{}'", providerModId, t);
            }
        }
    }

    private void startUpdateChecksIfNeeded() {
        if (!FabricConfigManager.get().enableUpdateChecks()) {
            return;
        }
        if (!updateChecksStarted.compareAndSet(false, true)) {
            return;
        }
        Map<String, UpdateChecker> snapshot = new HashMap<>(updateCheckers);
        final int generation = checkGeneration.get();
        ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "MapleModMenu-UpdateChecker");
            thread.setDaemon(true);
            return thread;
        });
        executor.execute(() -> {
            try {
                FabricUpdateChecker.checkAll(
                        snapshot,
                        updateResults,
                        () -> checkGeneration.get() != generation || !FabricConfigManager.get().enableUpdateChecks()
                );
            } finally {
                executor.shutdown();
            }
        });
    }

    private static boolean overridesMethod(ModMenuApi api, String methodName) {
        try {
            return api.getClass().getMethod(methodName).getDeclaringClass() != ModMenuApi.class;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }
}
