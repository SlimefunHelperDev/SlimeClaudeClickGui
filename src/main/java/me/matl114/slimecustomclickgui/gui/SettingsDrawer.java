package me.matl114.slimecustomclickgui.gui;

import me.matl114.gui.basic.DrawableWidget;
import me.matl114.gui.basic.SubScreenWidget;
import me.matl114.hacks.modules.task.ClickGui;
import me.matl114.managers.config.FlagRef;
import me.matl114.versioned.api.VDrawContext;
import net.minecraft.text.Text;

/** The panel at the right edge of the window with every setting of one module. */
final class SettingsDrawer extends SubScreenWidget {
    private static final int HEADER_HEIGHT = 40;
    private static final int MARGIN = 9;

    private final ModuleCatalog catalog;
    private final ModuleCatalog.Entry entry;
    private final Motion slide = new Motion(1.0f);

    SettingsDrawer(int width, ClickGui clickGui, ClickGui.ClickGuiMetaData meta, ModuleCatalog catalog,
            ModuleCatalog.Entry entry, Runnable close, Runnable openOriginal) {
        super(0, 0, width, 0);
        this.catalog = catalog;
        this.entry = entry;
        this.addDrawableChild(this.createHeader(width, close));
        this.addDrawableChild(new DrawerList(MARGIN, HEADER_HEIGHT,
                new SettingsRows(clickGui, meta, width - 2 * MARGIN).forDrawer(entry, openOriginal),
                () -> Math.max(0, this.height() - HEADER_HEIGHT - 5)));
    }

    ModuleCatalog.Entry entry() {
        return this.entry;
    }

    void place(int x, int y, int height) {
        this.x(x);
        this.y(y);
        this.height(height);
    }

    /** The drawer slides in from the right; its widgets move along, so input always matches what is seen. */
    @Override
    public int x() {
        // The super constructor may ask for the position before the fields of this class exist.
        return super.x() + (this.slide == null ? 0 : Math.round(this.slide.value() * this.width()));
    }

    @Override
    public boolean isOver(double mouseX, double mouseY) {
        return mouseX >= this.x() && mouseX < super.x() + this.width()
                && mouseY >= this.y() && mouseY < this.y() + this.height();
    }

    @Override
    public void render0(VDrawContext context, int mouseX, int mouseY, float delta, boolean disableSelect) {
        this.slide.towards(0.0f);
        int left = super.x();
        context.enableScissor(left, this.y(), left + this.width(), this.y() + this.height());
        try {
            super.render0(context, mouseX, mouseY, delta, disableSelect);
        } finally {
            context.disableScissor();
        }
    }

    @Override
    public void renderInDefaultMatrix(VDrawContext context, int mouseX, int mouseY, float delta, boolean disableSelect) {
        Palette p = Palette.current();
        Shapes.round(context, 0, 0, this.width(), this.height(), p.radius(), Shapes.withAlpha(p.sidebar(), 0xFF),
                Shapes.BOTTOM_RIGHT);
        context.fill(0, 0, 1, this.height(), p.border());
        super.renderInDefaultMatrix(context, mouseX, mouseY, delta, disableSelect);
    }

    // ---- header ---------------------------------------------------------------------------------------------

    private DrawableWidget createHeader(int width, Runnable close) {
        FlagRef flag = this.entry.flag();
        Motion on = new Motion(this.entry.enabled() ? 1.0f : 0.0f);
        int starX = width - MARGIN - 7;
        return Box.of(0, 0, width, HEADER_HEIGHT,
                (context, w, h, hovered) -> {
                    Palette p = Palette.current();
                    Shapes.text(context, this.entry.name(), MARGIN, 4, w - 22, 19, p.text());
                    Shapes.cross(context, w - MARGIN - 6, 9, hovered ? p.text() : p.muted());
                    int textLeft = MARGIN;
                    Text status;
                    if (flag == null) {
                        status = Text.translatable("custom-gui.drawer.no-switch");
                    } else {
                        Shapes.toggle(context, MARGIN, 21, on.towards(flag.get() ? 1.0f : 0.0f), p);
                        textLeft += Shapes.SWITCH_WIDTH + 5;
                        status = Text.translatable(flag.get() ? "custom-gui.drawer.on" : "custom-gui.drawer.off");
                    }
                    Shapes.text(context, status, textLeft, 19, starX - 4, 33, p.muted());
                    Shapes.star(context, starX, 22, this.catalog.isFavorite(this.entry) ? p.accent() : p.border());
                    context.fill(MARGIN, h - 4, w - MARGIN, h - 3, p.border());
                },
                (mouseX, mouseY, button) -> {
                    if (mouseY < 19) {
                        if (mouseX >= width - 22) close.run();
                    } else if (mouseX >= starX - 4) {
                        this.catalog.toggleFavorite(this.entry);
                    } else if (flag != null && mouseY < 34) {
                        flag.toggle();
                    }
                    return true;
                });
    }
}
