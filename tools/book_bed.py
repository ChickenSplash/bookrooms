#!/usr/bin/env python3
"""Makes the book bed's models and texture: design 3, "The Open Book", of design/book-bed-ideas.html (picked 2026-12-22).

  assets/bookrooms/textures/block/book_bed.png          one 64 x 64 texture for both halves
  assets/bookrooms/models/block/book_bed_{head,foot}.json
  showcase/textures/book_bed.png                        the wiki's picture, drawn from the two models

The painters are the design page's own, with its random numbers, so the texture is the design's to the pixel.
The bed is described whole, 16 x 32 pixels with the pillow end at z 0, then cut into its two blocks.
Run: python3 tools/book_bed.py
"""
import json
import math
from pathlib import Path
from PIL import Image

repo = Path(__file__).resolve().parent.parent
assets = repo / "assets/bookrooms"
RED, BROWN, GILT, PAPER = "#7d2c23", "#5f3822", "#d9ab4c", "#e4d8b6"
SIZE = 64


class Painter:
    def __init__(self, key, w, h):
        self.w, self.h, self.img = w, h, Image.new("RGBA", (w, h))
        self.seed = 2166136261
        for c in key:
            self.seed = (self.seed ^ ord(c)) * 16777619 & 0xFFFFFFFF

    def rnd(self):
        self.seed = (self.seed * 1664525 + 1013904223) & 0xFFFFFFFF
        return self.seed / 4294967296

    def rect(self, x, y, w, h, colour, k=1.0):
        rgb = tuple(max(0, min(255, math.floor(int(colour[i:i + 2], 16) * k + 0.5))) for i in (1, 3, 5))
        for yy in range(max(0, y), min(self.h, y + h)):
            for xx in range(max(0, x), min(self.w, x + w)):
                self.img.putpixel((xx, yy), (*rgb, 255))

    def fill(self, colour, noise):
        for y in range(self.h):
            for x in range(self.w):
                self.rect(x, y, 1, 1, colour, 1 - noise + self.rnd() * noise * 2)

    def board(self):
        self.fill(BROWN, 0.07)

    def ribbon(self):
        self.fill("#b3262b", 0.07)

    def leaves(self):
        """The edges of the pages."""
        self.fill(PAPER, 0.05)
        for y in range(1, self.h, 2):
            self.rect(0, y, self.w, 1, "#c4b68f")

    def blank(self):
        self.fill(PAPER, 0.04)
        for box in ((0, 0, self.w, 1), (0, self.h - 1, self.w, 1), (0, 0, 1, self.h), (self.w - 1, 0, 1, self.h)):
            self.rect(*box, "#cdbf98")

    def page(self):
        """Lines of writing."""
        self.fill(PAPER, 0.03)
        for y in range(2, self.h - 1, 2):
            x = 1
            while x < self.w - 1:
                n = 2 + int(self.rnd() * 3)
                self.rect(x, y, min(n, self.w - 1 - x), 1, "#a3936e")
                x += n + 1

    def capital(self):
        """The first page of a chapter: a painted capital, then writing."""
        self.page()
        self.rect(1, 2, 5, 6, RED)
        self.rect(2, 3, 3, 4, GILT)
        self.rect(3, 4, 1, 3, RED)
        self.rect(0, 8, self.w, 1, PAPER)


# x, y, z, width, height, depth, what its top is, what its other sides are.
BOXES = [
    (0, 0, 0, 16, 1, 32, "board", "board"),            # the cover
    (1, 1, 1, 7, 4, 30, "capital", "leaves"),          # the pages, a step lower at the outer edge
    (8, 1, 1, 7, 4, 30, "page", "leaves"),
    (2, 5, 1, 5, 1, 30, "capital", "leaves"),
    (9, 5, 1, 5, 1, 30, "page", "leaves"),
    (0.5, 6, 16, 15, 1, 15.5, "page", "blank"),        # the loose page that is the blanket, its top turned down
    (0.5, 7, 16, 15, 0.5, 3, "blank", "blank"),
    (7, 7, 19, 2, 0.5, 13, "ribbon", "ribbon"),        # the bookmark, over the foot end
    (7, 1, 31.5, 2, 6.5, 0.5, "ribbon", "ribbon"),
]

painted, places = {}, {}


def texture(name, w, h):
    w, h = max(1, math.ceil(w)), max(1, math.ceil(h))
    key = f"{name}|{w}|{h}"
    if key not in painted:
        p = Painter(f"{'board.brown' if name == 'board' else name}|{w}|{h}", w, h)
        getattr(p, name)()
        painted[key] = p.img
    return key


def faces(box):
    """Each side of a whole box: its texture, and which way that runs along the bed's length (0: not at all)."""
    x, y, z, w, h, d, top, side = box
    return {"up": texture(top, w, d), "down": texture(side, w, d), "north": texture(side, w, h), "south": texture(side, w, h),
            "west": texture(side, d, h), "east": texture(side, d, h)}


def pack():
    """Finds each painted face a place in the texture, tallest first; what is left over is paper, for the breaking particles."""
    sheet = Painter("sheet", SIZE, SIZE)
    sheet.fill(PAPER, 0.05)
    used = [[False] * SIZE for _ in range(SIZE)]
    for key, img in sorted(painted.items(), key=lambda e: (-e[1].height * e[1].width, e[0])):
        w, h = img.size
        spot = next(((x, y) for y in range(SIZE - h + 1) for x in range(SIZE - w + 1)
                     if not any(used[yy][xx] for yy in range(y, y + h) for xx in range(x, x + w))), None)
        assert spot, "the texture is full"
        for yy in range(spot[1], spot[1] + h):
            for xx in range(spot[0], spot[0] + w):
                used[yy][xx] = True
        sheet.img.paste(img, spot)
        places[key] = spot
    return sheet.img


def half(start):
    """The model of the block from z start to start + 16."""
    elements = []
    for box in BOXES:
        x, y, z, w, h, d, *_ = box
        a, b = max(z, start), min(z + d, start + 16)
        if a >= b:
            continue
        out = {}
        for side, key in faces(box).items():
            if side == "north" and a > z or side == "south" and b < z + d:
                continue  # the cut between the two halves
            if side == "down" and y == 1:
                continue  # lies on the cover
            u, v = places[key]
            if side in ("up", "down"):
                uv = [u, v + a - z, u + w, v + b - z] if side == "up" else [u, v + z + d - b, u + w, v + z + d - a]
            elif side == "west":
                uv = [u + a - z, v, u + b - z, v + h]
            elif side == "east":
                uv = [u + z + d - b, v, u + z + d - a, v + h]
            else:
                uv = [u, v, u + w, v + h]
            out[side] = {"uv": [n * 16 / SIZE for n in uv], "texture": "#bed"}
            if side == "down" and y == 0:
                out[side]["cullface"] = "down"
        elements.append({"from": [x, y, a - start], "to": [x + w, y + h, b - start], "faces": out})
    return {"parent": "minecraft:block/template_bed",
            "textures": {"bed": "bookrooms:block/book_bed", "particle": "bookrooms:block/book_bed"}, "elements": elements}


SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}


def picture(models, sheet, size=256):
    """Draws the models as an item is drawn, from above the foot end, straight from the files' numbers."""
    img = Image.new("RGBA", (size, size))
    depth = [[-1e9] * size for _ in range(size)]
    a, b = math.radians(-35), math.radians(32)
    scale = size / 37

    def project(x, y, z):
        x, y, z = x - 8, y - 3, z - 16
        x, z = x * math.cos(a) + z * math.sin(a), -x * math.sin(a) + z * math.cos(a)
        return size / 2 + x * scale, size / 2 - (y * math.cos(b) - z * math.sin(b)) * scale, y * math.sin(b) + z * math.cos(b)

    for model, start in models:
        for e in model["elements"]:
            (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
            corner = {"up": ((x0, y1, z0), (x1, y1, z0), (x0, y1, z1)), "south": ((x0, y1, z1), (x1, y1, z1), (x0, y0, z1)),
                      "north": ((x1, y1, z0), (x0, y1, z0), (x1, y0, z0)), "west": ((x0, y1, z0), (x0, y1, z1), (x0, y0, z0)),
                      "east": ((x1, y1, z1), (x1, y1, z0), (x1, y0, z1)), "down": ((x0, y0, z1), (x1, y0, z1), (x0, y0, z0))}
            for side, face in e["faces"].items():
                p, q, r = (project(x, y, z + start) for x, y, z in corner[side])
                ux, uy, vx, vy = q[0] - p[0], q[1] - p[1], r[0] - p[0], r[1] - p[1]
                det = ux * vy - uy * vx
                if det <= 1e-6:
                    continue  # facing away
                u0, v0, u1, v1 = (n * SIZE / 16 for n in face["uv"])
                xs, ys = [p[0], q[0], r[0], q[0] + vx], [p[1], q[1], r[1], q[1] + vy]
                for py in range(max(0, int(min(ys))), min(size, int(max(ys)) + 2)):
                    for px in range(max(0, int(min(xs))), min(size, int(max(xs)) + 2)):
                        dx, dy = px + 0.5 - p[0], py + 0.5 - p[1]
                        s, t = (dx * vy - dy * vx) / det, (ux * dy - uy * dx) / det
                        if not (0 <= s <= 1 and 0 <= t <= 1):
                            continue
                        near = p[2] + s * (q[2] - p[2]) + t * (r[2] - p[2])
                        if near > depth[py][px]:
                            depth[py][px] = near
                            c = sheet.getpixel((min(SIZE - 1, int(u0 + s * (u1 - u0))), min(SIZE - 1, int(v0 + t * (v1 - v0)))))
                            img.putpixel((px, py), (*(int(n * SHADE[side]) for n in c[:3]), 255))
    return img


for box in BOXES:
    faces(box)
sheet = pack()
sheet.save(assets / "textures/block/book_bed.png")
head, foot = half(0), half(16)
for name, model in (("head", head), ("foot", foot)):
    (assets / f"models/block/book_bed_{name}.json").write_text(json.dumps(model, indent=2) + "\n")
picture([(head, 0), (foot, 16)], sheet).save(repo / "showcase/textures/book_bed.png")
print("Wrote the book bed's texture, models and picture")
