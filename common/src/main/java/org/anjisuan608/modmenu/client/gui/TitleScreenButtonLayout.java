package org.anjisuan608.modmenu.client.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.anjisuan608.modmenu.compat.WidgetCompat;
import org.jspecify.annotations.Nullable;

/**
 * Shared helper that adds the Mods button to {@link TitleScreen} and {@link PauseScreen}:
 * <ul>
 *   <li>MC 26.1 / 26.1.1 / 26.1.2: full-width "Mods" / "模组" button</li>
 *   <li>MC 26.2 ~ 26.4.1: 20x20 "M" icon button inside the centered icon row</li>
 * </ul>
 */
public final class TitleScreenButtonLayout {
    private static final int ICON_BUTTON_SIZE = 20;
    private static final int ICON_BUTTON_GAP = 4;
    private static final int ICON_BUTTON_STRIDE = ICON_BUTTON_SIZE + ICON_BUTTON_GAP;
    private static final int ROW_STRIDE = 24;
    private static final boolean USES_LONG_BUTTON = detectUsesLongButton();

    private TitleScreenButtonLayout() {}

    public static boolean usesLongModsButton() {
        return USES_LONG_BUTTON;
    }

    private static boolean detectUsesLongButton() {
        try {
            String version = SharedConstants.getCurrentVersion().name();
            return version.equals("26.1") || version.startsWith("26.1.");
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static final class ModsIconButton extends Button.Plain {
        private ModsIconButton(int x, int y, OnPress onPress) {
            super(x, y, ICON_BUTTON_SIZE, ICON_BUTTON_SIZE, Component.literal("M"), onPress, DEFAULT_NARRATION);
            this.setTooltip(Tooltip.create(Component.translatable("maplemodmenu.button.mods")));
        }
    }

    private static final class ModsLongButton extends Button.Plain {
        private ModsLongButton(int x, int y, int width, OnPress onPress) {
            super(x, y, width, ICON_BUTTON_SIZE, Component.translatable("maplemodmenu.button.mods"), onPress, DEFAULT_NARRATION);
        }
    }

    public static Button createModsIconButton(Minecraft client, Screen screen, int x, int y) {
        return new ModsIconButton(x, y, _ -> WidgetCompat.setScreen(client, ModListScreen.create(screen)));
    }

    public static Button createModsLongButton(Minecraft client, Screen screen, int x, int y, int width) {
        return new ModsLongButton(x, y, width, _ -> WidgetCompat.setScreen(client, ModListScreen.create(screen)));
    }

    /**
     * Adds the appropriate Mods button style for the running Minecraft version.
     */
    public static @Nullable Button addModsButton(Minecraft client, Screen screen, List<AbstractWidget> widgets, int scaledWidth, int scaledHeight) {
        if (USES_LONG_BUTTON) {
            if (screen instanceof TitleScreen) {
                return addLongButtonToTitleScreen(client, screen, widgets, scaledWidth, scaledHeight);
            }
            if (screen instanceof PauseScreen) {
                return addLongButtonToPauseScreen(client, screen, widgets, scaledWidth, scaledHeight);
            }
        }
        return addToIconRow(client, screen, widgets, scaledWidth, scaledHeight);
    }

    private static @Nullable Button addLongButtonToTitleScreen(Minecraft client, Screen screen, List<AbstractWidget> widgets, int scaledWidth, int scaledHeight) {
        for (AbstractWidget widget : widgets) {
            if (widget instanceof ModsLongButton) {
                return null;
            }
        }

        // Find the bottom Options / Quit row (widest buttons near the bottom, or buttons matching options/quit)
        String optionsLabel = Component.translatable("menu.options").getString();
        String quitLabel = Component.translatable("menu.quit").getString();
        int bottomRowY = -1;
        for (AbstractWidget widget : widgets) {
            String msg = widget.getMessage().getString();
            if (msg.equals(optionsLabel) || msg.equals(quitLabel)) {
                bottomRowY = bottomRowY == -1 ? widget.getY() : Math.min(bottomRowY, widget.getY());
            }
        }

        // Find the lowest full-width button above the bottom row (typically Minecraft Realms)
        AbstractWidget lastMainButton = null;
        for (AbstractWidget widget : widgets) {
            if (widget.getWidth() >= 150 && (bottomRowY == -1 || widget.getY() < bottomRowY)) {
                if (lastMainButton == null || widget.getY() > lastMainButton.getY()) {
                    lastMainButton = widget;
                }
            }
        }

        int modsWidth = 200;
        int modsX = (scaledWidth - modsWidth) / 2;
        int modsY = lastMainButton != null ? lastMainButton.getY() + ROW_STRIDE : scaledHeight / 4 + 48 + 48;

        // Ensure the bottom row (Options / Quit / Language / Accessibility) never overlaps the Mods button
        if (bottomRowY != -1 && modsY + ICON_BUTTON_SIZE + 4 > bottomRowY) {
            int shift = (modsY + ROW_STRIDE) - bottomRowY;
            for (AbstractWidget widget : widgets) {
                if (widget.getY() >= bottomRowY - 2) {
                    widget.setY(widget.getY() + shift);
                }
            }
        }

        return createModsLongButton(client, screen, modsX, modsY, modsWidth);
    }

    private static @Nullable Button addLongButtonToPauseScreen(Minecraft client, Screen screen, List<AbstractWidget> widgets, int scaledWidth, int scaledHeight) {
        for (AbstractWidget widget : widgets) {
            if (widget instanceof ModsLongButton) {
                return null;
            }
        }

        // Match the exact PauseScreen layout: place the 204x20 Mods button directly above Options / LAN
        String optionsLabel = Component.translatable("menu.options").getString();
        String lanLabel = Component.translatable("menu.shareToLan").getString();
        int optionsRowY = -1;
        for (AbstractWidget widget : widgets) {
            String msg = widget.getMessage().getString();
            if (msg.equals(optionsLabel) || msg.equals(lanLabel)) {
                optionsRowY = optionsRowY == -1 ? widget.getY() : Math.min(optionsRowY, widget.getY());
            }
        }

        int modsWidth = 204;
        int modsX = (scaledWidth - modsWidth) / 2;
        int modsY;
        if (optionsRowY != -1) {
            // Find the lowest row strictly above the Options row (e.g. Advancements / Statistics)
            int prevRowY = -1;
            for (AbstractWidget widget : widgets) {
                if (widget.getY() < optionsRowY - 2) {
                    prevRowY = Math.max(prevRowY, widget.getY());
                }
            }
            modsY = prevRowY != -1 ? prevRowY + ROW_STRIDE : optionsRowY;
            int minOptionsY = modsY + ROW_STRIDE;
            if (optionsRowY < minOptionsY) {
                int shift = minOptionsY - optionsRowY;
                for (AbstractWidget widget : widgets) {
                    if (widget.getY() >= optionsRowY - 2) {
                        widget.setY(widget.getY() + shift);
                    }
                }
            }
        } else {
            modsY = scaledHeight / 4 + 96 - 16;
        }

        return createModsLongButton(client, screen, modsX, modsY, modsWidth);
    }

    /**
     * Inserts the 20x20 "M" Mods button into the centered icon row and re-centers all buttons in that row.
     *
     * @return the created button, or {@code null} if a Mods button is already present in the row.
     */
    public static @Nullable Button addToIconRow(Minecraft client, Screen screen, List<AbstractWidget> widgets, int scaledWidth, int scaledHeight) {
        Component modsTooltipText = Component.translatable("maplemodmenu.button.mods");
        for (AbstractWidget widget : widgets) {
            if (widget instanceof ModsIconButton) {
                return null;
            }
            if (widget.getMessage().getString().equalsIgnoreCase(modsTooltipText.getString())
                    && widget.getWidth() == ICON_BUTTON_SIZE) {
                return null;
            }
        }

        List<AbstractWidget> smallButtons = new ArrayList<>();
        for (AbstractWidget widget : widgets) {
            if (widget.getWidth() == ICON_BUTTON_SIZE && widget.getHeight() == ICON_BUTTON_SIZE) {
                smallButtons.add(widget);
            }
        }

        int rowY;
        List<AbstractWidget> rowButtons = new ArrayList<>();
        if (!smallButtons.isEmpty()) {
            int bestY = smallButtons.getFirst().getY();
            int bestCount = 0;
            for (AbstractWidget candidate : smallButtons) {
                int cy = candidate.getY();
                int count = 0;
                for (AbstractWidget other : smallButtons) {
                    if (Math.abs(other.getY() - cy) <= 2) {
                        count++;
                    }
                }
                if (count > bestCount || (count == bestCount && cy > bestY)) {
                    bestCount = count;
                    bestY = cy;
                }
            }
            rowY = bestY;
            for (AbstractWidget widget : smallButtons) {
                if (Math.abs(widget.getY() - rowY) <= 2) {
                    rowButtons.add(widget);
                }
            }
            rowButtons.sort(Comparator.comparingInt(AbstractWidget::getX));
        } else {
            rowY = scaledHeight / 4 + 48 + 72;
        }

        int newCount = rowButtons.size() + 1;
        int totalWidth = newCount * ICON_BUTTON_SIZE + (newCount - 1) * ICON_BUTTON_GAP;
        int startX = (scaledWidth - totalWidth) / 2;

        for (int i = 0; i < rowButtons.size(); i++) {
            AbstractWidget existing = rowButtons.get(i);
            existing.setX(startX + i * ICON_BUTTON_STRIDE);
        }

        int modsButtonX = startX + rowButtons.size() * ICON_BUTTON_STRIDE;
        return createModsIconButton(client, screen, modsButtonX, rowY);
    }

    /**
     * Identifies whether a widget is Forge's original non-icon "Mods" button so it can be removed.
     */
    public static boolean isForgeModsButton(AbstractWidget widget) {
        if (widget.getWidth() == ICON_BUTTON_SIZE && widget.getHeight() == ICON_BUTTON_SIZE) {
            return false;
        }
        String label = widget.getMessage().getString();
        String forgeMods = Component.translatable("fml.menu.mods").getString();
        String ourMods = Component.translatable("maplemodmenu.button.mods").getString();
        return label.equalsIgnoreCase(forgeMods)
                || label.equalsIgnoreCase(ourMods)
                || label.equalsIgnoreCase("Mods");
    }
}
