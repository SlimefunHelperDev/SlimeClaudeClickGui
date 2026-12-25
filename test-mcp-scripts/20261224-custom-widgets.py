# Test flow: do the widgets modules add themselves fit into the narrow settings drawer?
#   Setup: dev client on a SlimefunHelper with BaseModule.customWidgetLayout, click-gui-style = custom.
#   Steps: for each module that has a label + editor row of its own: search it, open its drawer, scroll to the end;
#          for KitReplenish also open SlimefunHelper's original screen (330 wide)
#   Pass:  by eye in out/custom-widgets.png: every row has a readable label and an editor that ends inside the drawer.
import time

from kit import default_bounds, gui, open_gui, sheet, shot

MODULES = ["ChatExtra", "RemoteCommand", "ElytraJump", "KitReplenish", "ServerStorage"]
names = []
for module in MODULES:
    s = open_gui()
    x, y, w, h = default_bounds(s)
    right = x + w
    gui(action="click", x=x + 60, y=y + 13, button=2)
    gui(action="click", x=right - 13, y=y + 38)
    gui(action="click", x=right - 60, y=y + 13, button=1)
    gui(action="type", text=module)
    time.sleep(0.3)
    gui(action="click", x=x + 122, y=y + 54, button=1)
    time.sleep(0.4)
    gui(action="scroll", x=right - 90, y=y + 150, amount=-80)
    names.append(f"50-{module}")
    shot(names[-1], 0.9)
for link_y in range(y + h - 6, y + h - 26, -4):
    gui(action="click", x=right - 90, y=link_y)
    time.sleep(0.3)
    if "CustomClickGuiScreen" not in gui(action="list").get("class", ""):
        break
names.append("50-original")
shot(names[-1], 0.5)
gui(action="key", keyCode=256)
sheet(names, "custom-widgets")
