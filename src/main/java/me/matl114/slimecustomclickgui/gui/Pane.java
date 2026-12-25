package me.matl114.slimecustomclickgui.gui;

import java.util.List;
import java.util.Optional;
import me.matl114.gui.basic.DrawableWidget;
import me.matl114.slimecustomclickgui.modules.CustomGuiModule;
import me.matl114.versioned.api.VDrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** A scrollable, self-drawn region. Subclasses draw and get clicks in the region's own coordinates. */
abstract class Pane extends DrawableWidget {
    private static final long TOOLTIP_DELAY_MS = 450;

    protected final Scroller scroller = new Scroller();
    private boolean dragging;
    private Object hovered;
    private long hoveredSince;

    Pane() {
        super(0, 0, 0, 0);
    }

    void place(int x, int y, int width, int height) {
        this.x(x);
        this.y(y);
        this.width(width);
        this.height(height);
    }

    /** mouseX and mouseY are -1 when the mouse is elsewhere. Returns what is under the mouse, or null. */
    protected abstract Object paint(VDrawContext context, int mouseX, int mouseY);

    protected abstract boolean press(int mouseX, int mouseY, int button);

    protected List<Text> tooltip(Object target) {
        return List.of();
    }

    @Override
    public void renderInDefaultMatrix(VDrawContext context, int mouseX, int mouseY, float delta, boolean disableSelect) {
        boolean over = this.currentMouseHighlighting && !this.dragging;
        context.enableScissor(0, 0, this.width(), this.height());
        Object target;
        try {
            target = this.paint(context, over ? mouseX - this.x() : -1, over ? mouseY - this.y() : -1);
            this.scroller.paint(context, this.width(), 0, Palette.current());
        } finally {
            context.disableScissor();
        }
        if (target != this.hovered) {
            this.hovered = target;
            this.hoveredSince = System.currentTimeMillis();
        }
    }

    @Override
    public void renderAbsolute(VDrawContext context, int mouseX, int mouseY, float delta, boolean disableSelect) {
        if (this.hovered == null || !CustomGuiModule.INSTANCE.tooltips.get()) return;
        // Delayed, as the tooltip covers the neighbours the mouse may be on its way to.
        if (System.currentTimeMillis() - this.hoveredSince < TOOLTIP_DELAY_MS) return;
        List<Text> lines = this.tooltip(this.hovered);
        if (!lines.isEmpty()) context.drawTooltip(lines, Optional.empty(), mouseX, mouseY);
    }

    @Override
    public boolean canSelect() {
        return true;
    }

    @Override
    public boolean isOver(double mouseX, double mouseY) {
        return mouseX >= this.x() && mouseY >= this.y()
                && mouseX < this.x() + this.width() && mouseY < this.y() + this.height();
    }

    @Override
    public boolean onMouseClicked(double mouseX, double mouseY, int button) {
        if (!this.isOver(mouseX, mouseY)) return false;
        this.hoveredSince = System.currentTimeMillis();
        this.press((int) (mouseX - this.x()), (int) (mouseY - this.y()), button);
        return true;
    }

    @Override
    public boolean onMouseReleased(double mouseX, double mouseY, int button) {
        return false;
    }

    @Override
    public boolean onMouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        return this.isOver(mouseX, mouseY) && this.scroller.wheel(verticalAmount);
    }

    @Override
    public boolean startDrag(Screen screen, double mouseX, double mouseY) {
        this.dragging = this.scroller.grab(mouseX - this.x(), mouseY - this.y(), this.width());
        return this.dragging;
    }

    @Override
    public boolean onMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (!this.dragging) return false;
        this.scroller.drag(mouseY - this.y());
        return true;
    }

    @Override
    public void releaseDrag(Screen screen, double mouseX, double mouseY) {
        this.dragging = false;
    }

    @Override
    public boolean isDragging() {
        return this.dragging;
    }
}
