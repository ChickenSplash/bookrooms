#!/usr/bin/env python3
"""Paints the flying book's texture: assets/bookrooms/textures/entity/book.png (64 x 32).

Laid out for the boxes in assets/bookrooms/entity_models/book.json: both covers at (0, 0), the upper
half's pages at (0, 8), the lower half's at (0, 16), the spine at (32, 0). Run: python3 tools/book.py
"""
import random
from pathlib import Path
from PIL import Image

random.seed(11)
img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
px = img.load()

def shade(hex_, k):
    n = int(hex_[1:], 16)
    return tuple(max(0, min(255, round(v * k))) for v in (n >> 16, n >> 8 & 255, n & 255)) + (255,)

def fill(x0, y0, w, h, base, noise):
    for y in range(h):
        for x in range(w):
            px[x0 + x, y0 + y] = shade(base, 1 - noise + random.random() * noise * 2)

def writing(x0, y0, w, h, alpha):
    """Lines of pixel writing: words of 1 to 4 pixels with gaps between, every other row."""
    for y in range(1, h - 1, 2):
        x = 1
        while x < w - 1:
            word = 1 + random.randrange(4)
            for i in range(min(word, w - 1 - x)):
                r, g, b, _ = px[x0 + x + i, y0 + y]
                px[x0 + x + i, y0 + y] = tuple(round(o * (1 - alpha) + n * alpha) for o, n in zip((r, g, b), (70, 52, 30))) + (255,)
            x += word + 1

def pages(v, open_on_top):
    """One half's block of pages, 8 x 1 x 5: its two big faces side by side, then a strip of page edges."""
    for u, is_open in ((5, open_on_top), (13, not open_on_top)):
        fill(u, v, 8, 5, "#efe4c6" if is_open else "#dccfae", 0.04)
        if is_open:
            writing(u, v, 8, 5, 0.3)
    for x in range(26):
        px[x, v + 5] = shade("#e6d9b8", 0.9 if x % 2 else 1)

fill(0, 0, 32, 7, "#5b3320", 0.1)      # the covers: leather on every face
fill(32, 0, 21, 4, "#5b3320", 0.1)     # the spine
pages(8, open_on_top=False)            # upper half: the written page faces down, into the book
pages(16, open_on_top=True)            # lower half: the written page faces up

out = Path(__file__).resolve().parent.parent / "assets/bookrooms/textures/entity/book.png"
img.save(out)
print("Wrote", out)
