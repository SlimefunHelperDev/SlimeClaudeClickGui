# Test flow: dragging, the drawer's editors, and what is remembered between two openings.
#   Setup: dev client with enableExecuteJs = true in run/config/controller-mcp.json (drags are sent to the screen by
#          script, as the gui tool cannot drag), click-gui-style = slime-custom-clickgui:custom.
#   Steps: 1. middle click the header                    -> default place
#          2. drag the header by (-5, 7)                 -> window moved by that much, size unchanged
#          3. drag the grip by (-60, -30)                -> size smaller by that much, place unchanged
#          4. drag the header far outside                -> window stays inside the screen
#          5. drag the grip far up-left                  -> minimum size 300x170
#          6. BoatFly drawer: right drag a slider        -> exactly one BoatFly value changes; reset button restores it
#          7. CustomGui drawer: arrow of the theme setting -> screenshot; reset restores
#          8. collapse a setting group                   -> screenshot
#          9. close and reopen                           -> same window bounds, view and drawer
#         10. link at the end of the drawer              -> SlimefunHelper's original settings screen; escape returns.
#             (Shift+click does the same but reads the real keyboard, so it has to be tried by hand.)
#   Pass:  every line says "ok", screenshots look right. Fail: any "FAIL" line.
import sys
import time

from PIL import ImageChops, ImageStat

from kit import changed, check, default_bounds, failures, gui, js, open_gui, sheet, shot

s = open_gui()
SW, SH = s["width"], s["height"]
DEFAULT = default_bounds(s)


def bounds():
    v = js("const w = mc.currentScreen.children().get(0); [w.x(), w.y(), w.width(), w.height()].join(',')")["value"]
    return tuple(int(i) for i in v.split(","))


def drag(x1, y1, x2, y2, button=0):
    js(f"""
const Click = Java.type('net.minecraft.client.gui.Click'), Input = Java.type('net.minecraft.client.input.MouseInput');
const at = (x, y) => new Click(x, y, new Input({button}, 0)), s = mc.currentScreen;
s.mouseClicked(at({x1}, {y1}), false);
for (let i = 1; i <= 4; i++) s.mouseDragged(at({x1} + ({x2} - {x1}) * i / 4, {y1} + ({y2} - {y1}) * i / 4), 0, 0);
s.mouseReleased(at({x2}, {y2})); 0""")
    time.sleep(0.15)


def click(x, y, button=0):
    gui(action="click", x=x, y=y, button=button)


def search(text):
    x, y, w, _ = bounds()
    click(x + w - 60, y + 13, 1)
    gui(action="type", text=text)
    time.sleep(0.2)


def reset_window():
    x, y, _, _ = bounds()
    click(x + 60, y + 13, 2)
    time.sleep(0.15)


reset_window()
check("default bounds", bounds() == DEFAULT, bounds())
x, y, w, h = DEFAULT
drag(x + 60, y + 13, x + 55, y + 20)
check("header drag moves", bounds() == (x - 5, y + 7, w, h), bounds())
x, y = x - 5, y + 7
drag(x + w - 4, y + h - 4, x + w - 64, y + h - 34)
check("grip drag resizes", bounds() == (x, y, w - 60, h - 30), bounds())
shot("20-small")
drag(x + 60, y + 13, x + 2000, y + 2000)
bx, by, bw, bh = bounds()
check("window stays on screen", bx + bw == SW and by + bh == SH, bounds())
drag(bx + bw - 4, by + bh - 4, 0, 0)
check("minimum size", bounds()[2:] == (300, 170), bounds())
shot("21-minimum")

reset_window()
x, y, w, h = DEFAULT
right = x + w
CARD = (x + 84 + 38, y + 26 + 28)
RESET_X = right - 16


def open_drawer(text):
    """Searches the module and opens its drawer (closing one that is still open, as a right click toggles it)."""
    click(right - 13, y + 38)
    search(text)
    click(*CARD, button=1)
    time.sleep(0.6)


open_drawer("boatfly")
slider_y = y + 133
before = shot("22-boatfly-drawer")
d = changed(lambda: drag(right - 160, slider_y, right - 90, slider_y, button=1))
check("slider changes one value", len(d) == 1 and all("BoatFly" in k for k in d), d)
d = changed(lambda: click(RESET_X, slider_y))
check("reset restores it", len(d) == 1, d)

open_drawer("customgui")
shot("23-customgui-drawer")
preset_y = y + 138
click(right - 31, preset_y)
shot("24-theme-choices")
click(right - 31, preset_y)
click(RESET_X, preset_y)
click(right - 150, y + 110)
shot("25-group-collapsed")
click(right - 150, y + 110)

drag(x + 60, y + 13, x + 66, y + 8)
click(x + 40, y + 200)
want, a = bounds(), shot("26-before-close", 0.8)
gui(action="close")
time.sleep(0.5)
open_gui()
b = shot("27-reopened", 0.8)
check("same bounds after reopening", bounds() == want, bounds())
bx, by, bw, bh = [2 * i for i in want]
box = (bx + 8, by + 8, bx + bw - 8, by + bh - 8)
diff = ImageStat.Stat(ImageChops.difference(a.crop(box), b.crop(box)).convert("L")).mean[0]
check("same view and drawer after reopening", diff < 3, round(diff, 2))
reset_window()

open_drawer("boatfly")
gui(action="scroll", x=right - 90, y=y + 150, amount=-60)
shot("29-drawer-end", 0.8)
for link_y in range(y + h - 6, y + h - 26, -4):  # the link is the last row
    click(right - 90, link_y)
    time.sleep(0.3)
    if "CustomClickGuiScreen" not in gui(action="list").get("class", ""):
        break
time.sleep(0.4)
name = gui(action="list").get("class", "")
shot("28-original-settings")
check("drawer link opens the original settings", "CustomClickGuiScreen" not in name, name)
gui(action="key", keyCode=256)
time.sleep(0.4)
name = gui(action="list").get("class", "")
check("escape returns", name.endswith("CustomClickGuiScreen"), name)
sheet(["22-boatfly-drawer", "24-theme-choices", "25-group-collapsed", "26-before-close", "27-reopened",
       "28-original-settings", "29-drawer-end"], "sheet-c")
sys.exit(bool(failures))
