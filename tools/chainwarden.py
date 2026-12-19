#!/usr/bin/env python3
"""Makes the Chainwarden: its model, its textures and the data of its design page.

- assets/bookrooms/entity_models/chainwarden.json: the boxes (the game's model space: pixels, y down,
  feet at 24, front towards -z), written from PARTS below, each box given its place on the texture.
- assets/bookrooms/textures/entity/chainwarden.png: the texture, painted to that layout in the vanilla
  lantern's own blue-grey iron, with its brown band for trim.
- assets/bookrooms/textures/entity/chainwarden_glow.png: only what glows (the eyes, and the lantern's
  glass), drawn again at full brightness.
- design/chainwarden.html: the model and both textures go into the page between its DATA marks, so it
  opens by itself from a file.

The lantern in its chest is the game's own lantern block in the game (ChainwardenRenderer draws the
block there and hides the model's "lamp" part); the lamp's boxes here are a look-alike, painted by hand,
for the pages that draw the model file by itself.
Run: python3 tools/chainwarden.py
"""
import base64
import io
import json
import random
import re
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
random.seed(11)

# How many pieces of chain the right arm has to pay out (4 pixels each, a quarter of a block of the game's
# chain): its reach when it throws a fist, 32 blocks, as far as it follows prey. The left arm only ever hangs, so
# it has just enough for that.
SEGMENTS_R, SEGMENTS_L, SEGMENT = 128, 5, 4

# ---- the model: name, pivot, boxes (from, size, painter, faces), children ----
def part(name, pivot, boxes=(), children=()):
    return {"name": name, "pivot": list(pivot), "boxes": list(boxes), "children": list(children)}

def box(frm, size, paint, faces=None):
    return {"from": list(frm), "size": list(size), "paint": paint, "faces": faces}

def sheets(y, h, paint_a, paint_b):
    """Two flat sheets crossed, as the game draws a chain: one across x, one across z."""
    return [box((-1.5, y, 0), (3, h, 0), paint_a, ["north"]), box((0, y, -1.5), (0, h, 3), paint_b, ["west"])]

def arm(side, x, segments):
    segs = [part(f"seg_{side}{i}", (0, i * SEGMENT, 0), sheets(0, SEGMENT, f"chain_a{i % 4}", f"chain_b{i % 4}")) for i in range(segments)]
    fist = part(f"fist_{side}", (0, 18, 0), [box((-3.5, 0, -3.5), (7, 7, 7), "fist"), box((-2.5, -1, -2.5), (5, 2, 5), "cuff")])
    return part(f"arm_{side}", (x, -15, 0), [], [
        part(f"pauldron_{side}", (0, 0, 0), [box((-3, -3, -3), (6, 6, 6), "pauldron")]),
        part(f"chain_{side}", (0, 3, 0), [], segs + [fist]),
    ])

def leg(side, x):
    return part(f"leg_{side}", (x, -16, 0), [box((-3, 0, -3), (6, 13, 6), "leg"), box((-3.5, 13, -4.5), (7, 3, 8), "boot")])

PARTS = [part("all", (0, 24, 0), [], [
    leg("r", -5), leg("l", 5),
    part("body", (0, -16, 0), [], [
        part("lamp", (0, -6, 0), [box((-3, -7, -3), (6, 7, 6), "glass"), box((-2, -9, -2), (4, 2, 4), "cap")], [
            part("loop", (0, 0, 0), sheets(-11, 2, "loop", "loop")),      # the handle of a lantern standing
            part("links", (0, 0, 0), [box((-1.5, -14, 0), (3, 4, 0), "link_a", ["north"]), box((0, -15, -1.5), (0, 6, 3), "link_b", ["west"])]),  # and of one hanging
        ]),
        part("shell", (0, 0, 0), [
            box((-7, -4, -4), (14, 4, 8), "pelvis"),
            box((-10, -18, -6), (20, 14, 12), "cage"),
            box((-11, -19, -7), (22, 2, 14), "yoke"),
            box((-11, -5, -7), (22, 2, 14), "sill"),
        ]),
        part("head", (0, -19, 0), [
            box((-4, -7, -4), (8, 7, 8), "helm"),
            box((-3, -9, -3), (6, 2, 6), "crest"),
            box((-1.5, -12, 0), (3, 3, 0), "ring", ["north"]),
        ]),
        arm("r", -13, SEGMENTS_R), arm("l", 13, SEGMENTS_L),
    ]),
])]

# ---- the palette: the vanilla lantern's ----
IRON, IRON_MID, IRON_LIGHT, IRON_DARK = (62, 68, 83), (66, 74, 94), (73, 80, 101), (37, 44, 61)
SHINE, PIT = (96, 105, 130), (27, 32, 46)
BAND, BAND_DARK, BAND_LIGHT = (139, 82, 48), (129, 64, 35), (164, 104, 62)
FLAME = [(255, 255, 213), (253, 253, 139), (249, 201, 102), (240, 145, 73), (195, 99, 34)]
EYE, EYE_HOT = (249, 201, 102), (255, 255, 213)

class Sheet:
    def __init__(self, w, h):
        self.img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.px, self.gx = self.img.load(), self.glow.load()

    def dot(self, x, y, rgb):
        self.px[x, y] = tuple(rgb) + (255,)

    def lit(self, x, y, rgb):
        self.px[x, y] = tuple(rgb) + (255,)
        self.gx[x, y] = tuple(rgb) + (255,)

SH = None

def iron(x0, y0, w, h, dark=0.0):
    """Blackened iron: the lantern's greys in soft patches a few pixels across, with a pit here and there."""
    gw, gh = w // 3 + 2, h // 3 + 2
    grid = [[random.random() for _ in range(gw)] for _ in range(gh)]
    for y in range(h):
        for x in range(w):
            fx, fy = x / 3, y / 3
            ix, iy, tx, ty = int(fx), int(fy), fx % 1, fy % 1
            n = (grid[iy][ix] * (1 - tx) + grid[iy][ix + 1] * tx) * (1 - ty) + (grid[iy + 1][ix] * (1 - tx) + grid[iy + 1][ix + 1] * tx) * ty
            n += (random.random() - 0.5) * 0.16 - dark
            c = IRON_LIGHT if n > 0.68 else IRON_MID if n > 0.5 else IRON if n > 0.24 else IRON_DARK
            SH.dot(x0 + x, y0 + y, c)

def edges(x0, y0, w, h, top=IRON_LIGHT, bottom=IRON_DARK):
    for x in range(w):
        SH.dot(x0 + x, y0, top)
        SH.dot(x0 + x, y0 + h - 1, bottom)

def rivets(x0, y0, w, h, inset=1):
    if w < 5 or h < 5:
        return
    for x, y in ((inset, inset), (w - 1 - inset, inset), (inset, h - 1 - inset), (w - 1 - inset, h - 1 - inset)):
        SH.dot(x0 + x, y0 + y, SHINE)
        if y + 1 < h:
            SH.dot(x0 + x, y0 + y + 1, PIT)

def band(x0, y0, w, rows=1):
    for r in range(rows):
        for x in range(w):
            SH.dot(x0 + x, y0 + r, BAND_LIGHT if r == 0 and x % 4 == 1 else BAND if r == 0 else BAND_DARK)

def plate(x0, y0, w, h, face):
    iron(x0, y0, w, h)
    edges(x0, y0, w, h)
    rivets(x0, y0, w, h)

def leg_paint(x0, y0, w, h, face):
    iron(x0, y0, w, h)
    if face in ("top", "bottom"):
        return
    edges(x0, y0, w, h)
    # A knee plate: a seam above and below, a rivet each side.
    for x in range(w):
        SH.dot(x0 + x, y0 + 5, IRON_DARK)
        SH.dot(x0 + x, y0 + 8, IRON_DARK)
        SH.dot(x0 + x, y0 + 6, IRON_LIGHT)
    SH.dot(x0 + 1, y0 + 7, SHINE)
    SH.dot(x0 + w - 2, y0 + 7, SHINE)

def boot(x0, y0, w, h, face):
    iron(x0, y0, w, h, 0.12)
    if face == "top":
        edges(x0, y0, w, h, IRON_LIGHT, IRON_LIGHT)
        return
    if face == "bottom":
        return
    band(x0, y0, w)
    for x in range(w):
        SH.dot(x0 + x, y0 + h - 1, PIT)

def pelvis(x0, y0, w, h, face):
    iron(x0, y0, w, h, 0.1)
    if face in ("top", "bottom"):
        return
    band(x0, y0 + 1, w)
    for x in range(w):
        SH.dot(x0 + x, y0 + h - 1, IRON_DARK)
    if face == "front":  # a buckle
        for dx in (-1, 0):
            SH.dot(x0 + w // 2 + dx, y0 + 1, SHINE)
            SH.dot(x0 + w // 2 + dx, y0 + 2, IRON_LIGHT)

def cage(x0, y0, w, h, face):
    """Bars over nothing, so the light inside shows through: a post at each corner, a rail top, middle and bottom."""
    if face in ("top", "bottom"):
        iron(x0, y0, w, h, 0.15)
        return
    for y in range(h):
        for x in range(w):
            post = x < 2 or x >= w - 2
            bar = (x - 2) % 3 == 2 and 2 <= x < w - 2
            rail = y in (0, h - 1) or y == h // 2
            if post or bar or rail:
                c = IRON_DARK if bar and not rail else IRON
                if post and x in (0, w - 1):
                    c = IRON_DARK
                if rail and y == 0:
                    c = IRON_LIGHT
                if rail and y == h // 2 and not post:
                    c = IRON_MID
                SH.dot(x0 + x, y0 + y, c)
    for x in (0, 1, w - 2, w - 1):
        SH.dot(x0 + x, y0 + h // 2, SHINE if x in (1, w - 2) else IRON_DARK)

def yoke(x0, y0, w, h, face):
    iron(x0, y0, w, h)
    if face == "top":
        edges(x0, y0, w, h, IRON_LIGHT, IRON_LIGHT)
        for y in range(h):
            SH.dot(x0, y0 + y, IRON_LIGHT)
            SH.dot(x0 + w - 1, y0 + y, IRON_LIGHT)
        rivets(x0, y0, w, h, 2)
        return
    if face == "bottom":
        return
    for x in range(w):
        SH.dot(x0 + x, y0, IRON_LIGHT)
        SH.dot(x0 + x, y0 + h - 1, IRON_DARK)
    for x in range(2, w - 1, 4):
        SH.dot(x0 + x, y0, SHINE)

def sill(x0, y0, w, h, face):
    yoke(x0, y0, w, h, face)
    if face not in ("top", "bottom"):
        band(x0, y0 + h - 1, w)

def helm(x0, y0, w, h, face):
    iron(x0, y0, w, h)
    if face == "top":
        edges(x0, y0, w, h, IRON_LIGHT, IRON_LIGHT)
        return
    if face == "bottom":
        return
    edges(x0, y0, w, h)
    for y in range(h):
        SH.dot(x0, y0 + y, IRON_DARK)
        SH.dot(x0 + w - 1, y0 + y, IRON_DARK)
    if face == "front":
        # A visor slit with two eyes of the lantern's own light, and a nose guard between.
        for x in range(1, w - 1):
            SH.dot(x0 + x, y0 + 3, PIT)
        for x in (1, 2):
            SH.lit(x0 + x, y0 + 3, EYE_HOT if x == 2 else EYE)
            SH.lit(x0 + w - 1 - x, y0 + 3, EYE_HOT if x == 2 else EYE)
        for y in (2, 3, 4):
            SH.dot(x0 + w // 2 - 1, y0 + y, IRON_LIGHT)
            SH.dot(x0 + w // 2, y0 + y, IRON)
        for x in range(2, w - 2, 2):   # breathing holes
            SH.dot(x0 + x, y0 + 5, PIT)
    else:
        SH.dot(x0 + 1, y0 + 1, SHINE)
        SH.dot(x0 + w - 2, y0 + 1, SHINE)
        for x in range(1, w - 1):
            SH.dot(x0 + x, y0 + 4, IRON_DARK)

def crest(x0, y0, w, h, face):
    """The lantern's own cap: iron over a brown band."""
    iron(x0, y0, w, h)
    if face == "top":
        edges(x0, y0, w, h, IRON_LIGHT, IRON_LIGHT)
        for dx in (-1, 0):
            for dy in (-1, 0):
                SH.dot(x0 + w // 2 + dx, y0 + h // 2 + dy, IRON_DARK)
        return
    if face == "bottom":
        return
    for x in range(w):
        SH.dot(x0 + x, y0, IRON_LIGHT)
    band(x0, y0 + 1, w)

def pauldron(x0, y0, w, h, face):
    iron(x0, y0, w, h)
    edges(x0, y0, w, h)
    if face in ("top", "bottom"):
        for dx in (-1, 0):
            for dy in (-1, 0):
                SH.dot(x0 + w // 2 + dx, y0 + h // 2 + dy, SHINE if face == "top" else PIT)
        return
    SH.dot(x0 + 1, y0 + 1, SHINE)
    SH.dot(x0 + w - 2, y0 + 1, SHINE)
    for x in range(w):
        SH.dot(x0 + x, y0 + h - 2, IRON_DARK)

def fist(x0, y0, w, h, face):
    iron(x0, y0, w, h, 0.06)
    if face == "top":
        edges(x0, y0, w, h, IRON_LIGHT, IRON_LIGHT)
        return
    if face == "bottom":   # scuffed from the floor
        for _ in range(6):
            SH.dot(x0 + random.randrange(w), y0 + random.randrange(h), SHINE)
        return
    edges(x0, y0, w, h)
    # Knuckles: a bright row where the fingers bend, a short seam between each below it.
    for x in range(w):
        SH.dot(x0 + x, y0 + 3, IRON_LIGHT if x % 2 == 0 else IRON_MID)
    for x in range(1, w, 2):
        SH.dot(x0 + x, y0 + 4, IRON_DARK)
        SH.dot(x0 + x, y0 + 5, IRON_DARK)
    SH.dot(x0, y0 + 3, SHINE)
    SH.dot(x0 + w - 1, y0 + 3, SHINE)

def cuff(x0, y0, w, h, face):
    iron(x0, y0, w, h)
    if face not in ("top", "bottom"):
        band(x0, y0, w, h)

def glass(x0, y0, w, h, face):
    """A look-alike of the lantern's side: an iron frame, the flame brightest low in the middle."""
    if face in ("top", "bottom"):
        iron(x0, y0, w, h)
        for y in range(1, h - 1):
            for x in range(1, w - 1):
                SH.dot(x0 + x, y0 + y, IRON_MID if face == "top" else IRON_DARK)
        return
    for y in range(h):
        for x in range(w):
            if x in (0, w - 1) or y in (0, h - 1):
                SH.dot(x0 + x, y0 + y, IRON if y else IRON_LIGHT)
                continue
            d = abs(x - (w - 1) / 2) / (w / 2) + abs(y - h * 0.6) / h
            SH.lit(x0 + x, y0 + y, FLAME[min(len(FLAME) - 1, int(d * 4.2))])
    for x in (0, w - 1):
        SH.dot(x0 + x, y0 + h - 1, IRON_DARK)

def cap(x0, y0, w, h, face):
    iron(x0, y0, w, h)
    if face in ("top", "bottom"):
        return
    for x in range(w):
        SH.dot(x0 + x, y0, IRON_LIGHT)
    band(x0, y0 + 1, w)

LINK = ["." "#" ".", "#" "." "#", "#" "." "#", "." "#" ".", "." "o" ".", "." "o" "."]

def chain(shift):
    """A link seen face on, then one seen edge on, every 6 pixels; the crossed sheet is half a link out of step."""
    def paint(x0, y0, w, h, face):
        for y in range(h):
            row = LINK[(y + shift) % 6]
            for x in range(min(w, 3)):
                if row[x] == "#":
                    SH.dot(x0 + x, y0 + y, IRON if x != 2 else IRON_DARK)
                elif row[x] == "o":
                    SH.dot(x0 + x, y0 + y, IRON_LIGHT if (y + shift) % 6 == 4 else IRON_DARK)
    return paint

# The game's own iron chain, pixel for pixel (block/iron_chain.png): its two 3-wide strips side by side, one for
# each of the crossed sheets, 16 pixels to a block. L, M and D are its three irons.
CHAIN_TILE = ["...D.D", "LMMDDM", "M.D...", "DDMLMM", "...M.D", "...D.D", "LMMDDM", "M.D...",
              "D.D...", "DDMMMM", "...M.D", "...D.D", "LMMDDM", "M.D...", "DDMLMM", "...M.D"]
CHAIN_IRON = {"L": IRON_LIGHT, "M": IRON, "D": IRON_DARK}

def arm_chain(strip, piece):
    """
    One piece of an arm's chain: a quarter of the game's chain, from one of its two strips. Pieces are counted
    up from the fist, so piece 0 is the bottom quarter of the block and four of them stacked are the game's chain.
    """
    def paint(x0, y0, w, h, face):
        top = 16 - SEGMENT * (piece + 1)
        for y in range(h):
            for x in range(min(w, 3)):
                c = CHAIN_TILE[top + y][3 * strip + x]
                if c != ".":
                    SH.dot(x0 + x, y0 + y, CHAIN_IRON[c])
    return paint

def ring(x0, y0, w, h, face):
    for x, y in ((1, 0), (0, 1), (2, 1), (0, 2), (2, 2)):
        SH.dot(x0 + x, y0 + y, IRON if x != 2 else IRON_DARK)

PAINT = {"leg": leg_paint, "boot": boot, "pelvis": pelvis, "cage": cage, "yoke": yoke, "sill": sill, "helm": helm, "crest": crest,
         "pauldron": pauldron, "fist": fist, "cuff": cuff, "glass": glass, "cap": cap, **{f"chain_{'ab'[strip]}{piece}": arm_chain(strip, piece) for strip in (0, 1) for piece in range(4)},
         "loop": chain(0), "link_a": chain(1), "link_b": chain(4), "ring": ring}

# ---- every box gets a place on the texture (boxes painted alike share one), in the game's layout:
# top and bottom side by side above a strip of side, front, side, back ----
def footprint(size):
    w, h, d = (int(-(-s // 1)) for s in size)
    return 2 * d + 2 * w, d + h, w, h, d

def boxes(parts):
    for p in parts:
        yield from p["boxes"]
        yield from boxes(p["children"])

def pack(width):
    kinds = {}
    for b in boxes(PARTS):
        kinds.setdefault((b["paint"], tuple(footprint(b["size"]))), []).append(b)
    x = y = row = 0
    for (paint, (fw, fh, w, h, d)), same in sorted(kinds.items(), key=lambda k: -k[0][1][1]):
        if x + fw > width:
            x, y, row = 0, y + row, 0
        for b in same:
            b["uv"] = [x, y]
        x, row = x + fw, max(row, fh)
    return y + row

WIDTH = 128
height = pack(WIDTH)
HEIGHT = 64 if height <= 64 else 128
assert height <= HEIGHT, height
SH = Sheet(WIDTH, HEIGHT)
done = set()
for b in boxes(PARTS):
    key = (b["paint"], tuple(b["uv"]))
    if key in done:
        continue
    done.add(key)
    (u, v), (_, _, w, h, d), paint = b["uv"], footprint(b["size"]), PAINT[b["paint"]]
    for face, (fx, fy, fw, fh) in {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "left": (u, v + d, d, h),
                                   "front": (u + d, v + d, w, h), "right": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}.items():
        if fw and fh:
            paint(fx, fy, fw, fh, face)

def clean(p):
    return {"name": p["name"], "pivot": p["pivot"],
            "boxes": [{k: v for k, v in (("uv", b["uv"]), ("from", b["from"]), ("size", b["size"]), ("faces", b["faces"])) if v is not None} for b in p["boxes"]],
            "children": [clean(c) for c in p["children"]]}

model = {"texture": "chainwarden", "size": [WIDTH, HEIGHT], "parts": [clean(p) for p in PARTS]}
(ROOT / "assets/bookrooms/entity_models/chainwarden.json").write_text(json.dumps(model) + "\n")
textures = ROOT / "assets/bookrooms/textures/entity"
SH.img.save(textures / "chainwarden.png")
SH.glow.save(textures / "chainwarden_glow.png")
print("Wrote the model and", WIDTH, "x", HEIGHT, "textures")

def url(img):
    data = io.BytesIO()
    img.save(data, "PNG")
    return "data:image/png;base64," + base64.b64encode(data.getvalue()).decode()

page = ROOT / "design/chainwarden.html"
if page.exists():
    data = "const DATA = " + json.dumps({"model": model, "image": url(SH.img), "glow": url(SH.glow)}, separators=(",", ":")) + ";"
    text, n = re.subn(r"/\*DATA\*/.*?/\*END\*/", lambda m: "/*DATA*/" + data + "/*END*/", page.read_text(), flags=re.S)
    assert n == 1, "design/chainwarden.html has lost its DATA marks"
    page.write_text(text)
    print("Wrote", page)
