package org.anjisuan608.modmenu.fabric;

import net.minecraft.client.gui.components.Button;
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
 * Fabric-exclusive configuration screen backed by {@code config/maplemodmenu.json}.
 */
public class FabricConfigScreen extends Screen {
    private static final int LABEL_WIDTH = 190;
    private static final int CONTROL_WIDTH = 110;
    private static final int ROW_HEIGHT = 20;

    private final @Nullable Screen lastScreen;
    private final FabricConfigManager config;
    private boolean enableUpdateChecks;
    private boolean showLibraries;
    private boolean countLibraries;
    private boolean countChildren;
    private boolean countHiddenMods;

    private @Nullable HeaderAndFooterLayout layout;

    public FabricConfigScreen(@Nullable Screen lastScreen, FabricConfigManager config) {
        super(Component.translatable("maplemodmenu.config.title"));
        this.lastScreen = lastScreen;
        this.config = config;
        this.enableUpdateChecks = config.enableUpdateChecks();
        this.showLibraries = config.showLibraries();
        this.countLibraries = config.countLibraries();
        this.countChildren = config.countChildren();
        this.countHiddenMods = config.countHiddenMods();
    }

    @Override
    protected void init() {
        super.init();

        this.layout = new HeaderAndFooterLayout(this);
        this.layout.addTitleHeader(this.title, this.font);

        GridLayout grid = new GridLayout().columnSpacing(10).rowSpacing(8);
        GridLayout.RowHelper rows = grid.createRowHelper(2);
        grid.defaultCellSetting().alignVerticallyMiddle();

        rows.addChild(new StringWidget(LABEL_WIDTH, ROW_HEIGHT, Component.translatable("maplemodmenu.config.fabric.enableUpdateChecks"), this.font));
        rows.addChild(CycleButtonCompat.createOnOffButton(
                0, 0, CONTROL_WIDTH, ROW_HEIGHT,
                Component.translatable("maplemodmenu.config.fabric.enableUpdateChecks"),
                this.enableUpdateChecks,
                Tooltip.create(Component.translatable("maplemodmenu.config.fabric.enableUpdateChecks.tooltip")),
                (_, val) -> this.enableUpdateChecks = val));

        rows.addChild(new StringWidget(LABEL_WIDTH, ROW_HEIGHT, Component.translatable("maplemodmenu.config.fabric.showLibraries"), this.font));
        rows.addChild(CycleButtonCompat.createOnOffButton(
                0, 0, CONTROL_WIDTH, ROW_HEIGHT,
                Component.translatable("maplemodmenu.config.fabric.showLibraries"),
                this.showLibraries,
                Tooltip.create(Component.translatable("maplemodmenu.config.fabric.showLibraries.tooltip")),
                (_, val) -> this.showLibraries = val));

        rows.addChild(new StringWidget(LABEL_WIDTH, ROW_HEIGHT, Component.translatable("maplemodmenu.config.fabric.countLibraries"), this.font));
        rows.addChild(CycleButtonCompat.createOnOffButton(
                0, 0, CONTROL_WIDTH, ROW_HEIGHT,
                Component.translatable("maplemodmenu.config.fabric.countLibraries"),
                this.countLibraries,
                Tooltip.create(Component.translatable("maplemodmenu.config.fabric.countLibraries.tooltip")),
                (_, val) -> this.countLibraries = val));

        rows.addChild(new StringWidget(LABEL_WIDTH, ROW_HEIGHT, Component.translatable("maplemodmenu.config.fabric.countChildren"), this.font));
        rows.addChild(CycleButtonCompat.createOnOffButton(
                0, 0, CONTROL_WIDTH, ROW_HEIGHT,
                Component.translatable("maplemodmenu.config.fabric.countChildren"),
                this.countChildren,
                Tooltip.create(Component.translatable("maplemodmenu.config.fabric.countChildren.tooltip")),
                (_, val) -> this.countChildren = val));

        rows.addChild(new StringWidget(LABEL_WIDTH, ROW_HEIGHT, Component.translatable("maplemodmenu.config.fabric.countHiddenMods"), this.font));
        rows.addChild(CycleButtonCompat.createOnOffButton(
                0, 0, CONTROL_WIDTH, ROW_HEIGHT,
                Component.translatable("maplemodmenu.config.fabric.countHiddenMods"),
                this.countHiddenMods,
                Tooltip.create(Component.translatable("maplemodmenu.config.fabric.countHiddenMods.tooltip")),
                (_, val) -> this.countHiddenMods = val));

        this.layout.addToContents(grid);

        LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
        footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, _ -> this.onClose()).width(120).build());
        footer.addChild(Button.builder(CommonComponents.GUI_DONE, _ -> {
            this.config.setEnableUpdateChecks(this.enableUpdateChecks);
            this.config.setShowLibraries(this.showLibraries);
            this.config.setCountLibraries(this.countLibraries);
            this.config.setCountChildren(this.countChildren);
            this.config.setCountHiddenMods(this.countHiddenMods);
            if (this.lastScreen instanceof ModListScreen modListScreen) {
                modListScreen.reloadEntries();
            }
            this.onClose();
        }).width(120).build());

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
    public void onClose() {
        WidgetCompat.setScreen(this.minecraft, this.lastScreen);
    }
}
