package org.anjisuan608.modmenu.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import com.terraformersmc.modmenu.api.UpdateChannel;
import com.terraformersmc.modmenu.api.UpdateChecker;
import com.terraformersmc.modmenu.api.UpdateInfo;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.UnaryOperator;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.anjisuan608.modmenu.MapleModMenu;
import org.anjisuan608.modmenu.api.ModDisplayInfo;
import org.anjisuan608.modmenu.api.ModListPlatform;
import org.anjisuan608.modmenu.compat.VersionCheckInfo;
import org.jspecify.annotations.Nullable;

/**
 * Fabric implementation of {@link ModListPlatform}.
 * Reads all loaded Fabric mods, resolves config screens from {@code modmenu} entrypoints,
 * and runs registered {@link UpdateChecker} instances asynchronously.
 */
public class FabricModListPlatform implements ModListPlatform {
    private boolean entrypointsLoaded = false;
    private final Map<String, ConfigScreenFactory<?>> configScreenFactories = new HashMap<>();
    private final Map<String, UpdateChecker> updateCheckers = new HashMap<>();
    private final Map<String, VersionCheckInfo> updateResults = new ConcurrentHashMap<>();
    private final AtomicBoolean updateChecksStarted = new AtomicBoolean(false);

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

    @Override
    public boolean shouldShowLibraries() {
        return FabricConfigManager.get().showLibraries();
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
        if (updateCheckers.isEmpty() || !updateChecksStarted.compareAndSet(false, true)) {
            return;
        }
        Map<String, UpdateChecker> snapshot = new HashMap<>(updateCheckers);
        ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "MapleModMenu-UpdateChecker");
            thread.setDaemon(true);
            return thread;
        });
        executor.execute(() -> {
            try {
                UpdateChannel preferred = UpdateChannel.getUserPreference();
                for (Map.Entry<String, UpdateChecker> entry : snapshot.entrySet()) {
                    String modId = entry.getKey();
                    UpdateChecker checker = entry.getValue();
                    try {
                        UpdateInfo info = checker.checkForUpdates();
                        if (info != null && info.isUpdateAvailable() && isChannelAllowed(info.getUpdateChannel(), preferred)) {
                            Component message = info.getUpdateMessage();
                            String targetText = message != null ? message.getString() : "";
                            Map<String, String> changes = new LinkedHashMap<>();
                            if (!targetText.isBlank()) {
                                changes.put(targetText, info.getDownloadLink() != null ? info.getDownloadLink() : "");
                            }
                            updateResults.put(modId, new VersionCheckInfo(
                                    targetText.isBlank() ? "new" : targetText,
                                    info.getDownloadLink(),
                                    true,
                                    changes
                            ));
                        }
                    } catch (Throwable t) {
                        MapleModMenu.LOGGER.debug("Update check failed for mod '{}'", modId, t);
                    }
                }
            } finally {
                executor.shutdown();
            }
        });
    }

    private static boolean isChannelAllowed(@Nullable UpdateChannel actual, UpdateChannel preferred) {
        if (actual == null) {
            return true;
        }
        return actual.ordinal() >= preferred.ordinal();
    }

    private static boolean overridesMethod(ModMenuApi api, String methodName) {
        try {
            return api.getClass().getMethod(methodName).getDeclaringClass() != ModMenuApi.class;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }
}
