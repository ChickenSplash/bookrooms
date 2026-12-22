#!/usr/bin/env python3
"""Paints the flying book as an item and its armour (docs: book/FlyingBookItem, book/BookArmorItem).

  assets/bookrooms/textures/item/flying_book_ribbon.png     a pale ribbon, laid over the game's own book icon and tinted with its book's ribbon colour
                                                            (items/flying_book.json); flying_book_ribbon_red.png for versions before 26.x, which don't tint it
  assets/bookrooms/textures/item/<kind>_book_armor.png      16 x 16, one drawing in each kind's colours
  assets/bookrooms/entity_models/book_armor.json            the plates the flying book wears: round its covers and spine
  assets/bookrooms/textures/entity/book_armor/<kind>.png    their texture, one a kind
Run: python3 tools/book_armor.py
"""
import json
import math
from pathlib import Path
from PIL import Image

textures = Path(__file__).resolve().parent.parent / "assets/bookrooms/textures"

# Each kind from its outline to its brightest edge.
KINDS = {
    "leather": ("#3b2010", "#6e4022", "#96592f", "#b8743f", "#d69a5e"),
    "copper": ("#5a2817", "#9c4e31", "#d66d48", "#e77c56", "#fc9982"),
    "iron": ("#2b2b2b", "#696969", "#9a9a9a", "#bdbdbd", "#e8e8e8"),
    "golden": ("#6b3a08", "#b26411", "#dba213", "#eccb45", "#fdff76"),
    "diamond": ("#0c4f52", "#1aaaa7", "#20c5b5", "#4aedd9", "#a1fbe8"),
    "netherite": ("#1a1414", "#322727", "#49393f", "#5d565d", "#766a76"),
}

# o outline, d dark, m middle, l light, h highlight, x X the empty inside: a closed book's covers in metal, no book in them.
ARMOR = [
    "................",
    "........ooo.....",
    "......oohlho....",
    "....oohlhollo...",
    "..oohlhllllllo..",
    "oohlhllllllholo.",
    "ohholllllhmmmmdo",
    "oolmmmmhmmmmddX.",
    "ooxlmommmmddxXx.",
    "omxXlmmmddxxXxod",
    ".omxxlddXxxXodoo",
    "..omXxxXxxodoo..",
    "...omxXxddoo....",
    "....ommdoo......",
    ".....ooo........",
    "................",
]
INSIDE = {"x": "#1b1410", "X": "#2a201a"}

# The flying book's ribbon, tied round the game's own book icon (models/item/flying_book.json stacks the two).
RIBBON = [
    "................",
    "................",
    "................",
    ".....Rl.........",
    ".....lll........",
    "......lll.......",
    ".......rrr......",
    "........rrr.....",
    ".........rrr....",
    "..........RR....",
    "..........RR....",
    "..........RR....",
    "..........RR....",
    "..........rr....",
    "...........R....",
    "................",
]
RIBBON_COLOURS = {"l": "#ffffff", "r": "#d9d9d9", "R": "#999999"}
RED_RIBBON = {"l": "#e8395a", "r": "#c53050", "R": "#8b2236"}


def rgb(colour):
    n = int(colour[1:], 16)
    return (n >> 16, n >> 8 & 255, n & 255, 255)


def paint(rows, colours):
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, row)
        for x, c in enumerate(row):
            if c != ".":
                image.putpixel((x, y), rgb(colours[c]))
    return image


# The armour's model: boxes (corner, size, style) in the flying book's own space (entity_models/book.json), a quarter of a pixel
# off its leather. PLATE is on the upper half (the lower half's is its mirror image), SPINE on the spine. The plates stop
# HINGE short of the hinge, and the spine's plate is just short enough, so that nothing meets as the book flaps.
GAP, HINGE, INSET = 0.25, 0.55, 0.02
PLATE = [
    ((-5 - GAP, -0.5 - GAP, -6 - GAP), (10 + 2 * GAP, 0.5 + GAP - INSET, 6 + GAP - HINGE), "plate"),
    ((-1, -1, -5.75), (2, 0.35, 4.7), "raised"),        # a ridge down the cover
    ((-5.5, -1, -6.5), (3, 0.9, 3), "raised"),          # its two outer corners
    ((2.5, -1, -6.5), (3, 0.9, 3), "raised"),
]
SPINE = [
    ((-5 - GAP, -1.52, INSET), (10 + 2 * GAP, 3.04, 0.5 + GAP - INSET), "spine"),
    ((-4, -1, 0.65), (2, 2, 0.35), "raised"),
    ((2, -1, 0.65), (2, 2, 0.35), "raised"),
]
SIZE = 64   # the texture's side in pixels, each painted DOTS across, so that a face thinner than a pixel is still whole
DOTS = 4


def model():
    """The boxes with their places on the texture, as entity_models/book_armor.json. Same parts as the book, so it flaps with it."""
    at = [0, 0, 0]

    def box(corner, size, style):
        w, h, d = size
        wide, high = math.ceil(2 * (w + d)) + 1, math.ceil(d + h) + 1
        if at[0] + wide > SIZE:
            at[0], at[1], at[2] = 0, at[1] + at[2], 0
        uv = [at[0], at[1]]
        at[0], at[2] = at[0] + wide, max(at[2], high)
        assert at[1] + high <= SIZE
        laid.append((uv, size, style))
        return {"uv": uv, "from": [round(v, 3) for v in corner], "size": [round(v, 3) for v in size]}

    def part(name, pivot, boxes, *children):
        return {"name": name, "pivot": pivot, "boxes": boxes, "children": list(children)}

    laid = []
    spine = [box(*b) for b in SPINE]
    upper = [box(*b) for b in PLATE]
    lower = [box((x, -(y + size[1]), z), size, style) for (x, y, z), size, style in PLATE]
    return {"texture": "book_armor", "size": [SIZE, SIZE], "parts": [part("book", [0, 20, 0], spine,
            part("upper", [0, -1, 0], upper, part("leaf_upper", [0, 1, -0.5], [])),
            part("lower", [0, 1, 0], lower, part("leaf_lower", [0, -1, -0.5], [])))]}, laid


def worn(colours, laid):
    """The armour's texture, laid out as model() says."""
    outline, dark, middle, light, high = map(rgb, colours)
    image = Image.new("RGBA", (SIZE * DOTS, SIZE * DOTS), (0, 0, 0, 0))

    def face(left, top, w, h, style):
        columns, rows = math.ceil(w - 0.05), math.ceil(h - 0.05)
        for dy in range(round(h * DOTS)):
            for dx in range(round(w * DOTS)):
                x, y = min(dx // DOTS, columns - 1), min(dy // DOTS, rows - 1)
                if style == "edge":
                    colour = light if y == 0 else dark
                elif style == "raised":
                    colour = high if x == 0 or y == 0 else middle if x < columns - 1 and y < rows - 1 else dark
                elif style == "plate" and x in (1, columns - 2) and y in (1, rows - 2):
                    colour = outline
                elif x == 0 or y == 0:
                    colour = high if (x + y) % 3 else light
                elif x == columns - 1 or y == rows - 1:
                    colour = dark
                else:
                    colour = light if x + 2 * y < columns * 0.9 else middle
                image.putpixel((round(left * DOTS) + dx, round(top * DOTS) + dy), colour)

    for (u, v), (w, h, d), style in laid:
        # The four sides in a strip, then the two big faces: above the strip on a cover, part of it on the spine.
        face(u, v + d, 2 * (w + d), h, "raised" if style == "raised" else "edge")
        if style == "spine":
            face(u, v, 2 * (w + d), d, "edge")
            for left in (u + d, u + 2 * d + w):
                face(left, v + d, w, h, "spine")
        else:
            for left in (u + d, u + d + w):
                face(left, v, w, d, style)
    return image


def save(image, path):
    target = textures / path
    target.parent.mkdir(parents=True, exist_ok=True)
    image.save(target)
    print("Wrote", target)


save(paint(RIBBON, RIBBON_COLOURS), "item/flying_book_ribbon.png")
save(paint(RIBBON, RED_RIBBON), "item/flying_book_ribbon_red.png")
plates, laid = model()
target = textures.parent / "entity_models/book_armor.json"
target.write_text(json.dumps(plates) + "\n")
print("Wrote", target)
for kind, colours in KINDS.items():
    save(paint(ARMOR, {**dict(zip("odmlh", colours)), **INSIDE}), f"item/{kind}_book_armor.png")
    save(worn(colours, laid), f"entity/book_armor/{kind}.png")
