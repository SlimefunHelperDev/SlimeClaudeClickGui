package me.matl114.slimecustomclickgui.modules;

import me.matl114.managers.config.ConfigEnum;

/** Colour presets: a base colour every surface is derived from, and the accent that goes with it. */
public enum ThemePreset implements ConfigEnum {
    GRAPHITE(0x181A1F, 0x5DBB63),
    MIDNIGHT(0x111827, 0x5B9DFF),
    AUBERGINE(0x1E1826, 0xC792EA),
    EMBER(0x211917, 0xF0894A),
    PAPER(0xF1F3F6, 0x2F8F4E),
    /** Uses the custom-base setting. */
    CUSTOM(0x181A1F, 0x5DBB63);

    public final int base;
    public final int accent;

    ThemePreset(int base, int accent) {
        this.base = base;
        this.accent = accent;
    }

    @Override
    public String getConfigEnumType() {
        return "custom_gui_theme";
    }
}
