package org.anjisuan608.modmenu.fabric;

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
import org.anjisuan608.modmenu.MapleModMenu;
import org.anjisuan608.modmenu.client.gui.ModListScreen;
import org.anjisuan608.modmenu.compat.CycleButtonCompat;
import org.anjisuan608.modmenu.compat.WidgetCompat;
import org.jspecify.annotations.Nullable;

/**
 * Fabric-exclusive configuration screen backed by {@code config/maplemodmenu.json}.
 */
public class FabricConfigScreen extends Screen {
    private static final int LABEL_WIDTH = 190;
    private static final int CONTROL_WIDTH = 110;
    private static final int ROW_HEIGHT = 20;

    private final @Nullable Screen lastScreen;
    private final FabricConfigManager config;
    private boolean pinUpdatesToTop;
    private boolean rememberSearchQuery;
    private boolean useIconAsBannerFallback;
    private boolean showLibraries;
    private boolean showBuiltinMods;
    private boolean countLibraries;
    private boolean countChildren;
    private boolean countHiddenMods;
    private boolean translateModNames;
    private boolean translateModDescriptions;
    private boolean enableUpdateChecks;
    private boolean checkBetaUpdates;
    private boolean checkAlphaUpdates;

    private @Nullable HeaderAndFooterLayout layout;
    private @Nullable ScrollableLayout scrollableBody;

    public FabricConfigScreen(@Nullable Screen lastScreen, FabricConfigManager config) {
        super(Component.translatable("maplemodmenu.config.title"));
        this.lastScreen = lastScreen;
        this.config = config;
        this.pinUpdatesToTop = config.pinUpdatesToTop();
        this.rememberSearchQuery = config.rememberSearchQuery();
        this.useIconAsBannerFallback = config.useIconAsBannerFallback();
        this.showLibraries = config.showLibraries();
        this.showBuiltinMods = config.showBuiltinMods();
        this.countLibraries = config.countLibraries();
        this.countChildren = config.countChildren();
        this.countHiddenMods = config.countHiddenMods();
        this.translateModNames = config.translateModNames();
        this.translateModDescriptions = config.translateModDescriptions();
        this.enableUpdateChecks = config.enableUpdateChecks();
        this.checkBetaUpdates = config.checkBetaUpdates();
        this.checkAlphaUpdates = config.checkAlphaUpdates();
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
        rows.addChild(toggle("maplemodmenu.config.pinUpdatesToTop", this.pinUpdatesToTop,
                (_, val) -> this.pinUpdatesToTop = val));

        rows.addChild(label("maplemodmenu.config.rememberSearchQuery"));
        rows.addChild(toggle("maplemodmenu.config.rememberSearchQuery", this.rememberSearchQuery,
                (_, val) -> this.rememberSearchQuery = val));

        rows.addChild(label("maplemodmenu.config.fabric.useIconAsBannerFallback"));
        rows.addChild(toggle("maplemodmenu.config.fabric.useIconAsBannerFallback", this.useIconAsBannerFallback,
                (_, val) -> this.useIconAsBannerFallback = val));

        rows.addChild(label("maplemodmenu.config.fabric.showLibraries"));
        rows.addChild(toggle("maplemodmenu.config.fabric.showLibraries", this.showLibraries,
                (_, val) -> this.showLibraries = val));

        rows.addChild(label("maplemodmenu.config.fabric.showBuiltinMods"));
        rows.addChild(toggle("maplemodmenu.config.fabric.showBuiltinMods", this.showBuiltinMods,
                (_, val) -> this.showBuiltinMods = val));

        rows.addChild(label("maplemodmenu.config.fabric.countLibraries"));
        rows.addChild(toggle("maplemodmenu.config.fabric.countLibraries", this.countLibraries,
                (_, val) -> this.countLibraries = val));

        rows.addChild(label("maplemodmenu.config.fabric.countChildren"));
        rows.addChild(toggle("maplemodmenu.config.fabric.countChildren", this.countChildren,
                (_, val) -> this.countChildren = val));

        rows.addChild(label("maplemodmenu.config.fabric.countHiddenMods"));
        rows.addChild(toggle("maplemodmenu.config.fabric.countHiddenMods", this.countHiddenMods,
                (_, val) -> this.countHiddenMods = val));

        rows.addChild(label("maplemodmenu.config.fabric.translateModNames"));
        rows.addChild(toggle("maplemodmenu.config.fabric.translateModNames", this.translateModNames,
                (_, val) -> this.translateModNames = val));

        rows.addChild(label("maplemodmenu.config.fabric.translateModDescriptions"));
        rows.addChild(toggle("maplemodmenu.config.fabric.translateModDescriptions", this.translateModDescriptions,
                (_, val) -> this.translateModDescriptions = val));

        rows.addChild(label("maplemodmenu.config.fabric.enableUpdateChecks"));
        rows.addChild(toggle("maplemodmenu.config.fabric.enableUpdateChecks", this.enableUpdateChecks,
                (_, val) -> this.enableUpdateChecks = val));

        rows.addChild(label("maplemodmenu.config.fabric.checkBetaUpdates"));
        rows.addChild(toggle("maplemodmenu.config.fabric.checkBetaUpdates", this.checkBetaUpdates,
                (_, val) -> this.checkBetaUpdates = val));

        rows.addChild(label("maplemodmenu.config.fabric.checkAlphaUpdates"));
        rows.addChild(toggle("maplemodmenu.config.fabric.checkAlphaUpdates", this.checkAlphaUpdates,
                (_, val) -> this.checkAlphaUpdates = val));

        grid.arrangeElements();
        this.scrollableBody = new ScrollableLayout(this.minecraft, grid, this.layout.getContentHeight());
        this.scrollableBody.setMinWidth(LABEL_WIDTH + CONTROL_WIDTH + 10);
        this.scrollableBody.arrangeElements();
        this.layout.addToContents(this.scrollableBody);

        LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
        footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, _ -> this.onClose()).width(120).build());
        footer.addChild(Button.builder(CommonComponents.GUI_DONE, _ -> saveAndClose()).width(120).build());

        this.layout.visitWidgets(this::addRenderableWidget);
        this.repositionElements();
    }

    private StringWidget label(String key) {
        return new StringWidget(LABEL_WIDTH, ROW_HEIGHT, Component.translatable(key), this.font);
    }

    private net.minecraft.client.gui.components.AbstractWidget toggle(
            String key,
            boolean initial,
            java.util.function.BiConsumer<Object, Boolean> onChange
    ) {
        return CycleButtonCompat.createOnOffButton(
                0, 0, CONTROL_WIDTH, ROW_HEIGHT,
                Component.translatable(key),
                initial,
                Tooltip.create(Component.translatable(key + ".tooltip")),
                onChange
        );
    }

    private void saveAndClose() {
        boolean updateSettingsChanged =
                this.config.enableUpdateChecks() != this.enableUpdateChecks
                        || this.config.checkBetaUpdates() != this.checkBetaUpdates
                        || this.config.checkAlphaUpdates() != this.checkAlphaUpdates;

        this.config.setPinUpdatesToTop(this.pinUpdatesToTop);
        this.config.setRememberSearchQuery(this.rememberSearchQuery);
        this.config.setUseIconAsBannerFallback(this.useIconAsBannerFallback);
        this.config.setShowLibraries(this.showLibraries);
        this.config.setShowBuiltinMods(this.showBuiltinMods);
        this.config.setCountLibraries(this.countLibraries);
        this.config.setCountChildren(this.countChildren);
        this.config.setCountHiddenMods(this.countHiddenMods);
        this.config.setTranslateModNames(this.translateModNames);
        this.config.setTranslateModDescriptions(this.translateModDescriptions);
        this.config.setEnableUpdateChecks(this.enableUpdateChecks);
        this.config.setCheckBetaUpdates(this.checkBetaUpdates);
        this.config.setCheckAlphaUpdates(this.checkAlphaUpdates);
        FabricModListPlatform.invalidateDisplayedModCount();

        if (updateSettingsChanged && MapleModMenu.isInitialized() && MapleModMenu.platform() instanceof FabricModListPlatform fabricPlatform) {
            fabricPlatform.retriggerUpdateChecks();
        }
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
