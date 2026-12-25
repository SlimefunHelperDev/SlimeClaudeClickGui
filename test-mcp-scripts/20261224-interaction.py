# Test flow: do clicks and keys change exactly the settings they should?
#   Setup: dev client, click-gui-style = slime-custom-clickgui:custom, default window place, default layout settings.
#   Steps: 1. search "boatfly", left click the card twice      -> only its enable flag changes, then changes back
#          2. right click it, click the switch in the drawer   -> same flag; second click restores it
#          3. middle click the card, open "favorites"          -> card listed (screenshot); middle click removes it
#          4. press the inventory key (E)                      -> the screen stays open
#          5. right click the search field                     -> cleared (screenshot)
#          6. open every tool page                             -> no exception, screen still open (screenshots)
#          7. PAPER theme, radius 0, compact cards             -> screenshots; settings restored
#   Pass:  every line says "ok", screenshots look right. Fail: any "FAIL" line.
import sys

from kit import changed, check, config, default_bounds, failures, gui, open_gui, shot

s = open_gui()
X, Y, W, H = default_bounds(s)
CX, CY = X + 84 + 8 + 30, Y + 26 + 20 + 8  # on the name of the first card


def click(x, y, button=0):
    gui(action="click", x=x, y=y, button=button)


def clear():
    click(X + W - 60, Y + 13, 1)


def key(code, mods=0):
    gui(action="key", keyCode=code, modifiers=mods)


def alive():
    return gui(action="list").get("class", "").endswith("CustomClickGuiScreen")


click(X + W - 13, Y + 38)  # a drawer left open by an earlier test would be closed by the right click below
clear()
click(X + 40, Y + 26 + 12)  # all modules
gui(action="type", text="boatfly")
shot("10-boatfly")
d1 = changed(lambda: click(CX, CY))
d2 = changed(lambda: click(CX, CY))
# The protocol reports a module's switch twice: as "enabled" and as the setting it is bound to.
check("card click toggles only BoatFly", bool(d1) and all(k.startswith("Move.BoatFly.") for k in d1)
      and d2 == {k: (b, a) for k, (a, b) in d1.items()}, d1)
click(CX, CY, 1)
shot("11-drawer")
drawer = X + W - 176
d3 = changed(lambda: click(drawer + 18, Y + 26 + 26))
d4 = changed(lambda: click(drawer + 18, Y + 26 + 26))
check("drawer switch toggles the same flag", d3.keys() == d1.keys() == d4.keys(), d3)
click(CX, CY, 2)
clear()
click(X + 40, Y + 26 + 27)
shot("12-favorites")
click(CX, CY, 2)
key(69)
check("inventory key keeps the screen open", alive())
gui(action="scroll", x=X + 40, y=Y + 100, amount=-40)
shot("13-sidebar-end", 0.8)
bottom = Y + H - 4
for i in range(8, 0, -1):
    click(X + 40, bottom - 15 * i + 7)
    shot(f"14-page-{9 - i}")
    check(f"tool page {9 - i} open", alive())
gui(action="scroll", x=X + 40, y=Y + 100, amount=40)
click(X + 40, Y + 26 + 12)
base = "slimefunhelper:Tasks.CustomGui.settings.custom-gui."
config(**{base + "theme.preset": "PAPER"})
shot("15-paper")
config(**{base + "theme.preset": "EMBER", base + "theme.corner-radius": 0, base + "layout.compact": True})
shot("16-ember-compact")
config(**{base + "theme.preset": "GRAPHITE", base + "theme.corner-radius": 4, base + "layout.compact": False})
sys.exit(bool(failures))
