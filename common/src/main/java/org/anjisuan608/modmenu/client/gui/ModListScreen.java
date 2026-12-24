package org.anjisuan608.modmenu.client.gui;

import static net.minecraft.network.chat.Component.translatable;

import com.google.common.collect.ImmutableList;
import org.anjisuan608.modmenu.MapleModMenu;
import org.anjisuan608.modmenu.api.BlankModDisplayInfo;
import org.anjisuan608.modmenu.api.ImageResource;
import org.anjisuan608.modmenu.api.ModBadge;
import org.anjisuan608.modmenu.api.ModDisplayInfo;
import org.anjisuan608.modmenu.api.ModListPlatform;
import org.anjisuan608.modmenu.client.gui.widget.BackgroundWithPipingWidget;
import org.anjisuan608.modmenu.client.gui.widget.BadgeRowWidget;
import org.anjisuan608.modmenu.client.gui.widget.ResizableTextureImageWidget;
import org.anjisuan608.modmenu.client.gui.widget.SolidColorWidget;
import org.anjisuan608.modmenu.compat.CycleButtonCompat;
import org.anjisuan608.modmenu.compat.RenderCompat;
import org.anjisuan608.modmenu.compat.TextureCompat;
import org.anjisuan608.modmenu.compat.VersionCheckInfo;
import org.anjisuan608.modmenu.compat.WidgetCompat;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractStringWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationSupplier;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.layouts.EqualSpacingLayout;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.GridLayout.RowHelper;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.layouts.LinearLayout.Orientation;
import net.minecraft.client.gui.layouts.SpacerElement;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

/**
 * Overhauled Mod List Screen ported from NeoForge PR #3073.
 * Supports Forge and Fabric via {@link ModListPlatform} and MC 26.1 ~ 26.4.1 via runtime compat helpers.
 */
public class ModListScreen extends Screen {
    private static final int GRAY_RGB = 0xAAAAAA;
    public static final int SIDEBAR_CONTROLS_WIDTH = 150;
    public static final int SIDEBAR_SORT_BUTTON_WIDTH = 50;
    public static final int SIDEBAR_CONTROLS_HEIGHT = Button.DEFAULT_HEIGHT;
    public static final int SIDEBAR_MODS_LIST_WIDTH = 150;
    public static final int INFO_PANEL_WIDTH = 250;
    public static final int INFO_PANEL_FRAME_PADDING = 2;
    public static final int ICON_SIZE = 24;
    public static final int BANNER_HEIGHT = 50;
    private static String lastSearchQuery = "";

    private final @Nullable Screen lastScreen;
    private final ImmutableList<ModDisplayInfo> mods;
    private final Path modsFolder;
    private final ModListPlatform platform;

    private final List<ModsList.Entry> allEntries;
    private final Map<String, List<ModsList.Entry>> childrenByParent = new HashMap<>();
    private final Set<String> expandedParents = new HashSet<>();
    private SortType currentSort = SortType.A_TO_Z;
    private boolean updatingList = false;

    @Nullable
    private HeaderAndFooterLayout layout;
    @Nullable
    private EqualSpacingLayout fixedSidebarLayout;
    @Nullable
    private ModsList displayList;
    @Nullable
    private ModInfoPanel displayPanel;
    @Nullable
    private EditBox search;

    public static ModListScreen create(@Nullable Screen lastScreen) {
        ModListPlatform platform = MapleModMenu.platform();
        return new ModListScreen(
                lastScreen,
                ImmutableList.copyOf(platform.collectMods()),
                platform.getModsFolder(),
                platform
        );
    }

    private ModListScreen(
            @Nullable Screen lastScreen,
            ImmutableList<ModDisplayInfo> mods,
            Path modsFolder,
            ModListPlatform platform
    ) {
        super(translatable("neoforge.screen.mods.title"));
        this.lastScreen = lastScreen;
        this.mods = mods;
        this.modsFolder = modsFolder;
        this.platform = platform;
        this.allEntries = new ArrayList<>(mods.size());
    }

    @Override
    protected void init() {
        super.init();
        this.layout = new HeaderAndFooterLayout(this, 8, 38);

        // Footer
        final LinearLayout footer = layout.addToFooter(new LinearLayout(0, 0, Orientation.HORIZONTAL));
        footer.spacing(4).defaultCellSetting().paddingTop(5);

        footer.addChild(Button.builder(Component.translatable("neoforge.screen.mods.button.open_folder"),
                _ -> WidgetCompat.openPath(modsFolder)).build());
        footer.addChild(Button.builder(CommonComponents.GUI_BACK, _ -> this.onClose()).build());

        // Content
        final GridLayout contentBase = layout.addToContents(new GridLayout()).columnSpacing(-3);
        contentBase.defaultCellSetting().alignVerticallyTop().alignHorizontallyCenter().padding(0);
        final RowHelper contentBaseHelper = contentBase.createRowHelper(3);

        final LinearLayout sidebar = contentBaseHelper.addChild(
                LinearLayout.vertical(),
                contentBaseHelper.newCellSettings().paddingVertical(-INFO_PANEL_FRAME_PADDING)
        );
        sidebar.spacing(6).defaultCellSetting().alignVerticallyTop();
        final LinearLayout main = contentBaseHelper.addChild(LinearLayout.vertical(), 2);

        this.fixedSidebarLayout = sidebar.addChild(
                new EqualSpacingLayout(SIDEBAR_CONTROLS_WIDTH, SIDEBAR_CONTROLS_HEIGHT, EqualSpacingLayout.Orientation.HORIZONTAL)
        );

        this.search = this.fixedSidebarLayout.addChild(new EditBox(
                this.font,
                SIDEBAR_CONTROLS_WIDTH - SIDEBAR_SORT_BUTTON_WIDTH - 4,
                SIDEBAR_CONTROLS_HEIGHT,
                Component.translatable("neoforge.screen.mods.search")
        ) {
            @Override
            public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
                if (WidgetCompat.isRightMouse(event) && this.isMouseOver(event.x(), event.y()) && !this.getValue().isEmpty()) {
                    this.setValue("");
                    return true;
                }
                return super.mouseClicked(event, doubleClick);
            }
        });
        this.search.setHint(Component.translatable("neoforge.screen.mods.search").withStyle(ChatFormatting.GRAY));
        if (this.platform.shouldRememberSearchQuery()) {
            this.search.setValue(lastSearchQuery);
        } else {
            lastSearchQuery = "";
        }
        this.search.setFocused(false);
        this.search.setCanLoseFocus(true);
        this.search.setResponder(value -> {
            lastSearchQuery = this.platform.shouldRememberSearchQuery() ? value : "";
            this.updateModsList();
        });

        this.fixedSidebarLayout.addChild(CycleButtonCompat.createCycleButton(
                0, 0, SIDEBAR_SORT_BUTTON_WIDTH, SIDEBAR_CONTROLS_HEIGHT,
                translatable("neoforge.screen.mods.button.sort"),
                this.currentSort,
                SortType.values(),
                SortType::getName,
                sort -> Tooltip.create(sort.getHover()),
                true,
                (_, newValue) -> {
                    this.currentSort = newValue;
                    this.updateModsList();
                }));

        this.fixedSidebarLayout.arrangeElements();
        this.displayList = sidebar.addChild(new ModsList(this.layout.getContentHeight() - this.fixedSidebarLayout.getHeight() - 5));

        if (this.displayPanel != null) {
            this.displayPanel.reset();
        }
        this.displayPanel = new ModInfoPanel(INFO_PANEL_WIDTH, this.layout.getContentHeight());
        main.addChild(this.displayPanel.getMainLayout());

        this.clearEntries();
        for (ModDisplayInfo mod : mods) {
            this.allEntries.add(this.displayList.new Entry(this.platform.getVersionCheckResult(mod.id()), mod));
        }
        this.updateModsList();

        this.layout.visitWidgets(this::addRenderableWidget);
        this.repositionElements();
    }

    @Override
    protected void repositionElements() {
        if (this.layout == null || this.displayList == null || this.displayPanel == null || this.fixedSidebarLayout == null) {
            return;
        }
        this.displayPanel.updateHeight(this.layout.getContentHeight());
        this.displayList.updateSizeAndPosition(SIDEBAR_MODS_LIST_WIDTH, this.layout.getContentHeight() - this.fixedSidebarLayout.getHeight() - 5, 0);
        this.displayPanel.getMainLayout().arrangeElements();
        this.layout.arrangeElements();
        this.displayList.setScrollAmount(this.displayList.scrollAmount());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (WidgetCompat.isFindShortcut(event) && this.search != null) {
            this.setFocused(this.search);
            this.search.setFocused(true);
            this.search.moveCursorToEnd(false);
            return true;
        }
        if (super.keyPressed(event)) {
            return true;
        }
        if (WidgetCompat.isCopyShortcut(event)) {
            String text = extractFocusedNarrationText();
            if (text != null && !text.isEmpty()) {
                this.minecraft.keyboardHandler.setClipboard(text);
                return true;
            }
        }
        return false;
    }

    private @Nullable String extractFocusedNarrationText() {
        GuiEventListener current = this.getFocused();
        while (current instanceof ContainerEventHandler handler) {
            GuiEventListener child = handler.getFocused();
            if (child == null || child == current) {
                break;
            }
            current = child;
        }
        if (current instanceof ModsList.Entry entry) {
            return entry.getNarration().getString();
        }
        if (current instanceof NarrationSupplier supplier) {
            String narrated = WidgetCompat.collectNarrationText(supplier);
            if (narrated != null && !narrated.isEmpty()) {
                return narrated;
            }
        }
        if (current instanceof net.minecraft.client.gui.components.AbstractWidget widget) {
            String msg = widget.getMessage().getString();
            if (!msg.isEmpty()) {
                return msg;
            }
        }
        return null;
    }

    @Override
    public void onClose() {
        this.clearEntries();
        if (this.displayPanel != null) {
            this.displayPanel.close();
        }
        WidgetCompat.setScreen(this.minecraft, this.lastScreen);
    }

    public void reloadEntries() {
        if (this.displayList == null || this.minecraft == null) {
            return;
        }
        if (!this.platform.shouldRememberSearchQuery()) {
            lastSearchQuery = "";
        }
        this.clearEntries();
        for (ModDisplayInfo mod : this.mods) {
            this.allEntries.add(this.displayList.new Entry(this.platform.getVersionCheckResult(mod.id()), mod));
        }
        this.rebuildParentChildIndex();
        this.updateModsList();
        if (this.displayPanel != null) {
            this.displayPanel.update();
            this.displayPanel.getMainLayout().arrangeElements();
            this.repositionElements();
        }
    }

    private void clearEntries() {
        TextureManager textureManager = this.minecraft.getTextureManager();
        for (ModsList.Entry entry : this.allEntries) {
            TextureCompat.release(textureManager, entry.iconData);
        }
        this.allEntries.clear();
        this.childrenByParent.clear();
    }

    private void rebuildParentChildIndex() {
        this.childrenByParent.clear();
        Set<String> existingIds = new HashSet<>();
        for (ModsList.Entry entry : this.allEntries) {
            existingIds.add(entry.displayInfo.id());
        }

        Map<String, String> parentOf = new HashMap<>();
        for (ModsList.Entry entry : this.allEntries) {
            String id = entry.displayInfo.id();
            String parentId = entry.displayInfo.parentId();
            if (parentId != null && !parentId.isEmpty() && !parentId.equals(id) && existingIds.contains(parentId)) {
                parentOf.put(id, parentId);
            }
        }

        // Detect parent cycles so cyclic entries remain visible as roots instead of disappearing
        Set<String> cycleNodes = new HashSet<>();
        for (String startId : parentOf.keySet()) {
            Set<String> visiting = new HashSet<>();
            String current = startId;
            while (current != null && visiting.add(current)) {
                current = parentOf.get(current);
            }
            if (current != null) {
                String node = current;
                do {
                    cycleNodes.add(node);
                    node = parentOf.get(node);
                } while (node != null && !node.equals(current));
            }
        }
        cycleNodes.forEach(parentOf::remove);

        for (ModsList.Entry entry : this.allEntries) {
            String parentId = parentOf.get(entry.displayInfo.id());
            if (parentId != null) {
                this.childrenByParent.computeIfAbsent(parentId, _ -> new ArrayList<>()).add(entry);
                entry.isChild = true;
            } else {
                entry.isChild = false;
            }
        }
        for (ModsList.Entry entry : this.allEntries) {
            List<ModsList.Entry> kids = this.childrenByParent.get(entry.displayInfo.id());
            entry.childCount = kids != null ? kids.size() : 0;
        }
    }

    private void toggleParentExpanded(String parentId) {
        if (this.displayList == null) {
            return;
        }
        int itemHeight = ICON_SIZE + 4;
        double previousScroll = this.displayList.scrollAmount();
        int oldIndex = findVisibleIndex(parentId);
        double anchorOffset = oldIndex >= 0 ? (oldIndex * itemHeight - previousScroll) : Double.NaN;

        if (!this.expandedParents.add(parentId)) {
            this.expandedParents.remove(parentId);
        }
        this.updateModsList(parentId, anchorOffset);
    }

    private int findVisibleIndex(String modId) {
        if (this.displayList == null) {
            return -1;
        }
        List<ModsList.Entry> children = this.displayList.children();
        for (int i = 0; i < children.size(); i++) {
            if (children.get(i).displayInfo.id().equals(modId)) {
                return i;
            }
        }
        return -1;
    }

    private void updateModsList() {
        this.updateModsList(null, Double.NaN);
    }

    private boolean hasOwnUpdate(ModsList.Entry entry) {
        return entry.checkResult != null
                && entry.checkResult.shouldDrawIndicator()
                && this.platform.isVersionCheckEnabled();
    }

    private boolean groupHasUpdate(ModsList.Entry root) {
        if (hasOwnUpdate(root)) {
            return true;
        }
        List<ModsList.Entry> kids = this.childrenByParent.get(root.displayInfo.id());
        if (kids != null) {
            for (ModsList.Entry kid : kids) {
                if (hasOwnUpdate(kid)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void appendRootGroup(
            ModsList.Entry root,
            boolean groupUpdated,
            List<ModsList.Entry> visible,
            boolean showLibraries,
            boolean showBuiltinMods
    ) {
        root.renderAsChild = false;
        root.isLastChild = false;
        root.renderAsUpdatePinned = groupUpdated;
        visible.add(root);

        List<ModsList.Entry> kids = this.childrenByParent.get(root.displayInfo.id());
        if (kids != null && !kids.isEmpty() && this.expandedParents.contains(root.displayInfo.id())) {
            ArrayList<ModsList.Entry> visibleKids = new ArrayList<>();
            for (ModsList.Entry kid : kids) {
                boolean keepHiddenBecauseUpdated = groupUpdated && hasOwnUpdate(kid);
                if (!keepHiddenBecauseUpdated) {
                    if (!showLibraries && kid.displayInfo.isLibrary()) {
                        continue;
                    }
                    if (!showBuiltinMods && kid.displayInfo.isBuiltin()) {
                        continue;
                    }
                }
                visibleKids.add(kid);
            }
            this.currentSort.sort(visibleKids);
            for (int i = 0; i < visibleKids.size(); i++) {
                ModsList.Entry kid = visibleKids.get(i);
                kid.renderAsChild = true;
                kid.isLastChild = (i == visibleKids.size() - 1);
                kid.renderAsUpdatePinned = groupUpdated;
                visible.add(kid);
            }
        }
    }

    private void updateModsList(@Nullable String anchorModId, double anchorOffset) {
        if (this.displayList == null) {
            return;
        }

        if (this.childrenByParent.isEmpty() && !this.allEntries.isEmpty()) {
            this.rebuildParentChildIndex();
        }

        final double previousScroll = this.displayList.scrollAmount();
        final ModsList.Entry previousSelected = this.displayList.getSelected();

        final boolean showLibraries = this.platform.shouldShowLibraries();
        final boolean showBuiltinMods = this.platform.shouldShowBuiltinMods();
        final boolean pinUpdatesToTop = this.platform.shouldPinUpdatesToTop();
        final String filter = this.search == null ? "" : this.search.getValue().toLowerCase(Locale.ROOT).trim();
        final ArrayList<ModsList.Entry> visible = new ArrayList<>();

        if (!filter.isEmpty()) {
            // Search across all visible mods (including children of collapsed parents)
            ArrayList<ModsList.Entry> matches = new ArrayList<>(this.allEntries);
            this.currentSort.sort(matches);
            ArrayList<ModsList.Entry> updatedMatches = new ArrayList<>();
            ArrayList<ModsList.Entry> normalMatches = new ArrayList<>();
            for (ModsList.Entry entry : matches) {
                boolean hasUpdate = hasOwnUpdate(entry);
                boolean pinned = pinUpdatesToTop && hasUpdate;
                if (!pinned) {
                    if (!showLibraries && entry.displayInfo.isLibrary()) {
                        continue;
                    }
                    if (!showBuiltinMods && entry.displayInfo.isBuiltin()) {
                        continue;
                    }
                }
                String name = entry.displayInfo.displayName().getString().toLowerCase(Locale.ROOT);
                String id = entry.displayInfo.id().toLowerCase(Locale.ROOT);
                if (name.contains(filter) || id.contains(filter)) {
                    entry.renderAsChild = false;
                    entry.isLastChild = false;
                    entry.renderAsUpdatePinned = pinned;
                    if (pinned) {
                        updatedMatches.add(entry);
                    } else {
                        normalMatches.add(entry);
                    }
                }
            }
            visible.addAll(updatedMatches);
            visible.addAll(normalMatches);
        } else {
            // Hierarchical display with parent/child folding
            ArrayList<ModsList.Entry> updatedRoots = new ArrayList<>();
            ArrayList<ModsList.Entry> normalRoots = new ArrayList<>();
            for (ModsList.Entry entry : this.allEntries) {
                if (!entry.isChild) {
                    boolean groupUpdated = pinUpdatesToTop && groupHasUpdate(entry);
                    if (!groupUpdated) {
                        if (!showLibraries && entry.displayInfo.isLibrary()) {
                            continue;
                        }
                        if (!showBuiltinMods && entry.displayInfo.isBuiltin()) {
                            continue;
                        }
                        normalRoots.add(entry);
                    } else {
                        updatedRoots.add(entry);
                    }
                }
            }
            this.currentSort.sort(updatedRoots);
            this.currentSort.sort(normalRoots);

            for (ModsList.Entry root : updatedRoots) {
                appendRootGroup(root, true, visible, showLibraries, showBuiltinMods);
            }
            for (ModsList.Entry root : normalRoots) {
                appendRootGroup(root, false, visible, showLibraries, showBuiltinMods);
            }
        }

        ModsList.Entry nextSelected = null;
        if (previousSelected != null && visible.contains(previousSelected)) {
            nextSelected = previousSelected;
        } else if (previousSelected != null && previousSelected.displayInfo.parentId() != null) {
            String parentId = previousSelected.displayInfo.parentId();
            for (ModsList.Entry candidate : visible) {
                if (candidate.displayInfo.id().equals(parentId)) {
                    nextSelected = candidate;
                    break;
                }
            }
        } else if (visible.size() == 1) {
            nextSelected = visible.getFirst();
        }

        this.updatingList = true;
        try {
            this.displayList.replaceEntries(visible);
            this.displayList.setSelected(nextSelected);
        } finally {
            this.updatingList = false;
        }

        if (this.displayPanel != null && nextSelected != previousSelected) {
            this.displayPanel.updateSelected(nextSelected);
        }

        // Preserve scroll position (or anchor the toggled parent row to the same vertical screen position)
        double targetScroll = previousScroll;
        if (anchorModId != null && !Double.isNaN(anchorOffset)) {
            int newIndex = findVisibleIndex(anchorModId);
            if (newIndex >= 0) {
                targetScroll = newIndex * (ICON_SIZE + 4) - anchorOffset;
            }
        }
        this.displayList.setScrollAmount(targetScroll);
    }

    private TextureCompat.@Nullable LoadedImage loadImage(String type, String modId, ImageResource imageResource, boolean blurred) {
        final IoSupplier<InputStream> resource = imageResource.get(this.minecraft.getResourceManager());
        if (resource == null) {
            MapleModMenu.LOGGER.debug("Failed to find {} resource {} for mod ID {}", type, imageResource, modId);
            return null;
        }

        final NativeImage image;
        try (InputStream imageStream = resource.get()) {
            image = NativeImage.read(imageStream);
        } catch (IOException e) {
            MapleModMenu.LOGGER.warn("Failed to load {} resource {} for mod ID {}", type, imageResource, modId);
            return null;
        }

        final Identifier sprite = Identifier.fromNamespaceAndPath(MapleModMenu.MOD_ID, "mod/" + type + "/" + sanitizeId(modId));
        return TextureCompat.register(this.minecraft.getTextureManager(), sprite, image, blurred);
    }

    public static String sanitizeId(String raw) {
        return raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
    }

    /**
     * Draws a crisp pixel-art triangle centered inside a square icon box so it matches the 24x24 icon size
     * instead of relying on tiny Unicode font glyphs.
     */
    private static void drawToggleTriangle(GuiGraphicsExtractor graphics, int boxX, int boxY, int boxSize, boolean expanded, int color) {
        // 7-step triangle: ~13px base x 7px tall, centered cleanly inside the 24x24 icon
        int halfSpan = 6;
        int depth = 7;
        if (expanded) {
            // Downward-pointing triangle (▾)
            int startY = boxY + (boxSize - depth) / 2;
            int centerX = boxX + boxSize / 2;
            for (int row = 0; row < depth; row++) {
                int span = halfSpan - row;
                RenderCompat.fill(graphics, centerX - span, startY + row, centerX + span + 1, startY + row + 1, color);
            }
        } else {
            // Right-pointing triangle (▸)
            int startX = boxX + (boxSize - depth) / 2;
            int centerY = boxY + boxSize / 2;
            for (int col = 0; col < depth; col++) {
                int span = halfSpan - col;
                RenderCompat.fill(graphics, startX + col, centerY - span, startX + col + 1, centerY + span + 1, color);
            }
        }
    }

    private net.minecraft.network.chat.FormattedText ellipsize(Component text, int maxWidth) {
        if (maxWidth <= 0) {
            return Component.empty();
        }
        if (this.font.width(text) <= maxWidth) {
            return text;
        }
        Component ellipsis = Component.literal("...");
        int ellipsisWidth = this.font.width(ellipsis);
        if (maxWidth <= ellipsisWidth) {
            return ellipsis;
        }
        return net.minecraft.network.chat.FormattedText.composite(
                this.font.substrByWidth(text, maxWidth - ellipsisWidth),
                ellipsis
        );
    }

    private class ModsList extends ObjectSelectionList<ModsList.Entry> {
        public ModsList(int height) {
            super(ModListScreen.this.minecraft, SIDEBAR_MODS_LIST_WIDTH, height, 0, ICON_SIZE + 4);
        }

        @Override
        public void clearEntries() {
            super.clearEntries();
            this.setSelected(null);
        }

        @Override
        public int getRowLeft() {
            return this.getX() + 3;
        }

        @Override
        public int getRowWidth() {
            int rowWidth = this.getWidth() - 6;
            if (this.scrollable()) {
                rowWidth -= this.scrollbarWidth();
            }
            return rowWidth;
        }

        @Override
        protected int scrollBarX() {
            return this.getRight() - this.scrollbarWidth();
        }

        @Override
        public void setSelected(ModsList.@Nullable Entry selectedEntry) {
            super.setSelected(selectedEntry);
            if (ModListScreen.this.updatingList) {
                return;
            }
            if (ModListScreen.this.displayPanel != null) {
                ModListScreen.this.displayPanel.updateSelected(selectedEntry);
            }
            this.refreshScrollAmount();
        }

        class Entry extends ObjectSelectionList.Entry<ModsList.Entry> {
            private static final Identifier UPDATE_INDICATOR_ICON = Identifier.fromNamespaceAndPath(MapleModMenu.MOD_ID, "update_indicator");
            private static final int CHILD_INDENT = 10;
            private static final int TREE_LINE_COLOR = 0xFF6E6E6E;
            private static final int UPDATE_PINNED_BG_COLOR = 0x66093829;
            final @Nullable VersionCheckInfo checkResult;
            final ModDisplayInfo displayInfo;
            final TextureCompat.@Nullable LoadedImage iconData;
            boolean isChild = false;
            boolean renderAsChild = false;
            boolean isLastChild = false;
            boolean renderAsUpdatePinned = false;
            int childCount = 0;

            Entry(@Nullable VersionCheckInfo checkResult, ModDisplayInfo displayInfo) {
                this.checkResult = checkResult;
                this.displayInfo = displayInfo;
                ImageResource icon = displayInfo.icon();
                if (icon != null) {
                    this.iconData = ModListScreen.this.loadImage("icon", displayInfo.id(), icon, displayInfo.iconBlur());
                } else {
                    this.iconData = ModListScreen.this.platform.loadFallbackIcon(
                            ModListScreen.this.minecraft.getTextureManager(),
                            ModListScreen.this.minecraft.getResourceManager(),
                            displayInfo
                    );
                }
            }

            @Override
            public Component getNarration() {
                return Component.translatable(
                        "narrator.select",
                        Component.translatable("neoforge.screen.mods.list.narration", displayInfo.displayName(), displayInfo.version())
                );
            }

            // MC 26.4+
            @Override
            public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
                renderEntry(graphics, hovered);
            }

            // MC 26.1 ~ 26.3
            public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTick) {
                renderEntry(graphics, hovered);
            }

            // MC 26.1 ~ 26.4.1
            @Override
            public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
                boolean left = WidgetCompat.isLeftMouse(event);
                if (left && handleIconToggleClick(event.x(), event.y())) {
                    return true;
                }
                return left;
            }

            // MC 26.1
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                if (button == 0 && handleIconToggleClick(mouseX, mouseY)) {
                    return true;
                }
                return false;
            }

            private boolean handleIconToggleClick(double mouseX, double mouseY) {
                if (this.childCount <= 0) {
                    return false;
                }
                String filter = ModListScreen.this.search == null ? "" : ModListScreen.this.search.getValue().trim();
                if (!filter.isEmpty()) {
                    return false;
                }
                int iconLeft = this.getContentX() + (this.renderAsChild ? CHILD_INDENT : 0);
                int iconTop = this.getContentY();
                if (mouseX >= iconLeft && mouseX <= iconLeft + ICON_SIZE
                        && mouseY >= iconTop && mouseY <= iconTop + ICON_SIZE) {
                    ModListScreen.this.toggleParentExpanded(this.displayInfo.id());
                    return true;
                }
                return false;
            }

            private void renderEntry(GuiGraphicsExtractor graphics, boolean hovered) {
                int left = this.getContentX();
                int top = this.getContentY();
                int rowTop = top - 2;
                int rowBottom = top + ICON_SIZE + 2;
                int midY = this.getContentYMiddle();

                if (this.renderAsUpdatePinned) {
                    RenderCompat.fill(graphics, left - 2, rowTop, this.getContentRight() + 2, rowBottom, UPDATE_PINNED_BG_COLOR);
                }

                if (this.renderAsChild) {
                    int lineX = left + 3;
                    // Vertical trunk line (full height for middle siblings, half height for last child)
                    int lineBottom = this.isLastChild ? midY : rowBottom;
                    RenderCompat.fill(graphics, lineX, rowTop, lineX + 1, lineBottom, TREE_LINE_COLOR);
                    // Horizontal branch line connecting to the child entry
                    RenderCompat.fill(graphics, lineX + 1, midY, lineX + CHILD_INDENT - 1, midY + 1, TREE_LINE_COLOR);
                    left += CHILD_INDENT;
                }

                int textLeft = left + 2;
                boolean canToggle = this.childCount > 0
                        && (ModListScreen.this.search == null || ModListScreen.this.search.getValue().trim().isEmpty());

                if (iconData != null) {
                    RenderCompat.blit(graphics, iconData.sprite(), left, top, 0.0F, 0.0F, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
                } else if (canToggle && hovered) {
                    // Subtle backing square if parent mod has no icon
                    RenderCompat.fill(graphics, left, top, left + ICON_SIZE, top + ICON_SIZE, 0x66000000);
                }

                if (canToggle && hovered) {
                    // Hover overlay expand/collapse button directly over the 24x24 icon
                    boolean expanded = ModListScreen.this.expandedParents.contains(this.displayInfo.id());
                    RenderCompat.fill(graphics, left, top, left + ICON_SIZE, top + ICON_SIZE, 0xAA000000);
                    RenderCompat.fill(graphics, left, top, left + ICON_SIZE, top + 1, 0xCCFFFFFF);
                    RenderCompat.fill(graphics, left, top + ICON_SIZE - 1, left + ICON_SIZE, top + ICON_SIZE, 0xCCFFFFFF);
                    RenderCompat.fill(graphics, left, top + 1, left + 1, top + ICON_SIZE - 1, 0xCCFFFFFF);
                    RenderCompat.fill(graphics, left + ICON_SIZE - 1, top + 1, left + ICON_SIZE, top + ICON_SIZE - 1, 0xCCFFFFFF);
                    drawToggleTriangle(graphics, left, top, ICON_SIZE, expanded, 0xFFFFFFFF);
                } else if (this.childCount > 0 && iconData != null) {
                    // Compact child-count badge when not hovering
                    String countText = Integer.toString(this.childCount);
                    int tw = ModListScreen.this.font.width(countText);
                    int bx = left + ICON_SIZE - tw - 2;
                    int by = top + ICON_SIZE - 9;
                    RenderCompat.fill(graphics, bx - 1, by - 1, bx + tw + 1, by + 9, 0xFF107454);
                    RenderCompat.fill(graphics, bx, by, bx + tw, by + 8, 0xDD093829);
                    graphics.text(ModListScreen.this.font, countText, bx, by, 0xFFE8E8E8);
                }

                if (iconData != null || canToggle) {
                    textLeft += ICON_SIZE + 4;
                }
                int maxTextWidth = this.getContentRight() - textLeft - 4;

                if (checkResult != null && checkResult.shouldDrawIndicator() && ModListScreen.this.platform.isVersionCheckEnabled()) {
                    RenderCompat.blitSprite(
                            graphics,
                            UPDATE_INDICATOR_ICON,
                            this.getContentRight() - 10,
                            midY - 4,
                            8,
                            8
                    );
                    maxTextWidth -= 14;
                }

                top += 4;

                final Language language = Language.getInstance();
                graphics.text(
                        ModListScreen.this.font,
                        language.getVisualOrder(ellipsize(displayInfo.displayName(), maxTextWidth)),
                        textLeft,
                        top,
                        0xFFFFFFFF
                );
                top += ModListScreen.this.font.lineHeight;
                graphics.text(
                        ModListScreen.this.font,
                        language.getVisualOrder(ellipsize(Component.literal(displayInfo.version()), maxTextWidth)),
                        textLeft,
                        top,
                        0xFF000000 + GRAY_RGB
                );
            }
        }
    }

    private class ModInfoPanel implements Closeable {
        private static final int MAIN_PADDING = 4;
        private static final int BUTTON_PANEL_HEIGHT = 26;

        private final int width;
        private final ResizableTextureImageWidget bannerWidget;
        private final MultiLineTextWidget displayNameWidget;
        private final MultiLineTextWidget idAndVersionWidget;
        private final BadgeRowWidget badgesWidget;
        private final MultiLineTextWidget newerVersionWidget;
        private final Button newerVersionButton;
        private final MultiLineTextWidget licenseWidget;
        private final MultiLineTextWidget authorsWidget;
        private final MultiLineTextWidget creditsWidget;
        private final SolidColorWidget separator;
        private final Button homepageButton;
        private final Button issuesButton;
        private final Button configButton;
        private final MultiLineTextWidget descriptionWidget;
        private ModsList.@Nullable Entry selected;
        private TextureCompat.@Nullable LoadedImage bannerData;
        @Nullable
        private UnaryOperator<Screen> configScreenFactory;

        private final LinearLayout mainLayout;
        private final FrameLayout contentFrame;
        private final BackgroundWithPipingWidget backgroundWithPipingWidget;
        private final ScrollableLayout scrollableContentContainer;

        public ModInfoPanel(int width, int height) {
            this.mainLayout = LinearLayout.vertical();
            this.mainLayout.defaultCellSetting().alignHorizontallyCenter();

            this.contentFrame = this.mainLayout.addChild(new FrameLayout(width, height - BUTTON_PANEL_HEIGHT));

            LinearLayout contentLayout = new LinearLayout(0, 0, Orientation.VERTICAL);
            this.width = width;

            contentLayout.addChild(SpacerElement.width(width));

            this.bannerWidget = contentLayout.addChild(
                    new ResizableTextureImageWidget(0, 0, 0, 0, MissingTextureAtlasSprite.getLocation(), 0, 0),
                    contentLayout.newCellSettings().paddingTop(INFO_PANEL_FRAME_PADDING).alignHorizontallyCenter()
            );

            contentLayout.addChild(SpacerElement.height(MAIN_PADDING));

            this.displayNameWidget = buildTextWidget(contentLayout).setCentered(true);
            this.displayNameWidget.setComponentClickHandler(null);
            this.idAndVersionWidget = buildTextWidget(contentLayout).setCentered(true);
            this.badgesWidget = contentLayout.addChild(
                    new BadgeRowWidget(font, width),
                    contentLayout.newCellSettings().paddingTop(2).alignHorizontallyCenter()
            );

            this.newerVersionWidget = contentLayout.addChild(FocusableTextWidget.builder(Component.empty(), font, 2)
                    .alwaysShowBorder(false)
                    .backgroundFill(FocusableTextWidget.BackgroundFill.NEVER)
                    .maxWidth(width)
                    .build()
                    .setCentered(true),
                    contentLayout.newCellSettings().paddingVertical(3));
            this.newerVersionWidget.setComponentClickHandler(this::handleClickEvent);
            this.newerVersionButton = contentLayout.addChild(Button.builder(translatable("neoforge.screen.mods.button.changelog"),
                    _ -> {
                        if (this.selected != null && this.selected.checkResult != null) {
                            this.openChangelogScreen(this.selected.checkResult);
                        }
                    }).build(),
                    contentLayout.newCellSettings().alignHorizontallyCenter());

            contentLayout.addChild(SpacerElement.height(MAIN_PADDING));

            this.licenseWidget = buildTextWidget(contentLayout);
            this.authorsWidget = buildTextWidget(contentLayout);
            this.creditsWidget = buildTextWidget(contentLayout);

            this.separator = contentLayout.addChild(
                    new SolidColorWidget(width - 8, 1).setColor(ARGB.opaque(GRAY_RGB)).calculateShadow(),
                    contentLayout.newCellSettings().paddingVertical(MAIN_PADDING).alignHorizontallyCenter()
            );

            this.descriptionWidget = buildTextWidget(contentLayout);

            this.backgroundWithPipingWidget = this.contentFrame.addChild(new BackgroundWithPipingWidget(
                    ModListScreen.this.minecraft,
                    0, 0,
                    INFO_PANEL_WIDTH + INFO_PANEL_FRAME_PADDING * 2,
                    height - BUTTON_PANEL_HEIGHT + INFO_PANEL_FRAME_PADDING * 2),
                    this.contentFrame.newChildLayoutSettings().padding(-INFO_PANEL_FRAME_PADDING));

            this.scrollableContentContainer = this.contentFrame.addChild(
                    new ScrollableLayout(ModListScreen.this.minecraft, contentLayout, height - BUTTON_PANEL_HEIGHT),
                    this.contentFrame.newChildLayoutSettings().alignVerticallyTop()
            );

            EqualSpacingLayout buttonsLayout = this.mainLayout.addChild(
                    new EqualSpacingLayout(width, BUTTON_PANEL_HEIGHT, EqualSpacingLayout.Orientation.HORIZONTAL)
            );
            buttonsLayout.defaultChildLayoutSetting().alignVerticallyBottom().paddingHorizontal(-INFO_PANEL_FRAME_PADDING);

            final int buttonSpacing = 3;
            final int buttonWidth = width / 3 - (buttonSpacing / 2);
            final int buttonHeight = Button.DEFAULT_HEIGHT;

            this.homepageButton = buttonsLayout.addChild(Button.builder(Component.translatable("neoforge.screen.mods.button.homepage"),
                    _ -> {
                        URI url = displayInfo().displayUrl();
                        if (url != null) {
                            ConfirmLinkScreen.confirmLinkNow(ModListScreen.this, url);
                        }
                    }).size(buttonWidth, buttonHeight).build());
            this.issuesButton = buttonsLayout.addChild(Button.builder(Component.translatable("neoforge.screen.mods.button.issues"),
                    _ -> {
                        URI url = displayInfo().issuesUrl();
                        if (url != null) {
                            ConfirmLinkScreen.confirmLinkNow(ModListScreen.this, url);
                        }
                    }).size(buttonWidth, buttonHeight).build());
            this.configButton = buttonsLayout.addChild(Button.builder(Component.translatable("neoforge.screen.mods.button.config"),
                    _ -> {
                        if (this.configScreenFactory != null) {
                            Screen configScreen = this.configScreenFactory.apply(ModListScreen.this);
                            if (configScreen != null) {
                                WidgetCompat.setScreen(ModListScreen.this.minecraft, configScreen);
                            }
                        }
                    }).size(buttonWidth, buttonHeight).build());

            this.reset();
        }

        private MultiLineTextWidget buildTextWidget(LinearLayout layout) {
            MultiLineTextWidget widget = layout.addChild(FocusableTextWidget.builder(Component.empty(), font, 2)
                    .alwaysShowBorder(false)
                    .backgroundFill(FocusableTextWidget.BackgroundFill.NEVER)
                    .maxWidth(width)
                    .build()
                    .setCentered(false));
            widget.setComponentClickHandler(this::handleClickEvent);
            return widget;
        }

        private void handleClickEvent(Style style) {
            ClickEvent event = style.getClickEvent();
            if (event == null) {
                return;
            }
            switch (event) {
                case ClickEvent.OpenUrl(URI uri) -> ConfirmLinkScreen.confirmLinkNow(ModListScreen.this, uri);
                case ClickEvent.OpenFile openFile -> WidgetCompat.openPath(openFile.file().toPath());
                case ClickEvent.CopyToClipboard(String value) -> minecraft.keyboardHandler.setClipboard(value);
                default -> MapleModMenu.LOGGER.error("Unable to handle click event '{}'", event);
            }
        }

        public LinearLayout getMainLayout() {
            return mainLayout;
        }

        private ModDisplayInfo displayInfo() {
            if (this.selected == null) {
                return BlankModDisplayInfo.INSTANCE;
            }
            return this.selected.displayInfo;
        }

        public void updateHeight(int height) {
            int infoHeight = height - BUTTON_PANEL_HEIGHT;
            this.contentFrame.setMinHeight(infoHeight);
            this.backgroundWithPipingWidget.setHeight(infoHeight);
            this.scrollableContentContainer.setMaxHeight(infoHeight);
        }

        public void updateSelected(ModsList.@Nullable Entry newSelected) {
            if (newSelected == this.selected) {
                return;
            }
            this.selected = newSelected;
            this.update();
            if (ModListScreen.this.displayPanel != null) {
                ModListScreen.this.displayPanel.getMainLayout().arrangeElements();
            }
            if (ModListScreen.this.layout != null) {
                ModListScreen.this.layout.arrangeElements();
            }
            ModListScreen.this.repositionElements();
        }

        private void reset() {
            if (this.bannerData != null) {
                TextureCompat.release(ModListScreen.this.minecraft.getTextureManager(), this.bannerData);
                this.bannerData = null;
            }
            this.bannerWidget.updateResource(MissingTextureAtlasSprite.getLocation(), 0, 0);

            hideTextWidget(this.displayNameWidget);
            hideTextWidget(this.idAndVersionWidget);
            this.badgesWidget.setBadges(List.of());
            WidgetCompat.setVisible(this.badgesWidget, false);
            hideTextWidget(this.newerVersionWidget);
            WidgetCompat.setVisible(this.newerVersionButton, false);
            this.newerVersionButton.active = false;
            this.newerVersionButton.setHeight(0);
            hideTextWidget(this.licenseWidget);
            hideTextWidget(this.authorsWidget);
            hideTextWidget(this.creditsWidget);

            this.homepageButton.active = false;
            this.issuesButton.active = false;
            this.configScreenFactory = null;
            this.configButton.active = false;
            WidgetCompat.setVisible(this.separator, false);
            hideTextWidget(this.descriptionWidget);
        }

        private void hideTextWidget(AbstractStringWidget widget) {
            widget.setMessage(Component.empty());
            WidgetCompat.setVisible(widget, false);
            widget.setHeight(0);
        }

        public void update() {
            reset();
            if (this.selected == null) {
                return;
            }
            ModDisplayInfo displayInfo = this.selected.displayInfo;

            final ImageResource bannerResource = displayInfo.banner();
            if (bannerResource != null) {
                if (displayInfo.id().equals(Identifier.DEFAULT_NAMESPACE)) {
                    float scaleFactor = Math.min(1F, (float) width / 256);
                    int bannerWidth = (int) (256 * scaleFactor);
                    this.bannerWidget.useMinecraftLogo(bannerWidth);
                } else {
                    this.bannerData = loadImage("banner", displayInfo.id(), bannerResource, false);
                    if (this.bannerData != null) {
                        float widthScaleFactor = (float) this.width / this.bannerData.width();
                        float heightScaleFactor = (float) BANNER_HEIGHT / this.bannerData.height();
                        float scaleFactor = Math.min(widthScaleFactor, heightScaleFactor);
                        int bannerWidth = (int) (this.bannerData.width() * scaleFactor);
                        int bannerHeight = (int) (this.bannerData.height() * scaleFactor);
                        this.bannerWidget.updateResource(this.bannerData.sprite(), bannerWidth, bannerHeight);
                    }
                }
            }

            this.displayNameWidget.setMessage(displayInfo.displayName());
            WidgetCompat.setVisible(this.displayNameWidget, true);
            this.idAndVersionWidget.setMessage(Component.translatable(
                    "neoforge.screen.mods.info.subtitle",
                    Component.literal(displayInfo.id()).withStyle(style -> style
                            .withItalic(true)
                            .withHoverEvent(new HoverEvent.ShowText(Component.translatable("neoforge.screen.mods.info.subtitle.modid.click")))
                            .withClickEvent(new ClickEvent.CopyToClipboard(displayInfo.id()))),
                    Component.literal(displayInfo.version()).withStyle(style -> style
                            .withHoverEvent(new HoverEvent.ShowText(Component.translatable("neoforge.screen.mods.info.subtitle.version.click")))
                            .withClickEvent(new ClickEvent.CopyToClipboard(displayInfo.version()))))
                    .withStyle(ChatFormatting.GRAY));
            WidgetCompat.setVisible(this.idAndVersionWidget, true);

            List<ModBadge> badges = displayInfo.badges();
            if (!badges.isEmpty()) {
                this.badgesWidget.setBadges(badges);
                WidgetCompat.setVisible(this.badgesWidget, true);
            }

            VersionCheckInfo checkResult = this.selected.checkResult;
            if (checkResult != null) {
                this.newerVersionWidget.setMessage(Component.translatable(
                        "neoforge.screen.mods.info.update",
                        Component.literal(Objects.toString(checkResult.targetVersion()))
                                .withStyle(style -> style.withItalic(false)))
                        .withStyle(style -> style.withItalic(true)));
                WidgetCompat.setVisible(this.newerVersionWidget, true);

                this.newerVersionButton.setHeight(Button.DEFAULT_HEIGHT);
                WidgetCompat.setVisible(this.newerVersionButton, true);
                this.newerVersionButton.active = true;
            }

            this.licenseWidget.setMessage(Component.translatable(
                    "neoforge.screen.mods.info.license",
                    displayInfo.license().copy().withStyle(ChatFormatting.WHITE).withStyle(style -> style.withBold(false)))
                    .withStyle(ChatFormatting.GRAY).withStyle(style -> style.withBold(true)));
            WidgetCompat.setVisible(this.licenseWidget, true);

            if (containsText(displayInfo.authors())) {
                this.authorsWidget.setMessage(Component.translatable(
                        "neoforge.screen.mods.info.authors",
                        displayInfo.authors().copy().withStyle(ChatFormatting.WHITE).withStyle(style -> style.withBold(false)))
                        .withStyle(ChatFormatting.GRAY).withStyle(style -> style.withBold(true)));
                WidgetCompat.setVisible(this.authorsWidget, true);
            }

            if (containsText(displayInfo.credits())) {
                this.creditsWidget.setMessage(Component.translatable(
                        "neoforge.screen.mods.info.credits",
                        displayInfo.credits().copy().withStyle(ChatFormatting.WHITE).withStyle(style -> style.withBold(false)))
                        .withStyle(ChatFormatting.GRAY).withStyle(style -> style.withBold(true)));
                WidgetCompat.setVisible(this.creditsWidget, true);
            }

            this.homepageButton.active = displayInfo.displayUrl() != null;
            this.issuesButton.active = displayInfo.issuesUrl() != null;
            if (displayInfo.id().equals(Identifier.DEFAULT_NAMESPACE)) {
                this.configScreenFactory = parent -> WidgetCompat.createOptionsScreen(ModListScreen.this.minecraft, parent);
            } else {
                this.configScreenFactory = ModListScreen.this.platform.createConfigScreenFactory(displayInfo);
            }
            this.configButton.active = this.configScreenFactory != null;

            if (containsText(displayInfo.description()) && !displayInfo.description().getString().equals("MISSING DESCRIPTION")) {
                WidgetCompat.setVisible(this.separator, true);
                this.descriptionWidget.setMessage(displayInfo.description());
                WidgetCompat.setVisible(this.descriptionWidget, true);
            }
        }

        private void openChangelogScreen(VersionCheckInfo checkResult) {
            WidgetCompat.setScreen(ModListScreen.this.minecraft, new ChangelogScreen(ModListScreen.this, displayInfo(), checkResult));
        }

        private static boolean containsText(Component component) {
            return !component.getContents().equals(PlainTextContents.EMPTY) && !component.getString().isEmpty();
        }

        @Override
        public void close() {
            this.reset();
        }
    }

    private static final Comparator<ModsList.Entry> COMPARATOR_BY_NAME =
            Comparator.comparing(c -> c.displayInfo.displayName().getString().toLowerCase(Locale.ROOT));

    private enum SortType {
        A_TO_Z("neoforge.screen.mods.sort.a_to_z", list -> list.sort(COMPARATOR_BY_NAME)),
        Z_TO_A("neoforge.screen.mods.sort.z_to_a", list -> list.sort(COMPARATOR_BY_NAME.reversed()));

        private final String translationKey;
        private final Consumer<List<ModsList.Entry>> sorter;

        SortType(String translationKey, Consumer<List<ModsList.Entry>> sorter) {
            this.translationKey = translationKey;
            this.sorter = sorter;
        }

        public Component getName() {
            return Component.translatable(this.translationKey);
        }

        public Component getHover() {
            return Component.translatable(this.translationKey + ".hover");
        }

        public void sort(List<ModsList.Entry> list) {
            sorter.accept(list);
        }
    }
}
