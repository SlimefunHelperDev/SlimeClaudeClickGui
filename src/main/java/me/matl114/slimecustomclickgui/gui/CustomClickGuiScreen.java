package me.matl114.slimecustomclickgui.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import me.matl114.gui.FilterService;
import me.matl114.gui.GenericScreen;
import me.matl114.gui.WidgetUtils;
import me.matl114.gui.basic.AbstractElement;
import me.matl114.gui.basic.DrawableWidget;
import me.matl114.gui.basic.ExecutableWidget;
import me.matl114.gui.basic.SubScreenWidget;
import me.matl114.hacks.api.BaseModule;
import me.matl114.hacks.modules.task.ClickGui;
import me.matl114.slimecustomclickgui.modules.CustomGuiModule;
import me.matl114.utils.config.ValueAccessor;
import me.matl114.versioned.api.VDrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;

/**
 * One movable, resizable window: navigation on the left, module cards (or a tool page) in the middle, and the settings
 * of the chosen module in a drawer on the right.
 */
public final class CustomClickGuiScreen extends GenericScreen {
    private static final String VIEW_ALL = "all";
    private static final String VIEW_FAVORITES = "favorites";
    private static final String VIEW_ENABLED = "enabled";
    private static final String GROUP_PREFIX = "group:";
    private static final String PAGE_PREFIX = "page:";

    private static final int HEADER_HEIGHT = 26;
    private static final int DEFAULT_WIDTH = 520;
    private static final int DEFAULT_HEIGHT = 300;
    private static final int MIN_WIDTH = 300;
    private static final int MIN_HEIGHT = 170;
    private static final int GRIP_SIZE = 9;
    private static final int MIN_GRID_WIDTH = 96;
    /** Width SlimefunHelper's own pages are laid out for, scrollbar included; they are scaled down below it. */
    private static final int PAGE_WIDTH = 356;

    private static final int KEY_F = 70;

    private final ClickGui clickGui;
    private final ClickGui.ClickGuiMetaData meta;
    private final ModuleCatalog catalog;
    private final Map<String, BiFunction<Integer, Integer, DrawableWidget>> pages;
    private final Window window = new Window();
    private final Sidebar sidebar;
    private final CardGrid grid;
    private final PaletteElements.Field<String> searchField;
    private final ExecutableWidget searchWidget;
    private final ExecutableWidget closeButton;
    private final ExecutableWidget grip;
    private final ExecutableWidget header;

    private WindowState.Bounds bounds;
    private boolean customBounds;
    private String view;
    private String moduleKey;
    private String search = "";

    private SettingsDrawer drawer;
    private DrawableWidget page;
    private String pageKey;
    private int pageWidth;
    private int pageHeight;
    /** Set by anything that changes which widgets exist or where they are; applied before the next frame. */
    private boolean dirty = true;
    private int laidOutSidebar;
    private int pressedButton = -1;

    public CustomClickGuiScreen(ClickGui clickGui, ClickGui.ClickGuiMetaData meta) {
        super(Text.literal("Custom ClickGui"), 0, 0);
        this.clickGui = clickGui;
        this.meta = meta;
        // The search text is stored with the metadata; one left over from another style would hide most modules.
        this.meta.setSearching("");
        this.pages = clickGui.getExtraSelections(meta);
        WindowState state = WindowState.read(meta.getExtraData(CustomGuiModule.STYLE_ID));
        this.catalog = new ModuleCatalog(clickGui, state.favorites());
        this.bounds = state.bounds().orElse(null);
        this.customBounds = this.bounds != null;
        this.view = this.isKnownView(state.view()) ? state.view() : VIEW_ALL;
        this.moduleKey = this.catalog.find(state.module()) == null ? "" : state.module();

        this.sidebar = new Sidebar(this.createNavigation(), () -> this.isSearching() ? "" : this.view, this::selectView);
        this.grid = new CardGrid(clickGui, this.catalog, () -> this.drawer == null ? "" : this.moduleKey,
                this::emptyMessage, new CardGrid.Actions() {
                    @Override
                    public void openSettings(ModuleCatalog.Entry entry) {
                        CustomClickGuiScreen.this.openDrawer(entry.key().equals(moduleKey) ? "" : entry.key());
                    }

                    @Override
                    public void openOriginalSettings(ModuleCatalog.Entry entry) {
                        CustomClickGuiScreen.this.openOriginal(entry);
                    }
                });
        this.searchField = new PaletteElements.Field<>(FilterService.createFilterValue(
                ValueAccessor.of(() -> this.search, value -> this.search = value), this::onSearchChanged)) {
            @Override
            public boolean onAction(ExecutableWidget element, double mouseX, double mouseY, int button, Type type) {
                if (type == Type.MOUSE_CLICK && button == 1) {
                    this.setText("");
                    return true;
                }
                return super.onAction(element, mouseX, mouseY, button, type);
            }
        };
        this.searchField.setMaxLength(48);
        this.searchField.setTextColor(() -> Palette.current().text());
        this.searchWidget = ExecutableWidget.instance(0, 6, 140, 14).setElementHandler(this.searchField);
        this.closeButton = Box.of(0, 6, 14, 14,
                (context, w, h, hovered) -> Shapes.cross(context, 5, 5,
                        hovered ? Palette.current().text() : Palette.current().muted()),
                (mouseX, mouseY, button) -> {
                    this.close();
                    return true;
                });
        this.grip = ExecutableWidget.instance(0, 0, GRIP_SIZE, GRIP_SIZE).setElementHandler(new DragHandle(true));
        // The hit test of a plain widget keeps the width it was created with, but the header is as wide as the window.
        this.header = new ExecutableWidget(0, 0, 0, HEADER_HEIGHT) {
            @Override
            public boolean isOver(double mouseX, double mouseY) {
                return mouseX >= 0 && mouseX < bounds.width() && mouseY >= 0 && mouseY < HEADER_HEIGHT;
            }
        }.setElementHandler(new DragHandle(false));
        this.showSections();
    }

    // ---- navigation -----------------------------------------------------------------------------------------

    private List<Sidebar.Item> createNavigation() {
        List<Sidebar.Item> items = new ArrayList<>();
        items.add(new Sidebar.Item(VIEW_ALL, Text.translatable("custom-gui.nav.all"), () -> 0L));
        items.add(new Sidebar.Item(VIEW_FAVORITES, Text.translatable("custom-gui.nav.favorites"),
                () -> this.catalog.favorites().size()));
        items.add(new Sidebar.Item(VIEW_ENABLED, Text.translatable("custom-gui.nav.enabled"),
                () -> this.catalog.groups().values().stream().mapToLong(ModuleCatalog.Section::enabledCount).sum()));
        items.add(Sidebar.Item.caption(Text.translatable("custom-gui.nav.groups")));
        this.catalog.groups().forEach((id, section) ->
                items.add(new Sidebar.Item(GROUP_PREFIX + id, section.title(), section::enabledCount)));
        items.add(Sidebar.Item.caption(Text.translatable("custom-gui.nav.tools")));
        for (String key : this.pages.keySet()) {
            items.add(new Sidebar.Item(PAGE_PREFIX + key,
                    Text.translatableWithFallback("widget.click-gui.selection." + key, key), () -> 0L));
        }
        return items;
    }

    private boolean isKnownView(String id) {
        if (id.startsWith(GROUP_PREFIX)) return this.catalog.groups().containsKey(id.substring(GROUP_PREFIX.length()));
        if (id.startsWith(PAGE_PREFIX)) return this.pages.containsKey(id.substring(PAGE_PREFIX.length()));
        return id.equals(VIEW_ALL) || id.equals(VIEW_FAVORITES) || id.equals(VIEW_ENABLED);
    }

    private boolean isSearching() {
        return !this.search.isBlank();
    }

    private boolean isPageShown() {
        return !this.isSearching() && this.view.startsWith(PAGE_PREFIX);
    }

    private void selectView(String id) {
        this.view = id;
        this.search = "";
        this.showSections();
    }

    private void onSearchChanged() {
        this.showSections();
    }

    private void showSections() {
        this.dirty = true;
        if (this.isSearching()) {
            this.grid.show(this.catalog.search(this.search.trim()));
        } else if (this.view.startsWith(GROUP_PREFIX)) {
            this.grid.show(List.of(this.catalog.groups().get(this.view.substring(GROUP_PREFIX.length()))));
        } else {
            this.grid.show(switch (this.view) {
                case VIEW_FAVORITES -> this.catalog.filtered(this.catalog::isFavorite);
                case VIEW_ENABLED -> this.catalog.filtered(ModuleCatalog.Entry::enabled);
                default -> this.catalog.filtered(entry -> true);
            });
        }
    }

    private Text emptyMessage() {
        if (this.isSearching()) return Text.translatable("custom-gui.empty.search");
        return Text.translatable(this.view.equals(VIEW_FAVORITES) ? "custom-gui.empty.favorites" : "custom-gui.empty.enabled");
    }

    private void openDrawer(String key) {
        this.moduleKey = key;
        this.dirty = true;
    }

    private void openOriginal(ModuleCatalog.Entry entry) {
        this.saveState();
        this.clickGui.openConfigurateScreen(entry.module(), this.meta);
    }

    // ---- lifecycle and layout -------------------------------------------------------------------------------

    @Override
    protected void init0() {
        super.init0();
        this.x = 0;
        this.y = 0;
    }

    @Override
    protected void refreshWidgets() {
        super.refreshWidgets();
        this.setBounds(this.customBounds ? this.bounds : this.defaultBounds());
        this.window.addTo(this);
        this.setFocused(this.window);
    }

    private WindowState.Bounds defaultBounds() {
        int width = Math.min(DEFAULT_WIDTH, this.getWidth() - 24);
        int height = Math.min(DEFAULT_HEIGHT, this.getHeight() - 24);
        return new WindowState.Bounds((this.getWidth() - width) / 2, (this.getHeight() - height) / 2, width, height);
    }

    /** Keeps the window inside the screen; a size change lays the content out again. */
    private void setBounds(WindowState.Bounds wanted) {
        int width = clamp(wanted.width(), Math.min(MIN_WIDTH, this.getWidth()), this.getWidth());
        int height = clamp(wanted.height(), Math.min(MIN_HEIGHT, this.getHeight()), this.getHeight());
        int left = clamp(wanted.x(), 0, this.getWidth() - width);
        int top = clamp(wanted.y(), 0, this.getHeight() - height);
        if (this.bounds == null || this.bounds.width() != width || this.bounds.height() != height) this.dirty = true;
        this.bounds = new WindowState.Bounds(left, top, width, height);
        this.window.x(left);
        this.window.y(top);
        this.window.width(width);
        this.window.height(height);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private void layout() {
        this.dirty = false;
        int width = this.bounds.width();
        int height = this.bounds.height();
        this.laidOutSidebar = CustomGuiModule.INSTANCE.sidebarWidth.get();
        int side = Math.min(this.laidOutSidebar, width / 3);
        int contentWidth = width - side;
        int contentHeight = height - HEADER_HEIGHT;

        this.window.clearChildren();
        this.window.addDrawableChild(this.grip);
        this.window.addDrawableChild(this.searchWidget);
        this.window.addDrawableChild(this.closeButton);
        this.window.addDrawableChild(this.header);
        this.window.addDrawableChild(this.sidebar);
        this.grip.x(width - GRIP_SIZE);
        this.grip.y(height - GRIP_SIZE);
        this.closeButton.x(width - 20);
        this.searchWidget.x(width - 24 - this.searchWidget.width());
        this.sidebar.place(0, HEADER_HEIGHT, side, contentHeight - 4);

        if (this.isPageShown()) {
            this.drawer = null;
            this.window.addDrawableChild(this.layoutPage(side, contentWidth, contentHeight - 4));
        } else {
            this.layoutDrawer(contentWidth);
            int drawerWidth = this.drawer == null ? 0 : this.drawer.width();
            if (this.drawer != null) {
                this.drawer.place(width - drawerWidth, HEADER_HEIGHT, contentHeight);
                this.window.addDrawableChild(this.drawer);
            }
            if (drawerWidth < contentWidth) {
                this.grid.place(side, HEADER_HEIGHT, contentWidth - drawerWidth, contentHeight - 4);
                this.window.addDrawableChild(this.grid);
            }
        }
    }

    /** Keeps the open drawer when it still fits, so its scroll position and input focus survive. */
    private void layoutDrawer(int contentWidth) {
        ModuleCatalog.Entry entry = this.catalog.find(this.moduleKey);
        if (entry == null) {
            this.drawer = null;
            return;
        }
        int width = CustomGuiModule.INSTANCE.drawerWidth.get();
        if (contentWidth - width < MIN_GRID_WIDTH) width = contentWidth;
        boolean fits = this.drawer != null && (contentWidth - this.drawer.width() >= MIN_GRID_WIDTH
                || contentWidth == this.drawer.width());
        if (fits && this.drawer.entry() == entry) return;
        this.drawer = new SettingsDrawer(width, this.clickGui, this.meta, this.catalog, entry,
                () -> this.openDrawer(""), () -> this.openOriginal(entry));
    }

    private DrawableWidget layoutPage(int x, int width, int height) {
        String key = this.view.substring(PAGE_PREFIX.length());
        boolean sameSize = this.pageWidth == width && this.pageHeight == height;
        // Pages have a fixed size; while the window is being resized the old one stays until the mouse is released.
        if (this.page == null || !key.equals(this.pageKey) || !sameSize && !this.grip.isDragging()) {
            List<BaseModule> modules = ToolPages.modulesOf(key);
            float scale = modules.isEmpty() ? Math.min(1.0f, width / (float) PAGE_WIDTH) : 1.0f;
            SubScreenWidget holder = new SubScreenWidget(0, HEADER_HEIGHT, width, height) {
                @Override
                public void render0(VDrawContext context, int mouseX, int mouseY, float delta, boolean disableSelect) {
                    context.enableScissor(this.x(), this.y(), this.x() + this.width(), this.y() + this.height());
                    try {
                        super.render0(context, mouseX, mouseY, delta, disableSelect);
                    } finally {
                        context.disableScissor();
                    }
                }
            };
            holder.setTextureScale(scale);
            holder.addDrawableChild(modules.isEmpty()
                    ? this.pages.get(key).apply((int) (width / scale), (int) (height / scale))
                    : ToolPages.create(this.clickGui, this.meta, key, modules, width, height));
            this.page = holder;
            this.pageKey = key;
            this.pageWidth = width;
            this.pageHeight = height;
        }
        this.page.x(x);
        return this.page;
    }

    /** Writes the window's state to the ClickGui metadata. */
    public void saveState() {
        WindowState state = new WindowState(this.customBounds ? Optional.of(this.bounds) : Optional.empty(), this.view,
                this.moduleKey, this.catalog.favorites());
        this.meta.getExtraDatas().put(CustomGuiModule.STYLE_ID, state.write());
        this.clickGui.setClickGuiMeta(this.meta);
    }

    // ---- window ---------------------------------------------------------------------------------------------

    private final class Window extends SubScreenWidget {
        Window() {
            super(0, 0, 0, 0);
        }

        @Override
        public void render0(VDrawContext context, int mouseX, int mouseY, float delta, boolean disableSelect) {
            if (dirty || laidOutSidebar != CustomGuiModule.INSTANCE.sidebarWidth.get()) layout();
            int dim = Shapes.withAlpha(0, (int) Math.round(CustomGuiModule.INSTANCE.backdrop.get() * 255.0));
            context.fill(0, 0, CustomClickGuiScreen.this.getWidth(), CustomClickGuiScreen.this.getHeight(), dim);
            super.render0(context, mouseX, mouseY, delta, disableSelect);
        }

        @Override
        public void renderInDefaultMatrix(
                VDrawContext context, int mouseX, int mouseY, float delta, boolean disableSelect) {
            Palette p = Palette.current();
            int w = this.width();
            int h = this.height();
            int side = sidebar.width();
            Shapes.shadow(context, 0, 0, w, h, p.radius());
            Shapes.round(context, 0, 0, w, HEADER_HEIGHT, p.radius(), p.sidebar(), Shapes.TOP_LEFT | Shapes.TOP_RIGHT);
            Shapes.round(context, 0, HEADER_HEIGHT, side, h, p.radius(), p.sidebar(), Shapes.BOTTOM_LEFT);
            Shapes.round(context, side, HEADER_HEIGHT, w, h, p.radius(), p.window(), Shapes.BOTTOM_RIGHT);
            Shapes.slime(context, 9, 8, p);
            Shapes.text(context, Text.literal("SlimefunHelper"), 24, 0, searchWidget.x() - 6, HEADER_HEIGHT, p.text());

            super.renderInDefaultMatrix(context, mouseX, mouseY, delta, disableSelect);

            if (search.isEmpty() && !searchWidget.isSelected()) {
                Text hint = Text.translatable("custom-gui.search.hint")
                        .setStyle(Style.EMPTY.withColor(TextColor.fromRgb(p.muted() & 0xFFFFFF)));
                Shapes.text(context, hint, searchWidget.x() + 4, searchWidget.y(),
                        searchWidget.x() + searchWidget.width() - 4, searchWidget.y() + searchWidget.height(), p.muted());
            }
            int color = grip.isDragging() ? p.accent() : p.muted();
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j <= i; j++) {
                    context.fill(w - 3 - 2 * j, h - 7 + 2 * i, w - 2 - 2 * j, h - 6 + 2 * i, color);
                }
            }
        }

        @Override
        public boolean isOver(double mouseX, double mouseY) {
            return mouseX >= this.x() && mouseY >= this.y()
                    && mouseX < this.x() + this.width() && mouseY < this.y() + this.height();
        }

        @Override
        public boolean onMouseClicked(double mouseX, double mouseY, int button) {
            pressedButton = button;
            return super.onMouseClicked(mouseX, mouseY, button) || this.isOver(mouseX, mouseY);
        }

        private boolean isTyping() {
            return WidgetUtils.isInputing(this);
        }

        private void focusSearch() {
            this.setSelected(searchWidget);
            searchField.setCursorToEnd(false);
        }

        @Override
        public boolean onKeyPressed(int keyCode, int scanCode, int modifiers) {
            if (keyCode == KEY_F && (modifiers & 0x2) != 0) {
                this.focusSearch();
                return true;
            }
            if (super.onKeyPressed(keyCode, scanCode, modifiers)) return true;
            // Printable keys start a search, so they must not close the screen as the inventory key.
            return !this.isTyping() && !isPageShown() && keyCode >= 32 && keyCode <= 96 && (modifiers & 0x6) == 0;
        }

        /** Typing anywhere searches, unless an input or a tool page wants the text. */
        @Override
        public boolean onCharTyped(char chr, int modifiers) {
            if (super.onCharTyped(chr, modifiers)) return true;
            if (this.isTyping() || isPageShown() || Character.isISOControl(chr) || chr == ' ') return false;
            this.focusSearch();
            return searchWidget.onCharTyped(chr, modifiers);
        }
    }

    /** Moves the window (header) or changes its size (grip). A middle click on the header restores the default. */
    private final class DragHandle extends AbstractElement {
        private final boolean resize;
        private double startX;
        private double startY;
        private WindowState.Bounds start;

        private DragHandle(boolean resize) {
            this.resize = resize;
        }

        @Override
        public boolean onClick(ExecutableWidget element, double mouseX, double mouseY, int button) {
            if (button == 2) {
                customBounds = false;
                setBounds(defaultBounds());
            }
            return true;
        }

        @Override
        public boolean onAction(ExecutableWidget element, double mouseX, double mouseY, int button, Type type) {
            // The window moves under the mouse, so distances are measured in screen coordinates.
            double screenX = mouseX + bounds.x();
            double screenY = mouseY + bounds.y();
            switch (type) {
                case MOUSE_START_DRAG -> {
                    if (pressedButton != 0 || !element.isOver(mouseX, mouseY)) return false;
                    this.startX = screenX;
                    this.startY = screenY;
                    this.start = bounds;
                    return true;
                }
                case MOUSE_DRAG -> {
                    int dx = (int) Math.round(screenX - this.startX);
                    int dy = (int) Math.round(screenY - this.startY);
                    WindowState.Bounds s = this.start;
                    customBounds = true;
                    setBounds(this.resize
                            ? new WindowState.Bounds(s.x(), s.y(),
                                    Math.min(s.width() + dx, CustomClickGuiScreen.this.getWidth() - s.x()),
                                    Math.min(s.height() + dy, CustomClickGuiScreen.this.getHeight() - s.y()))
                            : new WindowState.Bounds(s.x() + dx, s.y() + dy, s.width(), s.height()));
                    return true;
                }
                case MOUSE_RELEASE_DRAG -> {
                    if (this.resize) dirty = true;
                    return true;
                }
                default -> {
                    return super.onAction(element, mouseX, mouseY, button, type);
                }
            }
        }
    }
}
