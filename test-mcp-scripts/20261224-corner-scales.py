# Test flow: are bordered corners complete at every GUI scale?
#   Setup: dev client, enableExecuteJs = true in run/config/controller-mcp.json, click-gui-style = custom.
#   Steps: 1. for GUI scale 2, 3, 4: resize the window to 1280x960, open the ClickGui, take a screenshot
#          2. walk the arc of the first card's top left corner and compare the strongest border pixel with the side
#          3. put the window size and GUI scale back
#   Pass:  the arc never drops below 50% of the side's border strength (a hairline between two pixels covers half of
#          each; a missing corner gives about 0); zoomed corners in out/corners.png.
import math
import sys
import time

from PIL import Image

from kit import OUT, check, default_bounds, failures, gui, js, open_gui, shot

old = js("[mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.options.getGuiScale().getValue()].join(',')")["value"]
sheet = Image.new("RGB", (3 * 410, 400))


def resize(w, h, scale):
    js(f"mc.getWindow().setWindowedSize({w}, {h}); 0")
    time.sleep(0.8)
    js(f"mc.options.getGuiScale().setValue(Java.type('java.lang.Integer').valueOf({scale})); mc.onResolutionChanged(); 0")
    time.sleep(0.8)


for i, k in enumerate((2, 3, 4)):
    resize(1280, 960, k)
    s = open_gui()
    x, y, w, h = default_bounds(s)
    gui(action="click", x=x + 60, y=y + 13, button=2)
    gui(action="click", x=x + w - 13, y=y + 38)  # close the drawer, it would cover the cards in a narrow window
    gui(action="click", x=x + w - 60, y=y + 13, button=1)
    gui(action="click", x=x + 40, y=y + 38)
    gui(action="scroll", x=x + 140, y=y + 100, amount=60)
    gui(action="click", x=x + 60, y=y + 20)
    image = shot(f"32-scale-{k}", 1.0)
    grey = image.convert("L")
    # The card's top left corner: first border pixel right of the sidebar on the row through the first card.
    px, py = (x + 84 + 4) * k, (y + 26 + 34) * k
    row = [grey.getpixel((px + d, py)) for d in range(12 * k)]
    base, line = row[0], max(row)
    left = px + next(d for d, v in enumerate(row) if v >= line - 2)
    inside = grey.getpixel((left + 2 * k, py))
    col = [grey.getpixel((left + 20 * k, py - d)) for d in range(24 * k)]
    top = py - next(d for d, v in enumerate(col) if v >= line - 2 and d > 6 * k)
    top = min(top, py)
    while grey.getpixel((left + 20 * k, top - 1)) >= line - 2:
        top -= 1
    r, thick = 4 * k, max(1, k // 2)
    worst = 1.0
    for a in range(5, 90, 5):
        best = 0
        for t in range(-2, 4 * thick + 4):
            d = r - t / 2
            v = grey.getpixel((int(left + r - d * math.cos(math.radians(a))), int(top + r - d * math.sin(math.radians(a)))))
            best = max(best, v)
        worst = min(worst, (best - inside) / max(1, line - inside))
    check(f"scale {k} arc", worst >= 0.5, f"weakest {worst:.2f}, corner at {left},{top}, border {line}, fill {inside}, around {base}")
    sheet.paste(image.crop((left - 4, top - 4, left + 36, top + 36)).resize((400, 400), 0), (i * 410, 0))
sheet.save(OUT / "corners.png")
w, h, k = old.split(",")
resize(w, h, k)
sys.exit(bool(failures))
