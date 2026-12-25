# Test flow: does the custom ClickGui open and does every kind of view draw properly?
#   Setup: dev client; click-gui-style is slime-custom-clickgui:custom (set in run/slimefunhelper/runtime/misc.yml).
#   Steps: 1. open the ClickGui                          -> all modules
#          2. right click the first card                 -> settings drawer
#          3. type a search                              -> search results
#          4. right click the search field               -> search cleared
#   Pass:  screenshots in out/ show the views without overlap or cut-off controls (checked by eye).
from kit import default_bounds, gui, open_gui, shot

s = open_gui()
W, H = s["width"], s["height"]
print(s["class"], W, H)
X, Y, w, h = default_bounds(s)
shot("1-all")
gui(action="click", x=X + 130, y=Y + 26 + 38, button=1)
shot("2-drawer")
gui(action="type", text="fly")
shot("3-search")
gui(action="click", x=X + w - 60, y=Y + 12, button=1)
shot("4-cleared")
