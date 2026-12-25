package me.matl114.slimecustomclickgui.gui;

import java.util.function.BooleanSupplier;
import me.matl114.gui.basic.AbstractElement;
import me.matl114.gui.basic.ButtonAction;
import me.matl114.gui.basic.DrawableWidget;
import me.matl114.gui.basic.ElementHandler;
import me.matl114.gui.basic.TextAlign;
import me.matl114.gui.basic.TextProvider;
import me.matl114.gui.basic.TooltipHandler;
import me.matl114.gui.elements.BoxElement;
import me.matl114.gui.elements.SlidingInputElement;
import me.matl114.gui.elements.TextFieldElement;
import me.matl114.gui.interfaces.CustomElementFactory;
import me.matl114.hacks.utils.config.WrapRGBA;
import me.matl114.hacks.utils.widgets.GuiColorSamplier;
import me.matl114.utils.config.Value;
import me.matl114.utils.config.ValueAccessor;
import me.matl114.utils.config.WrapperFactory;
import me.matl114.versioned.api.VDrawContext;
import net.minecraft.text.TextColor;
import org.jetbrains.annotations.Nullable;

/** SlimefunHelper's setting editors, in the colours and shapes of this GUI. */
final class PaletteElements extends CustomElementFactory {
    static final PaletteElements INSTANCE = new PaletteElements();

    private PaletteElements() {
        super(() -> PaletteColors.INSTANCE);
    }

    @Override
    public ElementHandler createButton(TextProvider provider, TooltipHandler handler, ButtonAction action,
            BooleanSupplier active, BooleanSupplier enable) {
        return new BoxElement(action) {
            @Override
            public void renderCentered0(DrawableWidget element, VDrawContext context, int mouseX, int mouseY,
                    float delta, float alpha, boolean highlighted) {
                Palette p = Palette.current();
                int width = element.getTextureWidth();
                int height = element.getTextureHeight();
                boolean on = enable.getAsBoolean();
                int fill = on ? Shapes.mix(p.card(), p.accent(), 0.22f) : highlighted ? p.cardHover() : p.card();
                // A button without a text gets an icon drawn on top, like the reset button.
                if (p.icon() != 0 && provider.getText(element).getString().isEmpty()) {
                    fill = on || highlighted ? p.icon() : Shapes.mix(p.icon(), p.window(), 0.45f);
                }
                Shapes.box(context, 0, 0, width, height, p.smallRadius(), fill, on || highlighted ? p.accent() : p.border());
                Shapes.text(context, provider.getText(element), 3, 0, width - 3, height,
                        p.text(), TextAlign.MIDDLE);
            }
        }.withTooltips(handler);
    }

    @Override
    public ElementHandler createElement(
            ElementHandler handler, @Nullable TooltipHandler tooltips, @Nullable ButtonAction action) {
        AbstractElement element = new AbstractElement() {
            @Override
            public void renderCentered0(DrawableWidget widget, VDrawContext context, int mouseX, int mouseY,
                    float delta, float alpha, boolean highlighted) {
                Palette p = Palette.current();
                Shapes.round(context, 0, 0, widget.getTextureWidth(), widget.getTextureHeight(), p.smallRadius(), p.icon());
            }
        }.withElement(handler);
        if (tooltips != null) element = element.withTooltips(tooltips);
        if (action != null) element = element.withInputHandler(new BoxElement(action));
        return element;
    }

    @Override
    public <T> ElementHandler createInput(Value<T> value, @Nullable TextAlign align) {
        return new Field<>(value).setTextColor(inputTextColor()).setAlign(align == null ? TextAlign.LEFT : align);
    }

    @Override
    public <T> ElementHandler createSlidingInput(
            Value<T> value, WrapperFactory<Double, T> slider, @Nullable TextAlign align) {
        return new Slider<>(value, slider)
                .setSliderColor(() -> Shapes.withAlpha(Palette.current().accent(), 0x60))
                .setTextColor(inputTextColor())
                .setAlign(align == null ? TextAlign.MIDDLE : align);
    }

    private static void paintField(DrawableWidget element, VDrawContext context, boolean focused, boolean valid) {
        Palette p = Palette.current();
        Shapes.box(context, 0, 0, element.getTextureWidth(), element.getTextureHeight(), p.smallRadius(), p.field(),
                !valid ? p.danger() : focused ? p.accent() : p.border());
    }

    /** Overriding drawsBackground() drops the square vanilla box but keeps the padding that belongs to it. */
    static class Field<T> extends TextFieldElement {
        private final Value<T> value;

        Field(Value<T> value) {
            super(ValueAccessor.of(value::getInput, value::setInput));
            this.value = value;
            this.setMaxLength(32768);
        }

        @Override
        protected boolean drawsBackground() {
            return false;
        }

        @Override
        protected void renderInputBackgroundOverlay(DrawableWidget element, VDrawContext context, int mouseX, int mouseY) {
            paintField(element, context, this.isActive(), this.value.isValidate());
        }
    }

    private static final class Slider<T> extends SlidingInputElement<T> {
        private final Value<T> value;

        Slider(Value<T> value, WrapperFactory<Double, T> slider) {
            super(value, slider);
            this.value = value;
        }

        @Override
        protected boolean drawsBackground() {
            return false;
        }

        @Override
        protected void renderInputBackgroundOverlay(DrawableWidget element, VDrawContext context, int mouseX, int mouseY) {
            paintField(element, context, this.isActive(), this.value.isValidate());
            super.renderInputBackgroundOverlay(element, context, mouseX, mouseY);
        }
    }

    private enum PaletteColors implements GuiColorSamplier {
        INSTANCE;

        private static WrapRGBA wrap(int argb) {
            return new WrapRGBA(TextColor.fromRgb(argb & 0xFFFFFF), argb >>> 24);
        }

        @Override
        public WrapRGBA activeFrameColor() {
            return wrap(Palette.current().accent());
        }

        @Override
        public WrapRGBA inactiveFrameColor() {
            return wrap(Palette.current().border());
        }

        @Override
        public WrapRGBA backgroundColor() {
            return wrap(Palette.current().window());
        }

        @Override
        public WrapRGBA plateColor() {
            return wrap(Palette.current().card());
        }

        @Override
        public WrapRGBA titleColor() {
            return wrap(Palette.current().card());
        }

        @Override
        public WrapRGBA labelColor() {
            return wrap(Palette.current().card());
        }

        @Override
        public WrapRGBA buttonActiveColor() {
            return wrap(Palette.current().cardHover());
        }

        @Override
        public WrapRGBA buttonInactiveColor() {
            return wrap(Palette.current().card());
        }

        @Override
        public WrapRGBA textColor() {
            return wrap(Palette.current().text());
        }

        @Override
        public WrapRGBA textBackground() {
            return wrap(Palette.current().field());
        }

        @Override
        public WrapRGBA sliderColor() {
            return wrap(Palette.current().accent());
        }
    }
}
