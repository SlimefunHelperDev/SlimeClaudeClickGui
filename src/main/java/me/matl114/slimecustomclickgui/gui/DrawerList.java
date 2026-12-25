package me.matl114.slimecustomclickgui.gui;

import java.util.function.IntSupplier;
import me.matl114.gui.basic.BoundedScrollListWidget;
import me.matl114.gui.basic.DynamicListWidget;
import me.matl114.versioned.api.VDrawContext;
import net.minecraft.client.gui.screen.Screen;

/**
 * SlimefunHelper's scroll list with its wide scrollbar clipped away and replaced by a thin one in the margin on the
 * right. Input outside the visible part is ignored, so a half scrolled row cannot be clicked through the header.
 */
final class DrawerList extends BoundedScrollListWidget {
    /** Free space needed right of the list for the scrollbar. */
    static final int BAR_MARGIN = 8;

    private boolean draggingBar;

    DrawerList(int x, int y, DynamicListWidget content, IntSupplier maxHeight) {
        super(x, y, content, maxHeight);
    }

    private boolean inside(double mouseX, double mouseY) {
        return mouseX >= this.x() && mouseX < this.x() + this.width()
                && mouseY >= this.y() && mouseY < this.y() + this.height();
    }

    private boolean overThinBar(double mouseX, double mouseY) {
        return this.isOverflowing() && mouseX >= this.x() + this.width()
                && mouseX < this.x() + this.width() + BAR_MARGIN
                && mouseY >= this.y() && mouseY < this.y() + this.height();
    }

    private int thumbHeight() {
        return Math.max(12, this.height() * this.height() / Math.max(1, this.getContentHeight()));
    }

    private void scrollTo(double mouseY) {
        double travel = Math.max(1, this.height() - this.thumbHeight());
        double top = mouseY - this.y() - this.thumbHeight() / 2.0;
        this.setYOffset((int) Math.round(top / travel * this.getMaxOffset()));
    }

    @Override
    public void render0(VDrawContext context, int mouseX, int mouseY, float delta, boolean disableSelect) {
        int height = this.height();
        if (height <= 0) return;
        context.enableScissor(this.x(), this.y(), this.x() + this.width(), this.y() + height);
        try {
            super.render0(context, mouseX, mouseY, delta, disableSelect || !this.inside(mouseX, mouseY));
        } finally {
            context.disableScissor();
        }
        if (this.isOverflowing()) {
            Palette p = Palette.current();
            int thumb = this.thumbHeight();
            int top = this.y() + (height - thumb) * this.getYOffset() / Math.max(1, this.getMaxOffset());
            int left = this.x() + this.width() + 4;
            Shapes.round(context, left, top, left + 2, top + thumb, p.radius() == 0 ? 0 : 1,
                    this.draggingBar ? p.muted() : p.border());
        }
    }

    @Override
    public boolean isOver(double mouseX, double mouseY) {
        return this.inside(mouseX, mouseY);
    }

    @Override
    public boolean onMouseClicked(double mouseX, double mouseY, int button) {
        return this.inside(mouseX, mouseY) && super.onMouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean onMouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        return this.inside(mouseX, mouseY) && super.onMouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount * 2);
    }

    @Override
    public boolean startDrag(Screen screen, double mouseX, double mouseY) {
        if (this.overThinBar(mouseX, mouseY)) {
            this.draggingBar = true;
            this.scrollTo(mouseY);
            return true;
        }
        return this.inside(mouseX, mouseY) && super.startDrag(screen, mouseX, mouseY);
    }

    @Override
    public boolean onMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (!this.draggingBar) return super.onMouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        this.scrollTo(mouseY);
        return true;
    }

    @Override
    public void releaseDrag(Screen screen, double mouseX, double mouseY) {
        if (this.draggingBar) this.draggingBar = false;
        else super.releaseDrag(screen, mouseX, mouseY);
    }

    @Override
    public boolean isDragging() {
        return this.draggingBar || super.isDragging();
    }
}
