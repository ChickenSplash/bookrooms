#!/usr/bin/env python3
"""Makes the Soulwick: its model, its textures and the data of its design page.

- assets/bookrooms/entity_models/soulwick.json: the boxes (the game's model space: pixels, y down, feet at
  24, front towards -z), written from PARTS below, each box given its place on the texture.
- assets/bookrooms/textures/entity/soulwick.png: the texture, painted to that layout: a slate cloak worn to
  rags (clear pixels, which the game draws see-through), lit blue where the lantern's light falls on it, bone
  claws, and the game's soul lantern pixel for pixel.
- assets/bookrooms/textures/entity/soulwick_glow.png: only what glows, drawn again at full brightness: the
  lantern's glass, and faintly (part-clear pixels) the lining of the hood round it.
- design/soulwick.html: the model and both textures go into the page between its DATA marks, so it opens by
  itself from a file.

The body ("body") hangs from the bottom of its chest and has no box of its own: SoulwickRenderer grows each
piece of the cloak out of the lantern by itself. The lantern hangs in the hood from a hook, so it can swing.
Run: python3 tools/soulwick.py
"""
import base64
import io
import json
import math
import random
import re
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent


# ---- the model: name, pivot, boxes (from, size, painter, faces), children ----
def part(name, pivot, boxes=(), children=()):
    return {"name": name, "pivot": list(pivot), "boxes": list(boxes), "children": list(children)}


def box(frm, size, paint, faces=None):
    return {"from": list(frm), "size": list(size), "paint": paint, "faces": faces}


# Cloth open at the bottom (the game's "up" is the face at the highest y, which is the underside here).
OPEN = ["down", "west", "north", "east", "south"]
TUBE = ["west", "north", "east", "south"]


def finger(side, i, x, z, length):
    """Two joints of bone, the second a claw."""
    return part(f"finger_{side}{i}", (x, 1.6, z), [box((-0.5, 0, -0.5), (1, length, 1), "bone")], [
        part(f"claw_{side}{i}", (0, length - 0.2, 0), [box((-0.5, 0, -0.5), (1, 3, 1), "claw")]),
    ])


def arm(side, x):
    out = 1 if x > 0 else -1
    return part(f"arm_{side}", (x, -4.5, 0), [box((-2, -1.5, -2), (4, 8, 4), "sleeve")], [
        part(f"fore_{side}", (0, 5.5, 0), [box((-2.5, -0.5, -2.5), (5, 8, 5), "cuff", OPEN), box((-1, 2, -1), (2, 5, 2), "bone")], [
            part(f"hand_{side}", (0, 6.6, 0), [box((-1.5, 0, -1), (3, 2, 2), "palm")], [
                finger(side, 0, -1.1, -0.5, 3), finger(side, 1, 0, -0.6, 4), finger(side, 2, 1.1, -0.5, 3),
                finger(side, 3, -1.4 * out, 0.6, 2),   # the thumb, on the inside
            ]),
        ]),
    ])


def strip(i, x, z, length):
    """A rag hanging loose from the robe: one flat sheet."""
    return part(f"rag_{i}", (x, 4, z), [box((-1.5, 0, 0), (3, length, 0), f"rag{length}", ["north"])])


def sheets(y, h, paint_a, paint_b):
    """Two flat sheets crossed, as the game draws a lantern's handle."""
    return [box((-1.5, y, 0), (3, h, 0), paint_a, ["north"]), box((0, y, -1.5), (0, h, 3), paint_b, ["west"])]


PARTS = [part("all", (0, 24, 0), [], [
    part("body", (0, -17, 0), [], [
        part("chest", (0, 0, 0), [box((-4, -6, -3), (8, 7, 6), "chest")]),
        # The robe: each length narrower than the one above, which hangs ragged over it, down to a wisp.
        part("robe_0", (0, -1, 0), [box((-5, 0, -4), (10, 7, 8), "robe0", OPEN)], [
            part("robe_1", (0, 4, 0), [box((-4, 0, -3), (8, 7, 6), "robe1", TUBE)], [
                part("robe_2", (0, 4.5, 0), [box((-3, 0, -2), (6, 6, 4), "robe2", TUBE)], [
                    part("robe_3", (0, 4, 0), [box((-1.5, 0, -1), (3, 5, 2), "robe3", TUBE)]),
                ]),
            ]),
            strip(0, -3.6, -3.7, 7), strip(1, 3.4, -3.8, 8), strip(2, -3.2, 3.8, 9), strip(3, 3.7, 3.7, 7),
        ]),
        part("cape", (0, -5, 4.2), [box((-5, 0, 0), (10, 7, 0), "cape0", ["south"])], [
            part("cape_1", (0, 7, 0), [box((-5, 0, 0), (10, 9, 0), "cape1", ["south"])]),
        ]),
        part("mantle", (0, -6, 0), [box((-7, 0, -4.5), (14, 5, 9), "mantle", OPEN), box((-5, -1.2, -4), (10, 2, 8), "collar", OPEN)]),
        arm("l", 6), arm("r", -6),
        part("hood", (0, -6, 0), [], [
            part("cowl", (0, 0, 0), [
                # Round the head, and narrower over it, with a point that hangs out over the mouth.
                box((-5, -7, -5), (10, 8, 9), "cowl", OPEN),
                box((-4, -9.5, -5.6), (8, 3, 9), "crown"),
                box((-4.5, -6.6, -4.6), (9, 7, 8), "lining", TUBE[:1] + TUBE[2:]),
                box((-2, -10.2, -7.4), (4, 3, 4), "brow"),
            ], [
                part("peak", (0, -6.5, 3), [box((-3, -2.4, -0.5), (6, 6, 4), "peak")], [
                    part("peak_1", (0, 0.5, 3), [box((-1.5, -1.5, -0.5), (3, 7, 3), "peak1")]),
                ]),
            ]),
            # The soul lantern, a lantern block's own size, hung from a hook up in the hood.
            part("hook", (0, -9, 0), [], [
                part("lamp", (0, 9, 0), [box((-3, -7, -3), (6, 7, 6), "glass"), box((-2, -9, -2), (4, 2, 4), "cap")], [
                    part("loop", (0, 0, 0), sheets(-11, 2, "loop_a", "loop_b")),      # the handle of a lantern standing
                    part("links", (0, 0, 0), [box((-1.5, -14, 0), (3, 4, 0), "link_a", ["north"]), box((0, -15, -1.5), (0, 6, 3), "link_b", ["west"])]),  # and of one hanging
                ]),
            ]),
        ]),
    ]),
])]

# ---- the palette ----
SLATE = [(24, 28, 36), (33, 38, 48), (43, 49, 61), (54, 61, 75), (68, 77, 93), (86, 97, 114)]
TRIM = [(24, 56, 66), (35, 80, 90), (52, 109, 116)]            # the border sewn on the mantle, soul blue gone dull
SOUL = [(29, 111, 146), (43, 159, 198), (95, 211, 236), (159, 240, 255)]
BONE = [(112, 104, 84), (155, 146, 120), (193, 184, 156), (222, 214, 190)]
VOID = (9, 12, 18)
IRON, IRON_MID, IRON_LIGHT, IRON_DARK = (62, 68, 83), (66, 74, 94), (73, 80, 101), (37, 44, 61)

W = 128


def noise(seed):
    """Smooth noise over whole pixels, the same for the same seed whatever else is painted."""
    r = random.Random(seed)
    table = [[r.random() for _ in range(64)] for _ in range(64)]

    def at(x, y, sx, sy):
        fx, fy = x / sx, y / sy
        ix, iy, tx, ty = int(fx), int(fy), fx % 1, fy % 1
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        g = lambda i, j: table[j % 64][i % 64]
        return (g(ix, iy) * (1 - tx) + g(ix + 1, iy) * tx) * (1 - ty) + (g(ix, iy + 1) * (1 - tx) + g(ix + 1, iy + 1) * tx) * ty
    return at


class Sheet:
    def __init__(self, w, h):
        self.img, self.glow = (Image.new("RGBA", (w, h), (0, 0, 0, 0)) for _ in range(2))
        self.px, self.gx = self.img.load(), self.glow.load()

    def dot(self, x, y, rgb):
        self.px[x, y] = tuple(rgb) + (255,)

    def lit(self, x, y, rgb, alpha=255):
        self.gx[x, y] = tuple(rgb) + (alpha,)

    def clear(self, x, y):
        self.px[x, y] = self.gx[x, y] = (0, 0, 0, 0)


SH = None


def mix(a, b, k):
    return tuple(round(p + (q - p) * k) for p, q in zip(a, b))


# Where a face starts, going round the box (left side, front, right side, back), so folds and tears run on
# from one face to the next instead of starting afresh at every corner.
def around(face, x, w, d):
    return {"left": 0, "front": d, "right": d + w, "back": d + w + d}.get(face, 0) + x


def cloth(seed, torn=0, shade=0.0, fall=0.25, light=None, hem=None):
    """
    Worn cloth in folds: long soft stripes of light and dark that run down it, darker towards the bottom (fall).
    torn: how many pixels up from the bottom edge the rags are cut, in points, some deep and some shallow.
    light(face, x, y, w, h): how much of the lantern's light falls there, 0 to 1. hem: rows of trim above the tear.
    """
    folds, wear = noise(seed), noise(seed + 100)
    cut = random.Random(seed + 7)
    depth = {}

    def tear(a):
        # Points two or three pixels wide: each column's cut leans on its neighbour's.
        if a not in depth:
            depth[a] = cut.choice([0, 0, 1, 2, 3, 4]) if a % 2 == 0 else None
        if depth[a] is None:
            return max(0, (tear(a - 1) + tear(a + 1) + 1) // 2 - (a % 3 == 0))
        return min(torn, round(depth[a] * torn / 4))

    def paint(x0, y0, w, h, face, d):
        for y in range(h):
            for x in range(w):
                a = around(face, x, w, d)
                if face in ("top", "bottom"):
                    n = 0.5 + (wear(x, y, 3, 3) - 0.5) * 0.5
                    v = n + (0.12 if face == "top" else -0.35) - shade
                else:
                    n = folds(a, y, 1.9, 9)
                    v = 0.18 + n * 0.72 + (wear(a, y, 1, 1.4) - 0.5) * 0.14 - fall * y / max(1, h - 1) - shade
                    if y == 0:
                        v += 0.12
                c = SLATE[max(0, min(len(SLATE) - 1, int(v * len(SLATE))))]
                if hem and face not in ("top", "bottom") and y == hem:
                    c = TRIM[2 if a % 4 == 1 else 1]
                elif hem and face not in ("top", "bottom") and y == hem + 1:
                    c = TRIM[0]
                k = light(face, x, y, w, h) if light else 0
                if k > 0:
                    c = mix(c, SOUL[1], min(0.6, k * (0.35 + 0.5 * v)))
                SH.dot(x0 + x, y0 + y, c)
        if torn and face not in ("top", "bottom"):
            for x in range(w):
                up = tear(around(face, x, w, d))
                for y in range(h - up, h):
                    SH.clear(x0 + x, y0 + y)
                # The frayed end is paler where it catches the light.
                if 0 <= h - up - 1 and up:
                    p = SH.px[x0 + x, y0 + h - up - 1]
                    SH.dot(x0 + x, y0 + h - up - 1, mix(p[:3], SLATE[4], 0.3))
    return paint


def under_hood(face, x, y, w, h):
    """The lantern's light on what is below the hood's mouth: strongest high in the middle of the front."""
    if face != "front":
        return 0
    return max(0, 1 - math.hypot((x - (w - 1) / 2) / (w * 0.42), y / (h * 0.9)))


def mantle(x0, y0, w, h, face, d):
    cloth(21, torn=3, fall=0.1, hem=1, light=under_hood)(x0, y0, w, h, face, d)
    if face == "top":
        # The collar: dark right round the neck, and lit in front of it, where the light spills out.
        for y in range(h):
            for x in range(w):
                front = y / (h - 1)      # the painted top's last row is its front edge
                k = max(0, 1 - abs(x - (w - 1) / 2) / (w * 0.4)) * max(0, front - 0.45) * 1.5
                if k > 0:
                    SH.dot(x0 + x, y0 + y, mix(SH.px[x0 + x, y0 + y][:3], SOUL[1], min(0.55, k)))
    if face == "front":                  # an iron clasp
        for dx, c in ((-1, IRON_LIGHT), (0, IRON)):
            SH.dot(x0 + w // 2 + dx, y0 + 1, c)
            SH.dot(x0 + w // 2 + dx, y0 + 2, IRON_DARK)


def cowl(x0, y0, w, h, face, d):
    cloth(5, torn=1, fall=0.15)(x0, y0, w, h, face, d)
    if face == "front":
        # The mouth of the hood: open to the lantern, narrowing to a chin, its edge caught by the light.
        inset = lambda y: 1 if y < h - 3 else 2 if y == h - 3 else 3
        mouth = lambda x, y: 0 <= y < h - 1 and inset(y) <= x < w - inset(y)
        for y in range(h):
            for x in range(w):
                if mouth(x, y):
                    SH.clear(x0 + x, y0 + y)
                elif any(mouth(x + i, y + j) for i, j in ((1, 0), (-1, 0), (0, -1))):
                    k = 0.12 + 0.3 * min(1, y / (h - 3))
                    SH.dot(x0 + x, y0 + y, mix(SLATE[3], SOUL[1], k))


def crown(x0, y0, w, h, face, d):
    cloth(5, fall=0.1)(x0, y0, w, h, face, d)
    if face == "bottom":     # over the lantern
        for y in range(h):
            for x in range(w):
                SH.dot(x0 + x, y0 + y, mix(VOID, SOUL[0], max(0, 0.6 - 0.14 * math.hypot(x - (w - 1) / 2, y - 3))))
    if face == "front":      # an arch: its lower corners come down either side of the mouth
        for x in range(2, w - 2):
            SH.dot(x0 + x, y0 + h - 1, mix(SLATE[2], SOUL[1], 0.3))


def lining(x0, y0, w, h, face, d):
    """Inside the hood: next to black at the back, and blue where the lantern shines on its sides."""
    for y in range(h):
        for x in range(w):
            if face in ("left", "right"):
                near = x / (w - 1) if face == "left" else 1 - x / (w - 1)     # 1 at the mouth
                k = max(0, 1 - math.hypot((near - 0.55) / 0.6, (y - h * 0.58) / (h * 0.55)))
            elif face == "back":
                k = max(0, 1 - math.hypot((x - (w - 1) / 2) / (w * 0.55), (y - h * 0.6) / (h * 0.55))) * 0.6
            else:
                k = 0.1
            SH.dot(x0 + x, y0 + y, mix(VOID, SOUL[0], round(k * 5) / 5 * 0.7))
            if k > 0.1:
                SH.lit(x0 + x, y0 + y, SOUL[0], round(round(k * 5) / 5 * 120))


def brow(x0, y0, w, h, face, d):
    cloth(5, fall=0.35)(x0, y0, w, h, face, d)
    if face == "bottom":     # over the mouth: the light catches it from below
        for y in range(h):
            for x in range(w):
                SH.dot(x0 + x, y0 + y, mix(SLATE[1], SOUL[1], 0.3 - 0.08 * abs(x - (w - 1) / 2)))

def bone(x0, y0, w, h, face, d):
    for y in range(h):
        for x in range(w):
            c = BONE[2 if (x + y) % 3 else 3] if w > 1 else BONE[3 if y == 0 else 2]
            SH.dot(x0 + x, y0 + y, BONE[1] if y == h - 1 else c)


def palm(x0, y0, w, h, face, d):
    for y in range(h):
        for x in range(w):
            SH.dot(x0 + x, y0 + y, BONE[2] if x % 2 == 0 else BONE[1])


def claw(x0, y0, w, h, face, d):
    ramp = [BONE[2], BONE[1], (58, 62, 70)]
    for y in range(h):
        for x in range(w):
            SH.dot(x0 + x, y0 + y, ramp[min(2, y)] if face not in ("top", "bottom") else ramp[0 if face == "top" else 2])


# ---- the game's soul lantern, pixel for pixel (block/soul_lantern.png, its first picture) ----
LANTERN_INK = {"D": IRON_DARK, "I": IRON, "M": IRON_MID, "L": IRON_LIGHT, "1": (3, 150, 154), "2": (42, 201, 207), "3": (35, 192, 198),
               "4": (109, 237, 241), "5": (196, 253, 255), "6": (244, 250, 255)}
GLASS_SIDE = ["ILLLLI", "I1221I", "L3443L", "L4654L", "L4564L", "I3443I", "ILLLLI"]
GLASS_END = ["IIMMII", "IMLLMI", "MLLLLM", "MLLLLM", "IMLLMI", "IIMMII"]
CAP_SIDE = ["ILLI", "LIIL"]
CAP_END = ["MLLM", "LLLL", "LLLL", "MLLM"]
LOOP_A, LOOP_B = ["LII", "I.D"], ["LII", "I.D"]
LINK_A, LINK_B = ["LII", "I.D", "I.D", "DID"], ["I.D", "DID", "...", "...", "LII", "I.D"]


def copied(side, end=None):
    def paint(x0, y0, w, h, face, d):
        rows = end if end and face in ("top", "bottom") else side
        for y in range(h):
            for x in range(w):
                c = rows[y][x]
                if c == ".":
                    continue
                SH.dot(x0 + x, y0 + y, LANTERN_INK[c])
                if c.isdigit():
                    SH.lit(x0 + x, y0 + y, LANTERN_INK[c])
    return paint


PAINT = {
    "chest": cloth(31, shade=0.12, light=under_hood),
    "robe0": cloth(41, torn=4, fall=0.2), "robe1": cloth(42, torn=4, shade=0.06), "robe2": cloth(43, torn=4, shade=0.12), "robe3": cloth(44, torn=3, shade=0.16),
    "rag7": cloth(51, torn=3, shade=0.02), "rag8": cloth(52, torn=4, shade=0.02), "rag9": cloth(53, torn=4, shade=0.02),
    "cape0": cloth(61, fall=0.0), "cape1": cloth(61, torn=5, fall=0.2, shade=0.02),
    "mantle": mantle, "sleeve": cloth(71, shade=0.05), "cuff": cloth(72, torn=3, hem=2, fall=0.1),
    "collar": cloth(23, shade=0.1, fall=0.1, light=under_hood),
    "cowl": cowl, "lining": lining, "crown": crown, "brow": brow, "peak": cloth(5, fall=0.2), "peak1": cloth(6, fall=0.3),
    "bone": bone, "palm": palm, "claw": claw,
    "glass": copied(GLASS_SIDE, GLASS_END), "cap": copied(CAP_SIDE, CAP_END),
    "loop_a": copied(LOOP_A), "loop_b": copied(LOOP_B), "link_a": copied(LINK_A), "link_b": copied(LINK_B),
}


# ---- every box gets a place on the texture (boxes painted alike share one), in the game's layout:
# top and bottom side by side above a strip of side, front, side, back ----
def boxes(parts):
    for p in parts:
        yield from p["boxes"]
        yield from boxes(p["children"])


def pack(width):
    kinds = {}
    for b in boxes(PARTS):
        kinds.setdefault((b["paint"], tuple(b["size"])), []).append(b)
    x = y = row = 0
    for (paint, (w, h, d)), same in sorted(kinds.items(), key=lambda k: (-(k[0][1][1] + k[0][1][2]), k[0])):
        if x + 2 * (w + d) > width:
            x, y, row = 0, y + row, 0
        for b in same:
            b["uv"] = [x, y]
        x, row = x + 2 * (w + d), max(row, h + d)
    return y + row


used = pack(W)
H = 64 if used <= 64 else 128
assert used <= H, used
SH = Sheet(W, H)
done = set()
for b in boxes(PARTS):
    (u, v), (w, h, d) = b["uv"], b["size"]
    if (u, v) in done:
        continue
    done.add((u, v))
    for face, (fx, fy, fw, fh) in {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "left": (u, v + d, d, h),
                                   "front": (u + d, v + d, w, h), "right": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}.items():
        if fw and fh:
            PAINT[b["paint"]](fx, fy, fw, fh, face, d)


def clean(p):
    return {"name": p["name"], "pivot": p["pivot"],
            "boxes": [{k: v for k, v in (("uv", b["uv"]), ("from", b["from"]), ("size", b["size"]), ("faces", b["faces"])) if v is not None} for b in p["boxes"]],
            "children": [clean(c) for c in p["children"]]}


model = {"texture": "soulwick", "size": [W, H], "parts": [clean(p) for p in PARTS]}
(ROOT / "assets/bookrooms/entity_models/soulwick.json").write_text(json.dumps(model) + "\n")
textures = ROOT / "assets/bookrooms/textures/entity"
SH.img.save(textures / "soulwick.png")
SH.glow.save(textures / "soulwick_glow.png")
print("Wrote the model and", W, "x", H, "textures")


def url(img):
    data = io.BytesIO()
    img.save(data, "PNG")
    return "data:image/png;base64," + base64.b64encode(data.getvalue()).decode()


page = ROOT / "design/soulwick.html"
if page.exists():
    data = "const DATA = " + json.dumps({"model": model, "image": url(SH.img), "glow": url(SH.glow)}, separators=(",", ":")) + ";"
    text, n = re.subn(r"/\*DATA\*/.*?/\*END\*/", lambda m: "/*DATA*/" + data + "/*END*/", page.read_text(), flags=re.S)
    assert n == 1, "design/soulwick.html has lost its DATA marks"
    page.write_text(text)
    print("Wrote", page)
