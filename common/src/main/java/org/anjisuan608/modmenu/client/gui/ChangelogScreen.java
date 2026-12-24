package org.anjisuan608.modmenu.client.gui;

import static net.minecraft.network.chat.Component.translatable;

import org.anjisuan608.modmenu.MapleModMenu;
import org.anjisuan608.modmenu.api.ModDisplayInfo;
import org.anjisuan608.modmenu.compat.VersionCheckInfo;
import org.anjisuan608.modmenu.compat.WidgetCompat;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Displays available update changelog entries for a mod.
 * Ported from NeoForge PR #3073 ({@code ChangelogScreen}).
 */
public class ChangelogScreen extends Screen {
    private final @Nullable Screen lastScreen;
    private final ModDisplayInfo info;
    private final VersionCheckInfo checkInfo;

    @Nullable
    private HeaderAndFooterLayout layout;

    public ChangelogScreen(@Nullable Screen lastScreen, ModDisplayInfo info, VersionCheckInfo checkInfo) {
        super(Component.translatable("neoforge.screen.mods.changelog.title", info.displayName()));
        this.lastScreen = lastScreen;
        this.info = info;
        this.checkInfo = checkInfo;
    }

    @Override
    protected void init() {
        super.init();

        this.layout = new HeaderAndFooterLayout(this);
        this.layout.addTitleHeader(Component.translatable("neoforge.screen.mods.changelog.title", info.displayName()), this.font);

        final LinearLayout footer = layout.addToFooter(new LinearLayout(0, 0, LinearLayout.Orientation.HORIZONTAL));
        footer.spacing(4).defaultCellSetting().paddingTop(5);

        final URI updateUri = parseHttpUri(checkInfo.updateUrl());
        final Button updateSiteButton = footer.addChild(Button.builder(translatable("neoforge.screen.mods.changelog.open_site"),
                _ -> {
                    if (updateUri != null) {
                        ConfirmLinkScreen.confirmLinkNow(this, updateUri);
                    }
                }).build());
        updateSiteButton.active = updateUri != null;
        footer.addChild(Button.builder(CommonComponents.GUI_BACK, _ -> this.onClose()).build());

        final LinearLayout body = new LinearLayout(0, 0, LinearLayout.Orientation.VERTICAL).spacing(4);

        if (checkInfo.changes().isEmpty()) {
            body.addChild(FocusableTextWidget.builder(Component.translatable("neoforge.screen.mods.changelog.no_changelog").withStyle(ChatFormatting.ITALIC), this.font)
                    .alwaysShowBorder(false)
                    .backgroundFill(FocusableTextWidget.BackgroundFill.NEVER)
                    .maxWidth(310)
                    .build()
                    .setCentered(false));
        } else {
            for (Map.Entry<String, String> updateEntry : checkInfo.changes().entrySet()) {
                body.addChild(FocusableTextWidget.builder(Component.translatable("neoforge.screen.mods.changelog.entry",
                        Component.literal(updateEntry.getKey()).withStyle(ChatFormatting.BOLD),
                        Component.literal(updateEntry.getValue())),
                        this.font)
                        .alwaysShowBorder(false)
                        .backgroundFill(FocusableTextWidget.BackgroundFill.NEVER)
                        .maxWidth(310)
                        .build()
                        .setCentered(false));
            }
        }

        layout.addToContents(new ScrollableLayout(this.minecraft, body, this.layout.getContentHeight())).setMinWidth(310);

        this.layout.visitWidgets(this::addRenderableWidget);
        this.repositionElements();
    }

    @Override
    protected void repositionElements() {
        if (this.layout != null) {
            this.layout.arrangeElements();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (super.keyPressed(event)) {
            return true;
        }
        if (WidgetCompat.isCopyShortcut(event)) {
            String text = WidgetCompat.extractFocusedNarrationText(this);
            if (text != null && !text.isEmpty()) {
                this.minecraft.keyboardHandler.setClipboard(text);
                return true;
            }
        }
        return false;
    }

    @Override
    public void onClose() {
        WidgetCompat.setScreen(this.minecraft, this.lastScreen);
    }

    private @Nullable URI parseHttpUri(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            URI uri = new URI(raw);
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                MapleModMenu.LOGGER.warn("Ignoring update site URI with unsupported scheme for mod {}: {}", info.id(), raw);
                return null;
            }
            return uri;
        } catch (URISyntaxException e) {
            MapleModMenu.LOGGER.warn("Failed to create update site URI for mod {} update checker: {}", info.id(), raw);
            return null;
        }
    }
}
