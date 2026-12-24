package org.anjisuan608.modmenu.forge;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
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
            boolean useLogoAsIconFallback,
            int maxLogoFileSizeBytes,
            int maxLogoDimension,
            boolean requireSquareLogo,
            double maxLogoAspectRatio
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
    private boolean requireSquareLogo;
    private String maxLogoFileSizeText;
    private String maxLogoDimensionText;
    private String maxLogoAspectRatioText;

    private @Nullable HeaderAndFooterLayout layout;
    private @Nullable ScrollableLayout scrollableBody;
    private @Nullable StringWidget errorLabel;

    public ForgeConfigScreen(@Nullable Screen lastScreen, SaveCallback saveCallback) {
        super(Component.translatable("maplemodmenu.config.title"));
        this.lastScreen = lastScreen;
        this.saveCallback = saveCallback;

        this.pinUpdatesToTop = ForgeConfigManager.pinUpdatesToTop();
        this.rememberSearchQuery = ForgeConfigManager.rememberSearchQuery();
        this.useLogoAsIconFallback = ForgeConfigManager.useLogoAsIconFallback();
        this.requireSquareLogo = ForgeConfigManager.requireSquareLogo();
        this.maxLogoFileSizeText = Integer.toString(ForgeConfigManager.maxLogoFileSizeBytes());
        this.maxLogoDimensionText = Integer.toString(ForgeConfigManager.maxLogoDimension());
        this.maxLogoAspectRatioText = Double.toString(ForgeConfigManager.maxLogoAspectRatio());
    }

    @Override
    protected void init() {
        super.init();

        this.layout = new HeaderAndFooterLayout(this);
        this.layout.addTitleHeader(this.title, this.font);

        LinearLayout body = LinearLayout.vertical().spacing(8);
        body.defaultCellSetting().alignHorizontallyCenter();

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

        rows.addChild(label("maplemodmenu.config.maxLogoFileSizeBytes"));
        EditBox maxFileSizeBox = numberBox("maplemodmenu.config.maxLogoFileSizeBytes", this.maxLogoFileSizeText);
        maxFileSizeBox.setResponder(text -> this.maxLogoFileSizeText = text);
        maxFileSizeBox.setTooltip(Tooltip.create(Component.translatable("maplemodmenu.config.maxLogoFileSizeBytes.tooltip")));
        rows.addChild(maxFileSizeBox);

        rows.addChild(label("maplemodmenu.config.maxLogoDimension"));
        EditBox maxDimensionBox = numberBox("maplemodmenu.config.maxLogoDimension", this.maxLogoDimensionText);
        maxDimensionBox.setResponder(text -> this.maxLogoDimensionText = text);
        maxDimensionBox.setTooltip(Tooltip.create(Component.translatable("maplemodmenu.config.maxLogoDimension.tooltip")));
        rows.addChild(maxDimensionBox);

        rows.addChild(label("maplemodmenu.config.requireSquareLogo"));
        rows.addChild(CycleButtonCompat.createOnOffButton(
                0, 0, CONTROL_WIDTH, ROW_HEIGHT,
                Component.translatable("maplemodmenu.config.requireSquareLogo"),
                this.requireSquareLogo,
                Tooltip.create(Component.translatable("maplemodmenu.config.requireSquareLogo.tooltip")),
                (_, val) -> this.requireSquareLogo = val));

        rows.addChild(label("maplemodmenu.config.maxLogoAspectRatio"));
        EditBox maxAspectRatioBox = numberBox("maplemodmenu.config.maxLogoAspectRatio", this.maxLogoAspectRatioText);
        maxAspectRatioBox.setResponder(text -> this.maxLogoAspectRatioText = text);
        maxAspectRatioBox.setTooltip(Tooltip.create(Component.translatable("maplemodmenu.config.maxLogoAspectRatio.tooltip")));
        rows.addChild(maxAspectRatioBox);

        body.addChild(grid);

        this.errorLabel = new StringWidget(LABEL_WIDTH + CONTROL_WIDTH + 10, this.font.lineHeight, Component.empty(), this.font);
        body.addChild(this.errorLabel);

        body.arrangeElements();
        this.scrollableBody = new ScrollableLayout(this.minecraft, body, this.layout.getContentHeight());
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

    private EditBox numberBox(String key, String value) {
        EditBox box = new EditBox(this.font, CONTROL_WIDTH, ROW_HEIGHT, Component.translatable(key));
        box.setValue(value);
        box.setMaxLength(16);
        return box;
    }

    private void saveAndClose() {
        int maxBytes;
        int maxDim;
        double maxRatio;
        try {
            maxBytes = Integer.parseInt(this.maxLogoFileSizeText.trim());
            if (maxBytes < 1024 || maxBytes > 10 * 1024 * 1024) {
                showError("maplemodmenu.config.error.fileSize");
                return;
            }
        } catch (NumberFormatException e) {
            showError("maplemodmenu.config.error.fileSize");
            return;
        }

        try {
            maxDim = Integer.parseInt(this.maxLogoDimensionText.trim());
            if (maxDim < 16 || maxDim > 4096) {
                showError("maplemodmenu.config.error.dimension");
                return;
            }
        } catch (NumberFormatException e) {
            showError("maplemodmenu.config.error.dimension");
            return;
        }

        try {
            maxRatio = Double.parseDouble(this.maxLogoAspectRatioText.trim());
            if (Double.isNaN(maxRatio) || maxRatio < 1.0 || maxRatio > 8.0) {
                showError("maplemodmenu.config.error.aspectRatio");
                return;
            }
        } catch (NumberFormatException e) {
            showError("maplemodmenu.config.error.aspectRatio");
            return;
        }

        this.saveCallback.save(new ConfigValues(
                this.pinUpdatesToTop,
                this.rememberSearchQuery,
                this.useLogoAsIconFallback,
                maxBytes,
                maxDim,
                this.requireSquareLogo,
                maxRatio
        ));
        if (this.lastScreen instanceof ModListScreen modListScreen) {
            modListScreen.reloadEntries();
        }
        this.onClose();
    }

    private void showError(String translationKey) {
        if (this.errorLabel != null) {
            this.errorLabel.setMessage(Component.translatable(translationKey).withStyle(ChatFormatting.RED));
        }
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
