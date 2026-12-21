package org.anjisuan608.modmenu.compat;

import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * Loader-neutral representation of an available mod update and its changelog.
 */
public record VersionCheckInfo(
        @Nullable String targetVersion,
        @Nullable String updateUrl,
        boolean shouldDrawIndicator,
        Map<String, String> changes
) {}
