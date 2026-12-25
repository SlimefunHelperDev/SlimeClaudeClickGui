package me.matl114.slimecustomclickgui.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import me.matl114.gui.basic.TextAlign;
import me.matl114.hacks.modules.task.ClickGui;
import me.matl114.slimecustomclickgui.modules.CustomGuiModule;
import me.matl114.utils.ScreenUtils;
import me.matl114.versioned.api.VDrawContext;
import net.minecraft.text.Text;

/** The module cards, in as many columns as fit. Left click switches a module, right click opens its settings. */
final class CardGrid extends Pane {
    private static final int MARGIN = 8;
    private static final int GAP = 5;
    private static final int TITLE_HEIGHT = 18;
    private static final int CARD_HEIGHT = 30;
    private static final int COMPACT_HEIGHT = 18;
    private static final int STAR = 7;

    interface Actions {
        void openSettings(ModuleCatalog.Entry entry);

        void openOriginalSettings(ModuleCatalog.Entry entry);
    }

    private record Card(ModuleCatalog.Entry entry, int x, int y, int width, int height) {
        boolean contains(int px, int py) {
            return px >= this.x && px < this.x + this.width && py >= this.y && py < this.y + this.height;
        }

        /** Left edge of the star, which sits in front of the switch. */
        int starX() {
            return this.x + this.width - 6 - Shapes.SWITCH_WIDTH - 5 - STAR;
        }

        boolean overStar(int px, int py) {
            return px >= this.starX() - 3 && px < this.starX() + STAR + 2 && py < this.y + 17;
        }
    }

    private record Title(ModuleCatalog.Section section, int y) {}

    private final ClickGui clickGui;
    private final ModuleCatalog catalog;
    private final Supplier<String> openModule;
    private final Supplier<Text> emptyMessage;
    private final Actions actions;
    private final Map<String, Motion> switches = new HashMap<>();
    private List<ModuleCatalog.Section> sections = List.of();
    private final List<Card> cards = new ArrayList<>();
    private final List<Title> titles = new ArrayList<>();
    private int contentHeight;

    CardGrid(ClickGui clickGui, ModuleCatalog catalog, Supplier<String> openModule, Supplier<Text> emptyMessage,
            Actions actions) {
        this.clickGui = clickGui;
        this.catalog = catalog;
        this.openModule = openModule;
        this.emptyMessage = emptyMessage;
        this.actions = actions;
    }

    /** The sections stay as given until the next call, so a card does not vanish when it is switched off. */
    void show(List<ModuleCatalog.Section> sections) {
        this.sections = sections;
        this.scroller.reset();
    }

    /** Positions in content coordinates (not scrolled). */
    private void layout() {
        this.cards.clear();
        this.titles.clear();
        CustomGuiModule config = CustomGuiModule.INSTANCE;
        int available = this.width() - 2 * MARGIN;
        int columns = Math.max(1, (available + GAP) / (config.cardWidth.get() + GAP));
        int height = config.compact.get() ? COMPACT_HEIGHT : CARD_HEIGHT;
        int y = 2;
        for (ModuleCatalog.Section section : this.sections) {
            this.titles.add(new Title(section, y));
            y += TITLE_HEIGHT;
            int column = 0;
            for (ModuleCatalog.Entry entry : section.entries()) {
                if (column == columns) {
                    column = 0;
                    y += height + GAP;
                }
                // Spread the rounding over the columns, so the last one ends exactly at the margin.
                int left = column * (available + GAP) / columns;
                int right = (column + 1) * (available + GAP) / columns - GAP;
                this.cards.add(new Card(entry, MARGIN + left, y, right - left, height));
                column++;
            }
            y += height + GAP + 3;
        }
        this.contentHeight = y;
    }

    @Override
    protected Object paint(VDrawContext context, int mouseX, int mouseY) {
        Palette p = Palette.current();
        this.layout();
        int offset = this.scroller.update(this.contentHeight, this.height());
        if (this.cards.isEmpty()) {
            int middle = this.height() / 2;
            Shapes.text(context, this.emptyMessage.get(), MARGIN, middle - 8, this.width() - MARGIN, middle + 8,
                    p.muted(), TextAlign.MIDDLE);
            return null;
        }
        for (Title title : this.titles) {
            int y = title.y() - offset;
            if (y + TITLE_HEIGHT <= 0 || y >= this.height()) continue;
            int right = this.width() - MARGIN;
            Text count = Text.translatable("custom-gui.section.count", title.section().enabledCount(),
                    title.section().entries().size());
            int countWidth = Shapes.textWidth(context, count);
            Shapes.text(context, count, right - countWidth, y, right, y + TITLE_HEIGHT - 2, p.muted());
            Shapes.text(context, title.section().title(), MARGIN + 1, y, right - countWidth - 6, y + TITLE_HEIGHT - 2,
                    p.text());
        }
        Card hovered = mouseX < 0 ? null : this.cardAt(mouseX, mouseY);
        String open = this.openModule.get();
        for (Card card : this.cards) {
            int y = card.y() - offset;
            if (y + card.height() <= 0 || y >= this.height()) continue;
            this.paintCard(context, p, card, y, card == hovered, card.entry().key().equals(open),
                    card == hovered && card.overStar(mouseX, mouseY + offset));
        }
        return hovered == null ? null : hovered.entry();
    }

    private void paintCard(VDrawContext context, Palette p, Card card, int y, boolean hovered, boolean open,
            boolean starHovered) {
        ModuleCatalog.Entry entry = card.entry();
        float on = this.switches
                .computeIfAbsent(entry.key(), key -> new Motion(entry.enabled() ? 1.0f : 0.0f))
                .towards(entry.enabled() ? 1.0f : 0.0f);
        int x1 = card.x();
        int x2 = x1 + card.width();
        int fill = Shapes.mix(hovered ? p.cardHover() : p.card(), p.accent(), 0.13f * on);
        int border = open ? p.muted() : Shapes.mix(p.border(), p.accent(), 0.65f * on);
        Shapes.box(context, x1, y, x2, y + card.height(), p.radius(), fill, border);

        if (entry.flag() != null) {
            Shapes.toggle(context, x2 - 6 - Shapes.SWITCH_WIDTH, y + 4, on, p);
        } else {
            Shapes.chevron(context, x2 - 10, y + 9, false, p.muted());
        }
        boolean favorite = this.catalog.isFavorite(entry);
        if (favorite || hovered) {
            Shapes.star(context, card.starX(), y + 5,
                    favorite ? p.accent() : starHovered ? p.text() : Shapes.fade(p.muted(), 0.6f));
        }
        Shapes.text(context, entry.name(), x1 + 7, y + 1, card.starX() - 3, y + 17,
                Shapes.mix(Shapes.mix(p.muted(), p.text(), 0.75f), p.text(), on));
        if (card.height() == CARD_HEIGHT) {
            Shapes.text(context, entry.summary(), x1 + 7, y + 15, x2 - 6, y + 28, p.muted());
        }
    }

    private Card cardAt(int mouseX, int mouseY) {
        int y = mouseY + this.scroller.offset();
        for (Card card : this.cards) if (card.contains(mouseX, y)) return card;
        return null;
    }

    @Override
    protected boolean press(int mouseX, int mouseY, int button) {
        Card card = this.cardAt(mouseX, mouseY);
        if (card == null) return false;
        ModuleCatalog.Entry entry = card.entry();
        if (button == 2 || button == 0 && card.overStar(mouseX, mouseY + this.scroller.offset())) {
            this.catalog.toggleFavorite(entry);
        } else if (ScreenUtils.hasShiftDown()) {
            this.actions.openOriginalSettings(entry);
        } else if (button == 0 && entry.flag() != null) {
            entry.flag().toggle();
        } else if (button == 0 || button == 1) {
            this.actions.openSettings(entry);
        }
        return true;
    }

    @Override
    protected List<Text> tooltip(Object target) {
        return this.clickGui.getModuleButtonTooltips(((ModuleCatalog.Entry) target).module());
    }
}
