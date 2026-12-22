#!/usr/bin/env python3
"""Copies the mobs' models to the showcase page: showcase/models.js.

The game reads assets/bookrooms/entity_models/<name>.json and textures/entity/<name>.png; the page
can't reach those (it is published by itself, and a browser won't read files beside a local page), so
this writes them into one script the page loads, the texture and the spawn egg's picture as data URLs. The lantern mobs' movement is copied
in from their design pages (design/chainwarden.html, design/marionette.html, design/soulwick.html). build.sh runs it, so the
page always shows the models the jar was built with. Run by hand: python3 tools/models.py
"""
import base64
import json
from pathlib import Path

root = Path(__file__).resolve().parent.parent
models = {}


def url(png):
    return "data:image/png;base64," + base64.b64encode(png.read_bytes()).decode()


for file in sorted((root / "assets/bookrooms/entity_models").glob("*.json")):
    if file.stem == "book_armor":   # worn by the book, not a mob: it goes in with the book's model
        continue
    model = json.loads(file.read_text())
    png = root / "assets/bookrooms/textures/entity" / (model["texture"] + ".png")
    model["image"] = url(png)
    egg = root / "assets/bookrooms/textures/item" / (file.stem + "_spawn_egg.png")
    model["egg"] = url(egg)
    glow = png.with_name(model["texture"] + "_glow.png")
    if glow.exists():   # what shines at full brightness, drawn over the rest
        model["glow"] = url(glow)
    if file.stem == "marionette":   # the game's own lantern and chain, which it hangs from
        model["blocks"] = {kind: url(root / f"showcase/textures/copper_{kind}.png") for kind in ("lantern", "chain")}
    if file.stem == "book":   # the plates it can wear, and their texture for each kind
        model["armor"] = json.loads(file.with_name("book_armor.json").read_text())
        model["armor"]["images"] = {p.stem: url(p) for p in sorted(png.with_name("book_armor").glob("*.png"))}
    models[file.stem] = model


def between(page, start, end):
    text = (root / "design" / page).read_text()
    return text[text.index(start):text.index(end)]


# The lantern mobs' movement: the very code of their design pages (itself the twin of the game's
# renderers), so the page, the wiki and the design pages can't drift apart.
rigs = ("window.RIGS = {\nchainwarden: (() => {\n" + between("chainwarden.html", "const rad = d =>", "// End of the movement.")
        + "\nreturn { pose, NORMAL, UNFOLDING, SETTLING, UNFOLD_TICKS, SETTLE_TICKS, SLAM_TICKS, PULL_TICKS, PULL_HIT, PULL_DRAG_END };\n})(),\n"
        "marionette: (() => {\n" + between("marionette.html", "// <pose>", "// </pose>")
        + "\nreturn { pose, PARTS, NAMES, NORMAL, WAKING, RETURNING, GRABBING, LIFTING, HOLDING, THROWING };\n})(),\n"
        "soulwick: (() => {\n" + between("soulwick.html", "const rad = d =>", "// End of the movement.")
        + "\nreturn { pose, burn, NORMAL, EMERGING, SETTLING, EMERGE_TICKS, SETTLE_TICKS, SLASH_TICKS };\n})(),\n};\n")
out = root / "showcase/models.js"
out.write_text("// Made by tools/models.py from assets/bookrooms/entity_models, textures/entity and the design pages' movement: don't edit.\n"
               "window.MODELS = " + json.dumps(models, separators=(",", ":")) + ";\n" + rigs)
print("Wrote", out)
