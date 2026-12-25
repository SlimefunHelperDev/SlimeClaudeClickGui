package me.matl114.slimecustomclickgui.modules;

import me.matl114.accessors.gui.ScreenAccess;
import me.matl114.hacks.api.BaseModule;
import me.matl114.hacks.api.ModulePath;
import me.matl114.hacks.modules.task.ClickGui;
import me.matl114.hacks.utils.clickgui.ClickGuiStyle;
import me.matl114.hacks.utils.clickgui.ClickGuiStyles;
import me.matl114.hacks.utils.config.WrapColor;
import me.matl114.managers.Configs;
import me.matl114.managers.config.DoubleRef;
import me.matl114.managers.config.EnumRef;
import me.matl114.managers.config.FlagRef;
import me.matl114.managers.config.IntRef;
import me.matl114.managers.config.NBTRef;
import me.matl114.slimecustomclickgui.SlimePlugin;
import me.matl114.slimecustomclickgui.gui.CustomClickGuiScreen;
import net.minecraft.text.TextColor;
import net.minecraft.util.Identifier;

/** Settings of the custom ClickGui, and its registration as a ClickGui style. */
public final class CustomGuiModule extends BaseModule {
    public static final Identifier STYLE_ID = Identifier.of(SlimePlugin.MOD_ID, "custom");
    public static CustomGuiModule INSTANCE;

    // Every sub path is one collapsible setting group in the ClickGui.
    private final ModulePath settings = makePath(Configs.MISC_CONFIG, "custom-gui");
    private final ModulePath theme = settings.add("theme");
    private final ModulePath layout = settings.add("layout");
    private final ModulePath behavior = settings.add("behavior");

    public final EnumRef<ThemePreset> preset = builder(theme.add("preset"), ThemePreset.class)
            .defaultValue(ThemePreset.GRAPHITE)
            .build();
    public final NBTRef<WrapColor> customBase = builder(theme.add("custom-base"), WrapColor.class)
            .defaultValue(new WrapColor(TextColor.fromRgb(0x181A1F)))
            .show(() -> preset.get() == ThemePreset.CUSTOM)
            .build();
    public final FlagRef overrideAccent = flagBuilder(theme.add("override-accent")).build();
    public final NBTRef<WrapColor> accent = builder(theme.add("accent"), WrapColor.class)
            .defaultValue(new WrapColor(TextColor.fromRgb(0x5DBB63)))
            .show(() -> overrideAccent.get())
            .build();
    public final DoubleRef opacity = doubleBuilder(theme.add("opacity"))
            .defaultValue(0.96)
            .validator(Configs.doubleRange(0.4, 1.0))
            .build();
    public final DoubleRef backdrop = doubleBuilder(theme.add("backdrop"))
            .defaultValue(0.35)
            .validator(Configs.doubleRange(0.0, 0.9))
            .build();
    public final IntRef cornerRadius = intBuilder(theme.add("corner-radius"))
            .defaultValue(4)
            .validator(Configs.intRange(0, 10))
            .build();

    public final IntRef sidebarWidth = intBuilder(layout.add("sidebar-width"))
            .defaultValue(84)
            .validator(Configs.intRange(60, 160))
            .build();
    public final IntRef cardWidth = intBuilder(layout.add("card-width"))
            .defaultValue(118)
            .validator(Configs.intRange(80, 300))
            .build();
    public final IntRef drawerWidth = intBuilder(layout.add("drawer-width"))
            .defaultValue(176)
            .validator(Configs.intRange(130, 320))
            .build();
    public final FlagRef compact = flagBuilder(layout.add("compact")).build();

    public final FlagRef animations = flagBuilder(behavior.add("animations"), true).build();
    public final FlagRef tooltips = flagBuilder(behavior.add("tooltips"), true).build();

    private ClickGuiStyle style;

    public CustomGuiModule() {
        super("CustomGui");
        INSTANCE = this;
    }

    @Override
    public void registerAll() {
        super.registerAll();
        style = ClickGuiStyles.register(new ClickGuiStyle(STYLE_ID, CustomGuiModule::open));
    }

    @Override
    public void unregisterAll() {
        if (style != null) {
            ClickGuiStyles.unregister(style);
            style = null;
        }
        super.unregisterAll();
    }

    private static void open(ClickGui clickGui, ClickGui.ClickGuiMetaData meta) {
        CustomClickGuiScreen screen = new CustomClickGuiScreen(clickGui, meta);
        ScreenAccess.of(screen).addCloseFuture(screen::saveState);
        ScreenAccess.of(screen).openFromCurrent();
    }
}
