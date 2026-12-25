package me.matl114.slimecustomclickgui.gui;

import java.util.List;
import java.util.function.Supplier;
import me.matl114.gui.basic.AbstractElement;
import me.matl114.gui.basic.DrawableWidget;
import me.matl114.gui.basic.ExecutableWidget;
import me.matl114.gui.basic.TooltipHandler;
import me.matl114.slimecustomclickgui.modules.CustomGuiModule;
import me.matl114.versioned.api.VDrawContext;
import net.minecraft.text.Text;

/** A widget drawn and clicked through lambdas that work in its own coordinates. */
final class Box extends AbstractElement {
    @FunctionalInterface
    interface Painter {
        void paint(VDrawContext context, int width, int height, boolean hovered);
    }

    @FunctionalInterface
    interface Clicker {
        boolean click(double mouseX, double mouseY, int button);
    }

    private final Painter painter;
    private final Clicker clicker;

    private Box(Painter painter, Clicker clicker) {
        this.painter = painter;
        this.clicker = clicker;
    }

    static ExecutableWidget of(int x, int y, int width, int height, Painter painter, Clicker clicker) {
        return ExecutableWidget.instance(x, y, width, height).setElementHandler(new Box(painter, clicker));
    }

    static ExecutableWidget of(int x, int y, int width, int height, Painter painter, Clicker clicker,
            Supplier<List<Text>> tooltip) {
        Box box = new Box(painter, clicker);
        box.withTooltips(TooltipHandler.of(
                () -> CustomGuiModule.INSTANCE.tooltips.get() ? tooltip.get() : List.<Text>of()));
        return ExecutableWidget.instance(x, y, width, height).setElementHandler(box);
    }

    @Override
    public void renderCentered0(DrawableWidget element, VDrawContext context, int mouseX, int mouseY, float delta,
            float alpha, boolean hovered) {
        this.painter.paint(context, element.width(), element.height(), hovered);
    }

    @Override
    public boolean onClick(ExecutableWidget element, double mouseX, double mouseY, int button) {
        return this.clicker != null && this.clicker.click(mouseX - element.x(), mouseY - element.y(), button);
    }
}
