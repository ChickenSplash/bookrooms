#!/usr/bin/env python3
"""Paints the flying book's texture: assets/bookrooms/textures/entity/book.png (64 x 32).

Laid out for the boxes in assets/bookrooms/entity_models/book.json: both covers at (0, 0), the upper
half's pages at (0, 8), the lower half's at (0, 16), the spine at (32, 0), each half's loose page at (26, 8) and (26, 16), the bookmark ribbon at (40, 24)
(left clear here: it is drawn from textures/entity/book_ribbon.png, white, tinted with its dye colour, and
only on a claimed book). Run: python3 tools/book.py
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
    """Lines of pixel writing: words of 1 to 3 pixels with gaps between, every other column. The lines
    run down the texture, which on the book is from the spine out to the page's edge, as writing does."""
    for x in range(1, w - 1, 2):
        y = 1 if x % 4 == 1 else 0
        while y < h - 1:
            word = 1 + random.randrange(3)
            for i in range(min(word, h - 1 - y)):
                r, g, b, _ = px[x0 + x, y0 + y + i]
                px[x0 + x, y0 + y + i] = tuple(round(o * (1 - alpha) + n * alpha) for o, n in zip((r, g, b), (70, 52, 30))) + (255,)
            y += word + 1

def pages(v, open_on_top):
    """One half's block of pages, 8 x 1 x 5: its two big faces side by side, then a strip of page edges."""
    for u, is_open in ((5, open_on_top), (13, not open_on_top)):
        fill(u, v, 8, 5, "#efe4c6" if is_open else "#dccfae", 0.04)
        if is_open:
            writing(u, v, 8, 5, 0.3)
    for x in range(26):
        px[x, v + 5] = shade("#e6d9b8", 0.9 if x % 2 else 1)

def leaf(u, v):
    """A loose page, 8 x 5 and flat: the model draws one face of it only (seen from both sides)."""
    fill(u + 5, v, 8, 5, "#f4ead0", 0.04)
    writing(u + 5, v, 8, 5, 0.35)

fill(0, 0, 32, 7, "#5b3320", 0.1)      # the covers: leather on every face
fill(32, 0, 21, 4, "#5b3320", 0.1)     # the spine
pages(8, open_on_top=False)            # upper half: the written page faces down, into the book
pages(16, open_on_top=True)            # lower half: the written page faces up
leaf(26, 8)                            # the loose page over the upper half's pages
leaf(26, 16)                           # and the one over the lower half's

out = Path(__file__).resolve().parent.parent / "assets/bookrooms/textures/entity/book.png"
img.save(out)
print("Wrote", out)

# The ribbon: an 11 x 0 x 1 sheet down the lower half's pages, parallel to the spine, from the pages' top edge to a
# tail hanging past the bottom of the covers. Its drawn face is at (40 + 1, 24), 11 x 1 (and the other at (52, 24)).
# White, so the dye tints it.
ribbon = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
for x in range(41, 63):
    ribbon.putpixel((x, 24), (255, 255, 255, 255))
out = out.with_name("book_ribbon.png")
ribbon.save(out)
print("Wrote", out)
