package me.matl114.slimecustomclickgui.gui;

import me.matl114.slimecustomclickgui.modules.CustomGuiModule;
import me.matl114.slimecustomclickgui.modules.ThemePreset;

/**
 * ARGB colours of one frame. Every surface is a step from the theme's base colour, so any base gives a full theme.
 *
 * @param icon background behind SlimefunHelper's white icons, or 0 where none is needed
 */
public record Palette(
        int window, int sidebar, int card, int cardHover, int field, int border, int text, int muted, int accent,
        int onAccent, int danger, int icon, int radius) {

    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;

    private record Key(int base, int accent, int alpha, int radius) {}

    private static Key lastKey;
    private static Palette last;

    public static Palette current() {
        CustomGuiModule config = CustomGuiModule.INSTANCE;
        ThemePreset preset = config.preset.get();
        int base = preset == ThemePreset.CUSTOM ? config.customBase.get().asRGB() : preset.base;
        int accent = config.overrideAccent.get() ? config.accent.get().asRGB() : preset.accent;
        Key key = new Key(base, accent, (int) Math.round(config.opacity.get() * 255.0), config.cornerRadius.get());
        if (!key.equals(lastKey)) {
            last = derive(key);
            lastKey = key;
        }
        return last;
    }

    private static Palette derive(Key key) {
        int base = BLACK | key.base();
        int accent = BLACK | key.accent();
        boolean dark = luminance(base) < 0.45f;
        // "Raised" surfaces are lighter in both kinds of theme; text and borders go towards the opposite end.
        int ink = dark ? WHITE : BLACK;
        int text = Shapes.mix(base, ink, dark ? 0.91f : 0.86f);
        return new Palette(
                Shapes.withAlpha(base, key.alpha()),
                Shapes.withAlpha(Shapes.mix(base, BLACK, dark ? 0.28f : 0.05f), key.alpha()),
                dark ? Shapes.mix(base, WHITE, 0.05f) : Shapes.mix(base, WHITE, 0.75f),
                dark ? Shapes.mix(base, WHITE, 0.10f) : WHITE,
                dark ? Shapes.mix(base, BLACK, 0.40f) : WHITE,
                Shapes.mix(base, ink, dark ? 0.14f : 0.16f),
                text,
                Shapes.mix(base, ink, 0.58f),
                accent,
                luminance(accent) > 0.5f ? 0xFF101215 : WHITE,
                0xFFE5534B,
                // SlimefunHelper's icons are white, so a light theme has to put something darker behind them.
                dark ? 0 : Shapes.mix(base, BLACK, 0.55f),
                key.radius());
    }

    private static float luminance(int color) {
        return ((color >> 16 & 0xFF) * 0.299f + (color >> 8 & 0xFF) * 0.587f + (color & 0xFF) * 0.114f) / 255.0f;
    }

    /** Radius of small controls (fields, buttons, switches), which must not exceed the window's own. */
    public int smallRadius() {
        return Math.min(2, this.radius);
    }
}
