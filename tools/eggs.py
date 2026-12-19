#!/usr/bin/env python3
"""Paints the spawn eggs: assets/bookrooms/textures/item/<mob>_spawn_egg.png (16 x 16).

In the manner of the game's own (since 1.21.5 each egg is its own picture): the game's egg outline
and lighting (a lit patch top left, a dark rim, darker at the bottom right), in the mob's colours with
a feature of the mob on it. Big mobs get the larger outline, with something standing clear of it.
Run: python3 tools/eggs.py
"""
import random
from pathlib import Path
from PIL import Image

out = Path(__file__).resolve().parent.parent / "assets/bookrooms/textures/item"
# The game's egg outline (as the skeleton's): first and last column per row.
EGG = {1: (6, 9), 2: (5, 10), 3: (4, 11), 4: (3, 12), 5: (3, 12), 6: (2, 13), 7: (2, 13), 8: (2, 13), 9: (2, 13), 10: (2, 13), 11: (2, 13), 12: (3, 12), 13: (4, 11), 14: (5, 10)}
# The larger outline the game gives its big mobs (the wither's; the warden, creaking and ender dragon add horns, twigs and wings to it).
BIG = {0: (6, 9), 1: (5, 10), 2: (4, 11), 3: (3, 12), 4: (3, 12), 5: (2, 13), 6: (2, 13), 7: (1, 14), 8: (1, 14), 9: (1, 14), 10: (1, 14), 11: (1, 14), 12: (1, 14), 13: (2, 13), 14: (3, 12), 15: (5, 10)}
# Leather, gilt, page, page edge, ink, writing, red, dark leather.
L, G, P, E, K, W, R, D = "#6b3d25", "#d6a651", "#eadfc0", "#b9a67c", "#2a211b", "#8f7d5c", "#c0331f", "#43251a"

def rgb(hex_, k=1.0):
    n = int(hex_[1:], 16)
    return tuple(max(0, min(255, round(v * k))) for v in (n >> 16, n >> 8 & 255, n & 255)) + (255,)

def egg(name, seed, colour, extra=(), shape=EGG):
    """colour(x, y) is each pixel's hex colour; extra is what sticks out of the egg: (x, y, hex, light)."""
    random.seed(seed)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    inside = lambda x, y: y in shape and shape[y][0] <= x <= shape[y][1]
    bottom = max(shape)
    for y, (a, b) in shape.items():
        for x in range(a, b + 1):
            rim = not all(inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            lower = y >= bottom - 2 or x - a > (b - a) * 0.8 and y > 4   # the shaded side: bottom and right
            shine = (x - 5.5) ** 2 + (y - 5.5) ** 2 < 6                  # the lit patch, top left
            k = (0.42 if lower else 0.55) if rim else 1.14 if shine else 0.84 if (y >= bottom - 4 or x >= 11) else 1.0
            px[x, y] = rgb(colour(x, y), k * (0.97 + random.random() * 0.06))
    for x, y, c, k in extra:
        px[x, y] = rgb(c, k)
    out.mkdir(parents=True, exist_ok=True)
    img.save(out / f"{name}_spawn_egg.png")
    print("Wrote", out / f"{name}_spawn_egg.png")

def archivist(x, y):
    """The open face: the page with its two eyes, ink below."""
    if y >= 13: return K
    if y <= 1: return E
    if y in (6, 7) and x in (4, 5, 6, 9, 10, 11): return R if (y == 7 and x in (5, 10)) else K
    if y in (3, 10, 12) and x % 4 != 1: return W
    return P

def book(x, y):
    """Lying open: two written pages, the spine down the middle, leather at the rim."""
    if x in (7, 8): return D
    if y <= 2 or y >= 13 or x <= 3 and y in (4, 5, 12): return L
    if y in (5, 7, 9, 11) and x not in (6, 9) and (x + y) % 5: return W
    return P

# The Archivist's cover thrown wide beside the face, and ink fingers round the other side.
wide = [(15, 3, L, .6), (15, 4, L, .8), (15, 5, G, .9), (15, 6, L, .8), (14, 2, L, .7), (14, 3, L, 1), (14, 4, L, 1), (14, 5, L, .9), (14, 6, L, .9), (15, 7, L, .55), (15, 8, L, .5),
        (0, 9, K, 1), (0, 11, K, .9), (0, 13, K, .8)]
egg("archivist", "archivist-f", archivist, wide, BIG)
egg("book", "book-b", book)

# Lantern iron, its lighter plate, the rust trim, the lantern's light and its hot middle.
I, S, U, F, H = "#3e4453", "#606982", "#8b5230", "#f9c966", "#ffffd5"

def chainwarden(x, y):
    """Its helm and its chest: two lit eyes, a rust collar, and the lantern alight behind the cage's bars."""
    if y == 3 and x in (6, 9): return F
    if y == 5: return U
    if 7 <= y <= 11 and 4 <= x <= 11: return I if x in (4, 6, 9, 11) or y in (7, 11) else H if y == 9 and x in (7, 8) else F
    if y == 13: return U
    return S if (x + 2 * y) % 7 == 0 else I

# A fist on its chain hanging clear of the egg on one side, and a length of chain on the other.
fists = [(0, 5, S, .8), (0, 6, I, .7), (0, 7, S, .8), (0, 8, I, .7), (0, 9, S, 1), (0, 10, I, 1), (0, 11, I, .75),
         (15, 6, S, .7), (15, 7, I, .6), (15, 8, S, .7)]
egg("chainwarden", "chainwarden-a", chainwarden, fists, BIG)

# Copper, its seams, its lit edge, the copper lantern's green glass and its pale middle.
C, M, B, N, O = "#b26247", "#84412b", "#d67b5b", "#99eb99", "#dcf8dc"

def marionette(x, y):
    """The puppet's face under its control bar: the bar across the top, a string down each side, two pale eyes and a jointed jaw."""
    if y == 3: return M
    if x in (4, 11) and 4 <= y <= 9: return M
    if y == 6 and x in (6, 9): return O
    if y == 7 and x in (6, 9): return N
    if y == 10 and 5 <= x <= 10: return M
    if y == 11 and x in (6, 9): return M
    if y in (1, 2) and x in (7, 8): return N
    return B if (x * 3 + y) % 8 == 0 else C

# The link of chain it hangs by, standing clear of the top of the egg.
link = [(7, 0, M, 1), (8, 0, C, 1)]
egg("marionette", "marionette-a", marionette, link)

# The cloak's slate, its folds, the dark in the hood, the soul glass, its bright middle, and iron.
Q, Z, V, X, Y, J = "#343b48", "#262b35", "#0e1116", "#5fd3ec", "#e4fbff", "#1f2a30"

def soulwick(x, y):
    """Its hood seen from the front: dark inside, and the soul lantern burning where its face should be."""
    if 3 <= y <= 9 and 5 <= x <= 10:
        if 4 <= y <= 8 and 6 <= x <= 9:
            if y == 4 or x in (6, 9) and y != 8: return J
            return Y if y == 6 and x in (7, 8) else X
        return V
    return Z if x % 3 == 1 else Q

# A torn cloak: tatters hanging below the egg, and a bone claw clear of each side.
tatters = [(5, 15, Q, .55), (8, 15, Q, .5), (10, 15, Q, .55), (1, 11, "#cfc6ad", .9), (14, 11, "#cfc6ad", .85), (1, 12, "#8f876f", 1), (14, 12, "#8f876f", 1)]
egg("soulwick", "soulwick-a", soulwick, tatters)
