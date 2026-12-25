# Test flow: what does one frame of the ClickGui cost to build?
#   Setup: dev client, enableExecuteJs = true in run/config/controller-mcp.json, click-gui-style = custom.
#   Steps: 1. open the ClickGui, all modules + BoatFly drawer, for corner radius 4 and 0
#          2. render the screen 300 times (after 300 warm-up frames) into a render state of its own, timing each
#   Pass:  prints elements per frame and median ms per frame; compare between two builds.
import time

from kit import config, default_bounds, gui, js, open_gui

s = open_gui()
print("gui size", s["width"], s["height"], "scale", s.get("guiScale"))  # only compare runs of the same size
x, y, w, h = default_bounds(s)
gui(action="click", x=x + 60, y=y + 13, button=2)
gui(action="click", x=x + w - 13, y=y + 38)
gui(action="click", x=x + w - 60, y=y + 13, button=1)
gui(action="type", text="boatfly")
time.sleep(0.3)
gui(action="click", x=x + 122, y=y + 54, button=1)
gui(action="click", x=x + w - 60, y=y + 13, button=1)
gui(action="click", x=x + 40, y=y + 38)
key = "slimefunhelper:Tasks.CustomGui.settings.custom-gui.theme.corner-radius"
for radius in (4, 0):
    config(**{key: radius})
    time.sleep(0.8)
    print("radius", radius, js("""
const State = Java.type('net.minecraft.client.gui.render.state.GuiRenderState');
const Context = Java.type('net.minecraft.client.gui.DrawContext'), System = Java.type('java.lang.System');
const window = mc.currentScreen, times = [];
let last;
for (let i = 0; i < 600; i++) {
  last = new State();
  const context = new Context(mc, last, 0, 0), t = System.nanoTime();
  window.render(context, 0, 0, 0);
  if (i >= 300) times.push(Number(System.nanoTime() - t) / 1e6);
}
let n = 0;
last.forEachSimpleElement(e => { n++; }, Java.type('net.minecraft.client.gui.render.state.GuiRenderState$LayerFilter').ALL);
times.sort((a, b) => a - b);
`elements ${n}, median ${times[150].toFixed(3)} ms, p95 ${times[285].toFixed(3)} ms, fps ${mc.getCurrentFps()}`
""")["value"])
config(**{key: 4})
