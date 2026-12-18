#!/usr/bin/env python3
"""Paints the book staff's item texture: assets/bookrooms/textures/item/book_staff.png (16 x 16).

The "bookmark wand" (design 3 of design/staff-ideas.html, picked 2026-12-18): a stick with a gold tip and the
red bookmark ribbon that also marks a claimed book tied below it. Run: python3 tools/staff.py
"""
from pathlib import Path
from PIL import Image

PALETTE = {
    "a": "#493615", "b": "#281e0b", "c": "#896727", "d": "#684e1e",  # the stick, as the game's
    "g": "#d3a216", "G": "#8a6410", "y": "#f2d45c",                  # the gold tip
    "r": "#c51339", "R": "#6c1717", "S": "#9d1b37",                  # the ribbon
}
ROWS = [
    "................",
    "............gy..",
    "...........gGg..",
    "...........acb..",
    "..........rrr...",
    ".........rSacbr.",
    "........R.adb.Sr",
    ".........acb...R",
    "........adb.....",
    ".......acb......",
    "......adb.......",
    ".....acb........",
    "....adb.........",
    "...acb..........",
    "..acb...........",
    "..bb............",
]

img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
for y, row in enumerate(ROWS):
    for x, ch in enumerate(row):
        if ch != ".":
            n = int(PALETTE[ch][1:], 16)
            img.putpixel((x, y), (n >> 16, n >> 8 & 255, n & 255, 255))
out = Path(__file__).resolve().parent.parent / "assets/bookrooms/textures/item/book_staff.png"
img.save(out)
print("Wrote", out)
