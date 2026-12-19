#!/usr/bin/env python3
"""Makes the Soulwick: its model and its textures.

- assets/bookrooms/entity_models/soulwick.json: the boxes (the game's model space: pixels, y down, feet at
  24, front towards -z), written from PARTS below, each box given its place on the texture.
- assets/bookrooms/textures/entity/soulwick.png: the texture (64 x 64), painted to that layout as its card on
  design/lantern-ideas.html: a ragged slate cloak whose hem and hood front are torn open (clear pixels, which
  the game draws see-through), bone claws, and a soul lantern in iron.
- assets/bookrooms/textures/entity/soulwick_glow.png: only what glows, the lantern's glass, drawn again at full
  brightness.

The lantern ("lamp") is a part of its own, not inside the hood: SoulwickRenderer moves it, from the floor (as the
lantern it comes out of, full size) up into the hood (smaller) as its cloak pours out, and back.
Run: python3 tools/soulwick.py
"""
import json
import math
import random
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
random.seed(9)
SIZE = (64, 64)


def part(name, pivot, boxes=(), children=()):
    return {"name": name, "pivot": list(pivot), "boxes": list(boxes), "children": list(children)}


def box(uv, frm, size, paint):
    return {"uv": list(uv), "from": list(frm), "size": list(size), "paint": paint}


def arm(side, x):
    return part(f"arm_{side}", (x, -4, 0), [box((32, 26), (-1.5, 0, -1.5), (3, 10, 3), "sleeve")], [
        part(f"hand_{side}", (0, 10, 0), [box((44, 26), (-1, 0, -1), (2, 4, 2), "bone")]),
    ])


# The body hangs from its hips, 18 pixels up: no legs, the robe ends a pixel or so over the floor.
PARTS = [part("all", (0, 24, 0), [], [
    part("body", (0, 0, 0), [], [
        # The robe narrows under the shoulders and flares out to a torn hem.
        part("robe", (0, -18, 0), [box((0, 15), (-4, 0, -3), (8, 12, 6), "cloak"), box((0, 0), (-6, 11, -4.5), (12, 6, 9), "hem")]),
        part("torso", (0, -18, 0), [box((28, 15), (-5, -5, -3), (10, 5, 6), "cloak")], [
            part("hood", (0, -5, 0), [box((0, 33), (-4, -8, -4), (8, 8, 8), "hood")]),
            arm("l", 6.5), arm("r", -6.5),
        ]),
    ]),
    # The soul lantern, a lantern block's own size: glass 6 x 7 x 6 and a cap, standing on the pivot.
    part("lamp", (0, 0, 0), [box((0, 49), (-3, -7, -3), (6, 7, 6), "glass"), box((24, 49), (-2, -9, -2), (4, 2, 4), "cap")]),
])]

img = Image.new("RGBA", SIZE, (0, 0, 0, 0))
glow = Image.new("RGBA", SIZE, (0, 0, 0, 0))
px, gx = img.load(), glow.load()


def rgb(hex_, k=1.0):
    n = int(hex_[1:], 16)
    return tuple(max(0, min(255, round(v * k))) for v in (n >> 16, n >> 8 & 255, n & 255)) + (255,)


def fill(x0, y0, w, h, base, noise=0.1):
    for y in range(h):
        for x in range(w):
            px[x0 + x, y0 + y] = rgb(base, 1 - noise + random.random() * noise * 2)


def cloak(x0, y0, w, h, face):
    fill(x0, y0, w, h, "#343b48", 0.1)
    for x in range(1, w, 3):   # folds
        for y in range(h):
            r, g, b, a = px[x0 + x, y0 + y]
            px[x0 + x, y0 + y] = (round(r * 0.75), round(g * 0.75), round(b * 0.75), a)


def hem(x0, y0, w, h, face):
    cloak(x0, y0, w, h, face)
    if face in ("top", "bottom"):
        return
    for x in range(w):   # torn: a ragged bottom edge, see-through
        for y in range(h - random.randrange(4), h):
            px[x0 + x, y0 + y] = (0, 0, 0, 0)


def hood(x0, y0, w, h, face):
    cloak(x0, y0, w, h, face)
    if face == "front":   # an empty middle: the lantern in it is its face
        for y in range(2, h - 1):
            for x in range(2, w - 2):
                px[x0 + x, y0 + y] = (0, 0, 0, 0)


def sleeve(x0, y0, w, h, face):
    cloak(x0, y0, w, h, face)
    if face not in ("top", "bottom"):
        for x in range(w):
            for y in range(h - random.randrange(3), h):
                px[x0 + x, y0 + y] = (0, 0, 0, 0)


def bone(x0, y0, w, h, face):
    fill(x0, y0, w, h, "#cfc6ad", 0.08)
    for x in range(0, w, 2):
        px[x0 + x, y0 + h - 1] = rgb("#8f876f")


SOUL = ["#e4fbff", "#9ff0ff", "#5fd3ec", "#2b9fc6", "#1d6f92"]


def glass(x0, y0, w, h, face):
    fill(x0, y0, w, h, "#45444c", 0.1)
    if face in ("top", "bottom"):
        for y in range(h):
            for x in range(w):
                if x in (0, w - 1) or y in (0, h - 1):
                    px[x0 + x, y0 + y] = rgb("#1f2a30")
        return
    cx, cy = (w - 1) / 2, h * 0.62
    for y in range(h):
        for x in range(w):
            if x in (0, w - 1) or y in (0, h - 1):
                px[x0 + x, y0 + y] = rgb("#1f2a30")
                continue
            d = math.hypot((x - cx) / max(1, w / 2), (y - cy) / max(1, h / 1.8))
            c = rgb(SOUL[min(len(SOUL) - 1, int(d * len(SOUL) * 0.9))])
            px[x0 + x, y0 + y] = c
            gx[x0 + x, y0 + y] = c


def cap(x0, y0, w, h, face):
    fill(x0, y0, w, h, "#4b4a52", 0.12)
    for x in range(w):
        px[x0 + x, y0 + h - 1] = rgb("#2b2a30")


PAINTERS = {"cloak": cloak, "hem": hem, "hood": hood, "sleeve": sleeve, "bone": bone, "glass": glass, "cap": cap}


def paint_box(b, done):
    """The game's cube layout at the box's uv: top and bottom side by side above side, front, side, back."""
    (u, v), (w, h, d) = b["uv"], [int(s) for s in b["size"]]
    if (u, v) in done:
        return
    done.add((u, v))
    p = PAINTERS[b["paint"]]
    p(u + d, v, w, d, "top")
    p(u + d + w, v, w, d, "bottom")
    p(u, v + d, d, h, "side")
    p(u + d, v + d, w, h, "front")
    p(u + d + w, v + d, d, h, "side")
    p(u + 2 * d + w, v + d, w, h, "back")


def walk(parts, done):
    for p in parts:
        for b in p["boxes"]:
            paint_box(b, done)
        walk(p["children"], done)


def strip(parts):
    return [{"name": p["name"], "pivot": p["pivot"],
             "boxes": [{"uv": b["uv"], "from": b["from"], "size": b["size"]} for b in p["boxes"]],
             "children": strip(p["children"])} for p in parts]


walk(PARTS, set())
textures = ROOT / "assets/bookrooms/textures/entity"
img.save(textures / "soulwick.png")
glow.save(textures / "soulwick_glow.png")
model = ROOT / "assets/bookrooms/entity_models/soulwick.json"
model.write_text(json.dumps({"texture": "soulwick", "size": list(SIZE), "parts": strip(PARTS)}, indent=2) + "\n")
print("Wrote", model, "and", textures / "soulwick.png", "(and _glow)")
