package org.anjisuan608.modmenu.forge;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.anjisuan608.modmenu.client.gui.ModListScreen;
import org.anjisuan608.modmenu.compat.CycleButtonCompat;
import org.anjisuan608.modmenu.compat.WidgetCompat;
import org.jspecify.annotations.Nullable;

/**
 * Forge-exclusive configuration screen for {@code iconFile} / {@code logoFile} fallback options.
 * Registered via {@code ConfigScreenHandler.ConfigScreenFactory}.
 */
public class ForgeConfigScreen extends Screen {
    public record ConfigValues(
            boolean pinUpdatesToTop,
            boolean rememberSearchQuery,
            boolean useLogoAsIconFallback
    ) {}

    @FunctionalInterface
    public interface SaveCallback {
        void save(ConfigValues values);
    }

    private static final int LABEL_WIDTH = 190;
    private static final int CONTROL_WIDTH = 110;
    private static final int ROW_HEIGHT = 20;

    private final @Nullable Screen lastScreen;
    private final SaveCallback saveCallback;

    private boolean pinUpdatesToTop;
    private boolean rememberSearchQuery;
    private boolean useLogoAsIconFallback;

    private @Nullable HeaderAndFooterLayout layout;
    private @Nullable ScrollableLayout scrollableBody;

    public ForgeConfigScreen(@Nullable Screen lastScreen, SaveCallback saveCallback) {
        super(Component.translatable("maplemodmenu.config.title"));
        this.lastScreen = lastScreen;
        this.saveCallback = saveCallback;

        this.pinUpdatesToTop = ForgeConfigManager.pinUpdatesToTop();
        this.rememberSearchQuery = ForgeConfigManager.rememberSearchQuery();
        this.useLogoAsIconFallback = ForgeConfigManager.useLogoAsIconFallback();
    }

    @Override
    protected void init() {
        super.init();

        this.layout = new HeaderAndFooterLayout(this);
        this.layout.addTitleHeader(this.title, this.font);

        GridLayout grid = new GridLayout().columnSpacing(10).rowSpacing(8);
        GridLayout.RowHelper rows = grid.createRowHelper(2);
        grid.defaultCellSetting().alignVerticallyMiddle();

        rows.addChild(label("maplemodmenu.config.pinUpdatesToTop"));
        rows.addChild(CycleButtonCompat.createOnOffButton(
                0, 0, CONTROL_WIDTH, ROW_HEIGHT,
                Component.translatable("maplemodmenu.config.pinUpdatesToTop"),
                this.pinUpdatesToTop,
                Tooltip.create(Component.translatable("maplemodmenu.config.pinUpdatesToTop.tooltip")),
                (_, val) -> this.pinUpdatesToTop = val));

        rows.addChild(label("maplemodmenu.config.rememberSearchQuery"));
        rows.addChild(CycleButtonCompat.createOnOffButton(
                0, 0, CONTROL_WIDTH, ROW_HEIGHT,
                Component.translatable("maplemodmenu.config.rememberSearchQuery"),
                this.rememberSearchQuery,
                Tooltip.create(Component.translatable("maplemodmenu.config.rememberSearchQuery.tooltip")),
                (_, val) -> this.rememberSearchQuery = val));

        rows.addChild(label("maplemodmenu.config.useLogoAsIconFallback"));
        rows.addChild(CycleButtonCompat.createOnOffButton(
                0, 0, CONTROL_WIDTH, ROW_HEIGHT,
                Component.translatable("maplemodmenu.config.useLogoAsIconFallback"),
                this.useLogoAsIconFallback,
                Tooltip.create(Component.translatable("maplemodmenu.config.useLogoAsIconFallback.tooltip")),
                (_, val) -> this.useLogoAsIconFallback = val));

        grid.arrangeElements();
        this.scrollableBody = new ScrollableLayout(this.minecraft, grid, this.layout.getContentHeight());
        this.scrollableBody.setMinWidth(LABEL_WIDTH + CONTROL_WIDTH + 10);
        this.scrollableBody.arrangeElements();
        this.layout.addToContents(this.scrollableBody);

        LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
        footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, _ -> this.onClose()).width(120).build());
        footer.addChild(Button.builder(CommonComponents.GUI_DONE, _ -> this.saveAndClose()).width(120).build());

        this.layout.visitWidgets(this::addRenderableWidget);
        this.repositionElements();
    }

    private StringWidget label(String key) {
        return new StringWidget(LABEL_WIDTH, ROW_HEIGHT, Component.translatable(key), this.font);
    }

    private void saveAndClose() {
        this.saveCallback.save(new ConfigValues(
                this.pinUpdatesToTop,
                this.rememberSearchQuery,
                this.useLogoAsIconFallback
        ));
        if (this.lastScreen instanceof ModListScreen modListScreen) {
            modListScreen.reloadEntries();
        }
        this.onClose();
    }

    @Override
    protected void repositionElements() {
        if (this.layout != null) {
            if (this.scrollableBody != null) {
                this.scrollableBody.setMaxHeight(this.layout.getContentHeight());
                this.scrollableBody.arrangeElements();
            }
            this.layout.arrangeElements();
        }
    }

    @Override
    public void onClose() {
        WidgetCompat.setScreen(this.minecraft, this.lastScreen);
    }
}
