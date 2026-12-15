#!/usr/bin/env python3
"""Paints the Archivist's texture: assets/bookrooms/textures/entity/archivist.png (128 x 64).

Each box of the model (assets/bookrooms/entity_models/archivist.json) gets the game's usual cube
layout at its texOffs: top and bottom side by side above a strip of side, front, side, back.
The same painters as the design page (design/librarian.html). Run: python3 tools/archivist.py
"""
import random
from pathlib import Path
from PIL import Image

random.seed(7)
img = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
px = img.load()

def shade(hex_, k):
    n = int(hex_[1:], 16)
    return tuple(max(0, min(255, round(v * k))) for v in (n >> 16, n >> 8 & 255, n & 255)) + (255,)

def blend(x, y, rgb, alpha):
    r, g, b, _ = px[x, y]
    px[x, y] = tuple(round(o * (1 - alpha) + n * alpha) for o, n in zip((r, g, b), rgb)) + (255,)

def fill(x0, y0, w, h, base, noise=0.08):
    for y in range(h):
        for x in range(w):
            px[x0 + x, y0 + y] = shade(base, 1 - noise + random.random() * noise * 2)

def writing(x0, y0, w, h, start, end, alpha):
    """Lines of pixel writing: words of 1 to 4 pixels with gaps between, every other row."""
    for y in range(start, end, 2):
        x = 1
        while x < w - 1:
            word = 1 + random.randrange(4)
            for i in range(min(word, w - 1 - x)):
                blend(x0 + x + i, y0 + y, (70, 52, 30), alpha)
            x += word + 1

def page(x0, y0, w, h):
    fill(x0, y0, w, h, "#e6d9b8", 0.05)
    writing(x0, y0, w, h, 2, h - 2, 0.2)
    for x in range(w):  # a darker, ragged bottom edge, so the tiers read as overlapping pages
        for y in range(h - 1 - (1 if random.random() < 0.35 else 0), h):
            px[x0 + x, y0 + y] = shade("#b9a67c", 1)
    for x in range(w):
        blend(x0 + x, y0, (0, 0, 0), 0.18)

def paper(x0, y0, w, h):
    fill(x0, y0, w, h, "#dccfae", 0.05)
    writing(x0, y0, w, h, 1, h, 0.14)

def ink(x0, y0, w, h):
    fill(x0, y0, w, h, "#231c17", 0.15)

def leather(x0, y0, w, h):
    fill(x0, y0, w, h, "#5b3320", 0.1)

def cover(x0, y0, w, h):
    leather(x0, y0, w, h)
    gilt = shade("#c79a4d", 1)
    for x, y in [(0, 0), (1, 0), (0, 1), (w - 1, 0), (w - 2, 0), (w - 1, 1), (0, h - 1), (1, h - 1), (0, h - 2), (w - 1, h - 1), (w - 2, h - 1), (w - 1, h - 2)]:
        px[x0 + x, y0 + y] = gilt
    for x, y in [(3, 3), (4, 3), (2, 4), (5, 4), (2, 5), (5, 5), (3, 6), (4, 6)]:
        px[x0 + x, y0 + y] = gilt
    for x, y in [(3, 4), (4, 4), (3, 5), (4, 5)]:
        px[x0 + x, y0 + y] = shade("#3a1f12", 1)

def lining(x0, y0, w, h):
    """The inside of the cover: leather round the edge, a pasted-down sheet in the middle."""
    leather(x0, y0, w, h)
    for y in range(1, h - 1):
        for x in range(1, w - 1):
            px[x0 + x, y0 + y] = shade("#dccfae", 0.95 + random.random() * 0.1)

def inner(x0, y0, w, h):
    """The first page: faint writing and two ink-blot eyes, nothing else."""
    fill(x0, y0, w, h, "#efe4c6", 0.04)
    writing(x0, y0, w, h, 1, h - 1, 0.22)
    for y in range(2, 6):
        for x in range(w):
            px[x0 + x, y0 + y] = shade("#efe4c6", 0.98 + random.random() * 0.04)
    for ex, pupil in ((0, 1), (w - 2, 0)):
        for y in (3, 4):
            for x in (0, 1):
                px[x0 + ex + x, y0 + y] = shade("#120c0a", 1)
        px[x0 + ex + pupil, y0 + 4] = shade("#b4321f", 1)

def edge_down(x0, y0, w, h):
    for x in range(w):
        for y in range(h):
            px[x0 + x, y0 + y] = shade("#e6d9b8", 0.9 if x % 2 else 1)

def edge_across(x0, y0, w, h):
    for y in range(h):
        for x in range(w):
            px[x0 + x, y0 + y] = shade("#e6d9b8", 0.9 if y % 2 else 1)

def box(u, v, w, h, d, front, back=None, side=None, top=None, bottom=None):
    back, side, top = back or front, side or front, top or front
    top(u + d, v, w, d)
    (bottom or top)(u + d + w, v, w, d)
    side(u, v + d, d, h)
    front(u + d, v + d, w, h)
    side(u + d + w, v + d, d, h)
    back(u + 2 * d + w, v + d, w, h)

box(114, 0, 2, 30, 2, ink)                                    # legs and arms
box(84, 0, 9, 10, 6, page, top=paper)                         # robe, top tier
box(46, 0, 10, 9, 9, page, top=paper)                         # robe, middle tier
box(0, 0, 11, 9, 12, page, top=paper)                         # robe, bottom tier
box(0, 21, 8, 12, 4, paper)                                   # torso
box(24, 21, 9, 3, 5, page, top=paper)                         # collar
box(52, 21, 3, 15, 3, page, top=paper)                        # sleeves
box(64, 21, 6, 9, 2, inner, back=leather, side=edge_down, top=edge_across)  # the pages, face on the front
box(80, 21, 8, 10, 1, leather)                                # back cover
box(98, 32, 1, 10, 2, leather)                                # spine
box(80, 32, 8, 10, 1, cover, back=lining, side=leather, top=leather)        # front cover

out = Path(__file__).resolve().parent.parent / "assets/bookrooms/textures/entity/archivist.png"
out.parent.mkdir(parents=True, exist_ok=True)
img.save(out)
print("Wrote", out)
