package org.anjisuan608.modmenu.api;

import net.minecraft.network.chat.Component;

/**
 * Compact pill badge displayed below the mod ID/version in the info panel.
 */
public record ModBadge(Component text, int outlineColor, int fillColor) {
    public static final ModBadge CLIENT = new ModBadge(
            Component.translatable("maplemodmenu.badge.client"),
            0xFF2B4B7C,
            0xFF10203A
    );

    public static final ModBadge LIBRARY = new ModBadge(
            Component.translatable("maplemodmenu.badge.library"),
            0xFF107454,
            0xFF093829
    );

    public static final ModBadge MINECRAFT = new ModBadge(
            Component.translatable("maplemodmenu.badge.minecraft"),
            0xFF6F6C6A,
            0xFF31302F
    );

    public static final ModBadge LOADER = new ModBadge(
            Component.translatable("maplemodmenu.badge.loader"),
            0xFF6F6C6A,
            0xFF31302F
    );

    public static final ModBadge JVM = new ModBadge(
            Component.translatable("maplemodmenu.badge.jvm"),
            0xFFB85C8A,
            0xFF4A1D33
    );
}
