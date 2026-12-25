package me.matl114.slimecustomclickgui.gui;

import java.util.List;
import me.matl114.gui.basic.DrawableWidget;
import me.matl114.gui.basic.SubScreenWidget;
import me.matl114.hacks.MainTasks;
import me.matl114.hacks.api.BaseModule;
import me.matl114.hacks.modules.combat.TargetSelector;
import me.matl114.hacks.modules.task.BindCommand;
import me.matl114.hacks.modules.task.ClickGui;
import me.matl114.hacks.modules.task.EventCommand;
import me.matl114.hacks.modules.task.HotkeyList;
import me.matl114.hacks.modules.task.ModuleSettings;
import me.matl114.versioned.api.VDrawContext;
import net.minecraft.text.Text;

/**
 * Most of the ClickGui's extra pages are just the settings of one or two modules; those are shown with this GUI's own
 * rows. A page not known here keeps the widget SlimefunHelper makes for it.
 */
final class ToolPages {
    private static final int TITLE_HEIGHT = 20;
    private static final int MARGIN = 10;
    private static final int MAX_WIDTH = 380;

    private ToolPages() {}

    /** The modules a page consists of; empty for a page that has to come from SlimefunHelper. */
    static List<BaseModule> modulesOf(String page) {
        return switch (page) {
            case "Friends" -> List.of(TargetSelector.INSTANCE);
            case "CmdMacros" -> List.of(BindCommand.INSTANCE, EventCommand.INSTANCE);
            case "Hotkeys" -> List.of(HotkeyList.INSTANCE);
            case "BaseSettings" -> List.of(ModuleSettings.INSTANCE);
            case "GuiSettings" -> List.of(ClickGui.INSTANCE);
            case "Font" -> List.of(MainTasks.getTextFont());
            case "Resources" -> List.of(MainTasks.getCustomResources());
            default -> List.of();
        };
    }

    static DrawableWidget create(
            ClickGui clickGui, ClickGui.ClickGuiMetaData meta, String page, List<BaseModule> modules, int width, int height) {
        int rowsWidth = Math.min(MAX_WIDTH, width - 2 * MARGIN);
        int left = (width - rowsWidth) / 2;
        Text title = Text.translatableWithFallback("widget.click-gui.selection." + page, page);
        SubScreenWidget widget = new SubScreenWidget(0, 0, width, height) {
            @Override
            public void renderInDefaultMatrix(
                    VDrawContext context, int mouseX, int mouseY, float delta, boolean disableSelect) {
                Shapes.text(context, title, left, 0, left + rowsWidth, TITLE_HEIGHT - 2, Palette.current().text());
                super.renderInDefaultMatrix(context, mouseX, mouseY, delta, disableSelect);
            }
        };
        return widget.addDrawableChild(new DrawerList(left, TITLE_HEIGHT,
                new SettingsRows(clickGui, meta, rowsWidth).forPage(modules), () -> Math.max(0, height - TITLE_HEIGHT)));
    }
}
