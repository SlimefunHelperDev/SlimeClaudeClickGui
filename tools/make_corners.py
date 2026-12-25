"""Generates corners.png: a white top left quarter circle for every radius from 1 to 64 pixels.

They are packed left to right in rows, with a pixel between them; Shapes.java computes the same places.
"""
from pathlib import Path

from PIL import Image

SIZE, MAX_RADIUS, SAMPLES = 512, 64, 16
atlas = Image.new("RGBA", (SIZE, SIZE), (255, 255, 255, 0))
x = y = 0
for r in range(1, MAX_RADIUS + 1):
    if x + r > SIZE:
        x, y = 0, y + r  # the row's tallest corner is its last one, r - 1
    for py in range(r):
        for px in range(r):
            inside = sum((r - px - (i + .5) / SAMPLES) ** 2 + (r - py - (j + .5) / SAMPLES) ** 2 <= r * r
                         for i in range(SAMPLES) for j in range(SAMPLES)) \
                if (r - px) ** 2 + (r - py) ** 2 > r * r else SAMPLES ** 2
            atlas.putpixel((x + px, y + py), (255, 255, 255, round(255 * inside / SAMPLES ** 2)))
    x += r + 1
assert y + MAX_RADIUS <= SIZE
atlas.save(Path(__file__).parent.parent / "src/main/resources/assets/slime-custom-clickgui/textures/gui/corners.png",
           optimize=True)
