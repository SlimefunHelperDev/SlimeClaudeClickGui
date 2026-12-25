package me.matl114.slimecustomclickgui.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import me.matl114.gui.ConditionalWidget;
import me.matl114.gui.WidgetUtils;
import me.matl114.gui.basic.BoundedScrollListWidget;
import me.matl114.gui.basic.ContentDelegateWidget;
import me.matl114.gui.basic.DrawableWidget;
import me.matl114.gui.basic.DynamicContentWidget;
import me.matl114.gui.basic.DynamicListWidget;
import me.matl114.gui.basic.SubScreenWidget;
import me.matl114.gui.basic.TextAlign;
import me.matl114.gui.complex.config.DefaultedKeyValueInputWidget;
import me.matl114.hacks.api.BaseModule;
import me.matl114.hacks.api.WrapperConfigRef;
import me.matl114.hacks.modules.task.ClickGui;
import me.matl114.managers.config.FlagRef;
import me.matl114.managers.config.Ref;
import me.matl114.renderer.TextRenderers;
import me.matl114.utils.ChatUtils;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

/** Builds the list of a module's settings: a switch per boolean, SlimefunHelper's own editor for everything else. */
final class SettingsRows {
    private static final int LINE_HEIGHT = 10;
    private static final int LABEL_HEIGHT = 12;
    private static final int EDITOR_HEIGHT = 14;
    private static final int FLAG_HEIGHT = 16;
    private static final int GROUP_HEIGHT = 17;

    private final ClickGui clickGui;
    private final ClickGui.ClickGuiMetaData meta;
    private final int width;

    SettingsRows(ClickGui clickGui, ClickGui.ClickGuiMetaData meta, int width) {
        this.clickGui = clickGui;
        this.meta = meta;
        this.width = width;
    }

    /** Everything about one module: description, settings, the module's own widgets, link to the original screen. */
    DynamicListWidget forDrawer(ModuleCatalog.Entry entry, Runnable openOriginal) {
        DynamicListWidget list = new DynamicListWidget(0, 0, this.width);
        this.addDescription(list, entry.description());
        this.addModule(list, entry.module(), this.width);
        list.addDrawableChild(Box.of(0, 6, this.width, EDITOR_HEIGHT,
                (context, w, h, hovered) -> {
                    Palette p = Palette.current();
                    Shapes.text(context, Text.translatable("custom-gui.drawer.open-original"), 0, 0, w, h,
                            hovered ? p.accent() : p.muted(), TextAlign.MIDDLE);
                },
                (mouseX, mouseY, button) -> {
                    openOriginal.run();
                    return true;
                }));
        return list;
    }

    /** The settings of several modules below each other, for a tool page. */
    DynamicListWidget forPage(List<BaseModule> modules) {
        DynamicListWidget list = new DynamicListWidget(0, 0, this.width);
        // A list inside a module's own widgets has SlimefunHelper's scrollbar on its right, outside its own width.
        for (BaseModule module : modules) {
            this.addModule(list, module, this.width - BoundedScrollListWidget.SCROLLBAR_WIDTH);
        }
        return list;
    }

    private void addModule(DynamicListWidget list, BaseModule module, int customWidth) {
        List<WrapperConfigRef<?>> configs = module.getEditableConfig();
        Map<String, List<WrapperConfigRef<?>>> grouped = this.clickGui.collectConfigSubGroups(configs);
        if (this.clickGui.shouldUseConfigSubGroups(grouped)) {
            grouped.forEach((prefix, members) -> {
                if (this.clickGui.shouldShowConfigSubGroupHead(prefix)) {
                    WidgetUtils.addConditionalWidgets(list, List.of(this.createGroup(module, prefix, members)));
                } else {
                    this.addSettings(list, members);
                }
            });
        } else {
            this.addSettings(list, configs);
        }
        module.addCustomWidgets(list::addDrawableChild, customWidth, EDITOR_HEIGHT, 3, PaletteElements.INSTANCE);
    }

    private void addDescription(DynamicListWidget list, List<Text> description) {
        List<OrderedText> lines = new ArrayList<>();
        for (Text line : description) lines.addAll(TextRenderers.get().wrapLines(line, this.width));
        if (lines.isEmpty()) return;
        list.addDrawableChild(Box.of(0, 0, this.width, lines.size() * LINE_HEIGHT + 5,
                (context, w, h, hovered) -> {
                    int color = Palette.current().muted();
                    for (int i = 0; i < lines.size(); i++) {
                        context.drawText(context.getTextDrawer(), lines.get(i), 0, i * LINE_HEIGHT + 1, color, false);
                    }
                },
                null));
    }

    private void addSettings(DynamicListWidget list, List<WrapperConfigRef<?>> configs) {
        List<ConditionalWidget> rows = new ArrayList<>();
        for (WrapperConfigRef<?> config : configs) {
            rows.add(new ConditionalWidget(config::shouldShow,
                    config.ref() instanceof FlagRef flag ? this.createFlag(config, flag) : this.createSetting(config)));
        }
        WidgetUtils.addConditionalWidgets(list, rows);
    }

    private ConditionalWidget createGroup(BaseModule module, String prefix, List<WrapperConfigRef<?>> configs) {
        String key = this.clickGui.getConfigSubGroupMetaKey(module, prefix);
        this.meta.checkSubGroupDefault(key);
        BooleanSupplier open = () -> this.meta.isSubGroupExpanded(key);
        Text title = this.clickGui.getConfigSubGroupTitle(prefix);
        DynamicListWidget group = new DynamicListWidget(0, 0, this.width);
        group.addDrawableChild(Box.of(0, 0, this.width, GROUP_HEIGHT,
                (context, w, h, hovered) -> {
                    Palette p = Palette.current();
                    Shapes.chevron(context, 3, h / 2, open.getAsBoolean(), hovered ? p.text() : p.accent());
                    Shapes.text(context, title, 11, 0, w, h, p.accent());
                },
                (mouseX, mouseY, button) -> {
                    this.meta.setSubGroupExpanded(key, !open.getAsBoolean());
                    return true;
                }));
        DynamicListWidget rows = new DynamicListWidget(0, 0, this.width);
        this.addSettings(rows, configs);
        group.addDrawableChild(new DynamicContentWidget<>(() -> open.getAsBoolean() ? rows : null, 0, 0));
        return new ConditionalWidget(() -> configs.stream().anyMatch(WrapperConfigRef::shouldShow), group);
    }

    private DrawableWidget createFlag(WrapperConfigRef<?> config, FlagRef flag) {
        Text name = nameOf(config);
        Motion on = new Motion(flag.get() ? 1.0f : 0.0f);
        return Box.of(0, 0, this.width, FLAG_HEIGHT,
                (context, w, h, hovered) -> {
                    Palette p = Palette.current();
                    Shapes.text(context, name, 0, 0, w - Shapes.SWITCH_WIDTH - 5, h,
                            hovered || flag.get() ? p.text() : Shapes.mix(p.muted(), p.text(), 0.6f));
                    Shapes.toggle(context, w - Shapes.SWITCH_WIDTH, 3, on.towards(flag.get() ? 1.0f : 0.0f), p);
                },
                (mouseX, mouseY, button) -> {
                    flag.toggle();
                    return true;
                },
                tooltipOf(config, name));
    }

    /** The setting's name with SlimefunHelper's own editor and reset button below it. */
    private DrawableWidget createSetting(WrapperConfigRef<?> config) {
        Text name = nameOf(config);
        DynamicListWidget row = new DynamicListWidget(0, 0, this.width);
        row.addDrawableChild(Box.of(0, 1, this.width, LABEL_HEIGHT,
                (context, w, h, hovered) -> {
                    Palette p = Palette.current();
                    Shapes.text(context, name, 0, 0, w, h, hovered ? p.text() : Shapes.mix(p.muted(), p.text(), 0.6f));
                },
                null, tooltipOf(config, name)));
        // Grows with whatever the editor opens below itself (the choices of an enum), so the list can scroll to it.
        SubScreenWidget editor = new SubScreenWidget(0, 0, this.width, EDITOR_HEIGHT + 4) {
            @Override
            public int height() {
                return Math.max(super.height(), contentBottom(this) + 4);
            }
        };
        editor.addDrawableChild(this.createEditor(config));
        return row.addDrawableChild(editor);
    }

    private <T> DrawableWidget createEditor(WrapperConfigRef<T> config) {
        Ref<T> ref = config.ref();
        try {
            return new DefaultedKeyValueInputWidget<T>(0, 0, this.width, EDITOR_HEIGHT, 0, 0, this.width,
                    ref, config.keyName(), PaletteElements.INSTANCE) {
                @Override
                public DrawableWidget createKeyLabel() {
                    return new SubScreenWidget(0, 0, 0, 0);
                }
            };
        } catch (UnsupportedOperationException | IllegalStateException exception) {
            // The setting has no editor of its own.
            return Box.of(0, 0, this.width, EDITOR_HEIGHT, (context, w, h, hovered) -> Shapes.text(context,
                    Text.translatable("custom-gui.drawer.not-editable"), 0, 0, w, h, Palette.current().muted()), null);
        }
    }

    private static Text nameOf(WrapperConfigRef<?> config) {
        return Text.translatableWithFallback(config.keyName(), config.keyName());
    }

    /** The description; the full name comes first, as the row may cut it off. */
    private static Supplier<List<Text>> tooltipOf(WrapperConfigRef<?> config, Text name) {
        return () -> {
            List<Text> lines = new ArrayList<>();
            lines.add(name);
            lines.addAll(ChatUtils.parseTooltipsTranslation(config.keyName() + ".tooltips", ""));
            return lines;
        };
    }

    /** Lowest edge of everything shown inside the widget, in the widget's own coordinates. */
    private static int contentBottom(SubScreenWidget widget) {
        int bottom = 0;
        for (DrawableWidget child : widget.childrenRenderOrder()) {
            bottom = Math.max(bottom, child.y() + child.height());
            Object content = child instanceof ContentDelegateWidget<?> delegate ? delegate.getDelegate() : child;
            if (content instanceof SubScreenWidget inner) {
                int offset = child == inner ? child.y() : child.y() + inner.y();
                bottom = Math.max(bottom, offset + contentBottom(inner));
            }
        }
        return bottom;
    }
}
