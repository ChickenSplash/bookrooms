#!/usr/bin/env python3
"""Copies the mobs' models to the showcase page: showcase/models.js.

The game reads assets/bookrooms/entity_models/<name>.json and textures/entity/<name>.png; the page
can't reach those (it is published by itself, and a browser won't read files beside a local page), so
this writes them into one script the page loads, the texture and the spawn egg's picture as data URLs. build.sh runs it, so the
page always shows the models the jar was built with. Run by hand: python3 tools/models.py
"""
import base64
import json
from pathlib import Path

root = Path(__file__).resolve().parent.parent
models = {}
for file in sorted((root / "assets/bookrooms/entity_models").glob("*.json")):
    model = json.loads(file.read_text())
    png = root / "assets/bookrooms/textures/entity" / (model["texture"] + ".png")
    model["image"] = "data:image/png;base64," + base64.b64encode(png.read_bytes()).decode()
    egg = root / "assets/bookrooms/textures/item" / (file.stem + "_spawn_egg.png")
    model["egg"] = "data:image/png;base64," + base64.b64encode(egg.read_bytes()).decode()
    models[file.stem] = model
out = root / "showcase/models.js"
out.write_text("// Made by tools/models.py from assets/bookrooms/entity_models and textures/entity: don't edit.\n"
               "window.MODELS = " + json.dumps(models, separators=(",", ":")) + ";\n")
print("Wrote", out)
