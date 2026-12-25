package me.matl114.slimecustomclickgui.gui;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import me.matl114.gui.basic.TextAlign;
import me.matl114.versioned.api.VDrawContext;
import net.minecraft.text.Text;

/** The navigation list: overviews, module groups and tool pages. */
final class Sidebar extends Pane {
    /** A row; without an id it is a caption. {@code count} is shown on the right when it is above zero. */
    record Item(String id, Text label, LongSupplier count) {
        static Item caption(Text label) {
            return new Item(null, label, () -> 0L);
        }
    }

    private static final int ITEM_HEIGHT = 15;
    private static final int CAPTION_HEIGHT = 18;
    private static final int MARGIN = 5;

    private final List<Item> items;
    private final Supplier<String> selected;
    private final Consumer<String> select;

    Sidebar(List<Item> items, Supplier<String> selected, Consumer<String> select) {
        this.items = items;
        this.selected = selected;
        this.select = select;
    }

    private static int heightOf(Item item) {
        return item.id() == null ? CAPTION_HEIGHT : ITEM_HEIGHT;
    }

    @Override
    protected Object paint(VDrawContext context, int mouseX, int mouseY) {
        Palette p = Palette.current();
        int total = MARGIN;
        for (Item item : this.items) total += heightOf(item);
        int y = -this.scroller.update(total, this.height());
        Item hovered = mouseX < 0 ? null : this.itemAt(mouseY);
        String current = this.selected.get();
        int right = this.width() - MARGIN;
        for (Item item : this.items) {
            int bottom = y + heightOf(item);
            if (bottom > 0 && y < this.height()) {
                if (item.id() == null) {
                    Shapes.text(context, item.label(), MARGIN + 5, y + 5, right, bottom, Shapes.fade(p.muted(), 0.75f));
                } else {
                    boolean active = item.id().equals(current);
                    if (active) {
                        Shapes.round(context, MARGIN, y, right, bottom - 1, p.radius(), p.accent());
                    } else if (item == hovered) {
                        Shapes.round(context, MARGIN, y, right, bottom - 1, p.radius(), Shapes.fade(p.muted(), 0.18f));
                    }
                    int color = active ? p.onAccent() : item == hovered ? p.text() : Shapes.mix(p.muted(), p.text(), 0.5f);
                    int textRight = right - 5;
                    long count = item.count().getAsLong();
                    if (count > 0) {
                        Text number = Text.literal(Long.toString(count));
                        Shapes.text(context, number, MARGIN, y, textRight, bottom - 1,
                                active ? p.onAccent() : p.muted(), TextAlign.RIGHT);
                        textRight -= Shapes.textWidth(context, number) + 3;
                    }
                    Shapes.text(context, item.label(), MARGIN + 5, y, textRight, bottom - 1, color);
                }
            }
            y = bottom;
        }
        return hovered;
    }

    private Item itemAt(int mouseY) {
        int y = -this.scroller.offset();
        for (Item item : this.items) {
            int bottom = y + heightOf(item);
            if (mouseY >= y && mouseY < bottom) return item.id() == null ? null : item;
            y = bottom;
        }
        return null;
    }

    @Override
    protected boolean press(int mouseX, int mouseY, int button) {
        Item item = this.itemAt(mouseY);
        if (item == null) return false;
        this.select.accept(item.id());
        return true;
    }
}
