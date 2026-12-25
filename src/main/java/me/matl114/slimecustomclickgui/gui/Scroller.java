package me.matl114.slimecustomclickgui.gui;

import me.matl114.versioned.api.VDrawContext;

/** Scroll position of a self-drawn pane, with a thin scrollbar that can be dragged. */
final class Scroller {
    private static final int WHEEL_STEP = 26;
    private static final int GRAB_WIDTH = 6;

    private final Motion position = new Motion(0.0f);
    private float target;
    private int contentHeight;
    private int viewHeight;
    private double grabOffset;

    /** Declares this frame's sizes and returns the offset to draw the content at. */
    int update(int contentHeight, int viewHeight) {
        this.contentHeight = contentHeight;
        this.viewHeight = viewHeight;
        this.target = this.clamp(this.target);
        return Math.round(this.position.towards(this.target));
    }

    int offset() {
        return Math.round(this.position.value());
    }

    void reset() {
        this.target = 0.0f;
        this.position.jump(0.0f);
    }

    boolean wheel(double amount) {
        if (this.max() == 0) return false;
        this.target = this.clamp(this.target - (float) amount * WHEEL_STEP);
        return true;
    }

    private int max() {
        return Math.max(0, this.contentHeight - this.viewHeight);
    }

    private float clamp(float value) {
        return Math.max(0.0f, Math.min(this.max(), value));
    }

    private int thumbHeight() {
        return Math.max(12, this.viewHeight * this.viewHeight / Math.max(1, this.contentHeight));
    }

    private int thumbTop() {
        return this.max() == 0 ? 0 : Math.round((this.viewHeight - this.thumbHeight()) * this.position.value() / this.max());
    }

    void paint(VDrawContext context, int right, int top, Palette p) {
        if (this.max() == 0) return;
        int y = top + this.thumbTop();
        Shapes.round(context, right - 3, y, right - 1, y + this.thumbHeight(), p.radius() == 0 ? 0 : 1, p.border());
    }

    /** Starts a drag when the press is on the bar; y is relative to the top of the view. */
    boolean grab(double x, double y, int right) {
        if (this.max() == 0 || x < right - GRAB_WIDTH || x >= right || y < 0 || y >= this.viewHeight) return false;
        double inThumb = y - this.thumbTop();
        this.grabOffset = inThumb >= 0 && inThumb < this.thumbHeight() ? inThumb : this.thumbHeight() / 2.0;
        this.drag(y);
        return true;
    }

    void drag(double y) {
        double travel = Math.max(1, this.viewHeight - this.thumbHeight());
        this.target = this.clamp((float) ((y - this.grabOffset) / travel * this.max()));
        this.position.jump(this.target);
    }
}
