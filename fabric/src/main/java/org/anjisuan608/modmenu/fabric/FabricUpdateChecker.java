package org.anjisuan608.modmenu.fabric;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.terraformersmc.modmenu.api.UpdateChannel;
import com.terraformersmc.modmenu.api.UpdateChecker;
import com.terraformersmc.modmenu.api.UpdateInfo;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import org.anjisuan608.modmenu.MapleModMenu;
import org.anjisuan608.modmenu.compat.VersionCheckInfo;
import org.jspecify.annotations.Nullable;

/**
 * Asynchronous update checker for Fabric modeled after Mod Menu's {@code UpdateCheckerUtil}.
 *
 * <p>Runs both:
 * <ol>
 *   <li>Custom {@link UpdateChecker} entrypoints registered via {@code ModMenuApi}</li>
 *   <li>Automatic Modrinth API v2 SHA-512 batch checks for installed top-level mod JARs</li>
 * </ol>
 */
final class FabricUpdateChecker {
    private static final String MODRINTH_VERSION_FILES = "https://api.modrinth.com/v2/version_files";
    private static final String MODRINTH_VERSION_FILES_UPDATE = "https://api.modrinth.com/v2/version_files/update";
    private static final Gson GSON = new Gson();
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private FabricUpdateChecker() {}

    static void checkAll(
            Map<String, UpdateChecker> customCheckers,
            Map<String, VersionCheckInfo> results,
            BooleanSupplier isStale
    ) {
        // 1) Run custom ModMenuApi UpdateCheckers
        Set<String> checkedByCustom = new HashSet<>();
        for (Map.Entry<String, UpdateChecker> entry : customCheckers.entrySet()) {
            if (isStale.getAsBoolean()) {
                return;
            }
            String modId = entry.getKey();
            UpdateChecker checker = entry.getValue();
            checkedByCustom.add(modId);
            try {
                UpdateInfo info = checker.checkForUpdates();
                if (isStale.getAsBoolean()) {
                    return;
                }
                if (info != null && info.isUpdateAvailable() && isChannelAllowed(info.getUpdateChannel())) {
                    Component message = info.getUpdateMessage();
                    String targetText = message != null ? message.getString() : "";
                    String link = info.getDownloadLink();
                    Map<String, String> changes = new LinkedHashMap<>();
                    if (!targetText.isBlank()) {
                        changes.put(targetText, link != null ? link : "");
                    }
                    results.put(modId, new VersionCheckInfo(
                            targetText.isBlank() ? "new" : targetText,
                            link,
                            true,
                            changes
                    ));
                }
            } catch (Throwable t) {
                MapleModMenu.LOGGER.debug("Custom update check failed for mod '{}'", modId, t);
            }
        }

        if (isStale.getAsBoolean()) {
            return;
        }

        // 2) Run Modrinth SHA-512 batch check for remaining top-level mod JARs
        try {
            checkModrinth(checkedByCustom, results, isStale);
        } catch (Throwable t) {
            MapleModMenu.LOGGER.debug("Modrinth update check failed", t);
        }
    }

    private static void checkModrinth(
            Set<String> skipModIds,
            Map<String, VersionCheckInfo> results,
            BooleanSupplier isStale
    ) throws IOException, InterruptedException {
        Map<String, Set<ModContainer>> hashToMods = collectModHashes(skipModIds);
        if (hashToMods.isEmpty() || isStale.getAsBoolean()) {
            return;
        }

        String mcVersion;
        try {
            mcVersion = SharedConstants.getCurrentVersion().name();
        } catch (Throwable t) {
            MapleModMenu.LOGGER.debug("Could not determine Minecraft version for Modrinth update check", t);
            return;
        }

        String userAgent = "anjisuan608/MapleModMenu (minecraft/" + mcVersion + ")";
        try (HttpClient client = HttpClient.newBuilder()
                .connectTimeout(TIMEOUT)
                .build()) {
            // Step A: fetch current published timestamps
            Map<String, Instant> currentDates = fetchCurrentDates(client, userAgent, hashToMods.keySet());
            if (currentDates.isEmpty() || isStale.getAsBoolean()) {
                return;
            }

            // Step B: fetch latest compatible versions
            JsonObject updateBody = new JsonObject();
            JsonArray hashesArray = new JsonArray();
            for (String hash : currentDates.keySet()) {
                hashesArray.add(hash);
            }
            updateBody.add("hashes", hashesArray);
            updateBody.addProperty("algorithm", "sha512");

            JsonArray loadersArray = new JsonArray();
            if (FabricLoader.getInstance().isModLoaded("quilt_loader")) {
                loadersArray.add("quilt");
            }
            loadersArray.add("fabric");
            updateBody.add("loaders", loadersArray);

            JsonArray gameVersionsArray = new JsonArray();
            gameVersionsArray.add(mcVersion);
            updateBody.add("game_versions", gameVersionsArray);

            JsonObject responseJson = postJson(client, userAgent, MODRINTH_VERSION_FILES_UPDATE, updateBody);
            if (responseJson == null || isStale.getAsBoolean()) {
                return;
            }

            for (Map.Entry<String, JsonElement> entry : responseJson.entrySet()) {
                if (isStale.getAsBoolean()) {
                    return;
                }
                String hash = entry.getKey();
                if (!entry.getValue().isJsonObject()) {
                    continue;
                }
                JsonObject latest = entry.getValue().getAsJsonObject();
                Instant currentDate = currentDates.get(hash);
                Instant latestDate = parseInstant(latest, "date_published");
                if (currentDate == null || latestDate == null || !latestDate.isAfter(currentDate)) {
                    continue;
                }

                UpdateChannel channel = parseChannel(getString(latest, "version_type"));
                if (!isChannelAllowed(channel)) {
                    continue;
                }

                String versionNumber = getString(latest, "version_number");
                String projectId = getString(latest, "project_id");
                String versionId = getString(latest, "id");
                String changelog = getString(latest, "changelog");

                String updateUrl = (projectId != null && versionId != null)
                        ? "https://modrinth.com/project/" + projectId + "/version/" + versionId
                        : (projectId != null ? "https://modrinth.com/project/" + projectId : null);

                Map<String, String> changes = new LinkedHashMap<>();
                if (versionNumber != null && changelog != null && !changelog.isBlank()) {
                    changes.put(versionNumber, changelog);
                }

                VersionCheckInfo info = new VersionCheckInfo(
                        versionNumber != null ? versionNumber : "new",
                        updateUrl,
                        true,
                        changes
                );

                Set<ModContainer> matchingMods = hashToMods.get(hash);
                if (matchingMods != null) {
                    for (ModContainer container : matchingMods) {
                        results.putIfAbsent(container.getMetadata().getId(), info);
                    }
                }
            }
        }
    }

    private static Map<String, Instant> fetchCurrentDates(
            HttpClient client,
            String userAgent,
            Collection<String> hashes
    ) throws IOException, InterruptedException {
        JsonObject body = new JsonObject();
        JsonArray hashesArray = new JsonArray();
        for (String hash : hashes) {
            hashesArray.add(hash);
        }
        body.add("hashes", hashesArray);
        body.addProperty("algorithm", "sha512");

        JsonObject responseJson = postJson(client, userAgent, MODRINTH_VERSION_FILES, body);
        Map<String, Instant> dates = new HashMap<>();
        if (responseJson == null) {
            return dates;
        }
        for (Map.Entry<String, JsonElement> entry : responseJson.entrySet()) {
            if (!entry.getValue().isJsonObject()) {
                continue;
            }
            Instant published = parseInstant(entry.getValue().getAsJsonObject(), "date_published");
            if (published != null) {
                dates.put(entry.getKey(), published);
            }
        }
        return dates;
    }

    private static @Nullable JsonObject postJson(
            HttpClient client,
            String userAgent,
            String url,
            JsonObject payload
    ) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .header("User-Agent", userAgent)
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload)))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            MapleModMenu.LOGGER.debug("Modrinth API {} returned HTTP {}", url, response.statusCode());
            return null;
        }
        JsonElement parsed = JsonParser.parseString(response.body());
        return parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
    }

    private static Map<String, Set<ModContainer>> collectModHashes(Set<String> skipModIds) {
        Map<String, Set<ModContainer>> hashes = new HashMap<>();
        for (ModContainer container : FabricLoader.getInstance().getAllMods()) {
            ModMetadata metadata = container.getMetadata();
            String id = metadata.getId();
            if (skipModIds.contains(id) || id.equals("minecraft") || id.equals("java") || id.equals("fabricloader")) {
                continue;
            }
            if (container.getContainingMod().isPresent()) {
                continue;
            }
            if (isUpdateCheckerDisabledInMetadata(metadata)) {
                continue;
            }
            ModOrigin origin = container.getOrigin();
            if (origin.getKind() != ModOrigin.Kind.PATH) {
                continue;
            }
            List<Path> paths = origin.getPaths();
            if (paths.size() != 1) {
                continue;
            }
            Path jarPath = paths.getFirst();
            if (!Files.isRegularFile(jarPath)) {
                continue;
            }
            String sha512 = computeSha512(jarPath);
            if (sha512 != null) {
                hashes.computeIfAbsent(sha512, _ -> new HashSet<>()).add(container);
            }
        }
        return hashes;
    }

    private static boolean isUpdateCheckerDisabledInMetadata(ModMetadata metadata) {
        if (!metadata.containsCustomValue("modmenu")) {
            return false;
        }
        CustomValue mm = metadata.getCustomValue("modmenu");
        if (mm.getType() != CustomValue.CvType.OBJECT) {
            return false;
        }
        CustomValue val = mm.getAsObject().get("update_checker");
        return val != null && val.getType() == CustomValue.CvType.BOOLEAN && !val.getAsBoolean();
    }

    private static @Nullable String computeSha512(Path file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-512");
            try (InputStream in = Files.newInputStream(file);
                 DigestInputStream dis = new DigestInputStream(in, digest)) {
                byte[] buffer = new byte[8192];
                while (dis.read(buffer) != -1) {
                    // consume
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException | NoSuchAlgorithmException e) {
            MapleModMenu.LOGGER.debug("Failed to hash mod jar {}", file, e);
            return null;
        }
    }

    private static @Nullable Instant parseInstant(JsonObject obj, String key) {
        String raw = getString(obj, key);
        if (raw == null) {
            return null;
        }
        try {
            return Instant.parse(raw);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static @Nullable String getString(JsonObject obj, String key) {
        JsonElement el = obj.get(key);
        return (el != null && el.isJsonPrimitive()) ? el.getAsString() : null;
    }

    private static UpdateChannel parseChannel(@Nullable String versionType) {
        if (versionType == null) {
            return UpdateChannel.RELEASE;
        }
        return switch (versionType.toLowerCase()) {
            case "alpha" -> UpdateChannel.ALPHA;
            case "beta" -> UpdateChannel.BETA;
            default -> UpdateChannel.RELEASE;
        };
    }

    private static boolean isChannelAllowed(@Nullable UpdateChannel actual) {
        if (actual == null) {
            return true;
        }
        FabricConfigManager config = FabricConfigManager.get();
        return switch (actual) {
            case RELEASE -> true;
            case BETA -> config.checkBetaUpdates();
            case ALPHA -> config.checkAlphaUpdates();
        };
    }
}
