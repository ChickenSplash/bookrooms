#!/usr/bin/env python3
"""Writes the librarian's enchanted-book trades for the Bookrooms from the game's own.

A librarian that rolls a trade while standing in the Bookrooms sells the library's enchantments
(#bookrooms:library_trades) in place of the usual ones; everything else about it is the game's.
For each level's enchanted-book trade this writes two files:
  data/minecraft/villager_trade/librarian/<n>/<name>.json   the game's trade, plus "not in the Bookrooms"
  data/bookrooms/villager_trade/librarian/<n>/enchanted_book.json   a copy that picks from the library's
      enchantments, with "in the Bookrooms"
and adds the copy to that level's list (data/minecraft/tags/villager_trade/librarian/level_<n>.json).
Run again after a Minecraft update (the game's trades are copied, so its changes must be picked up):
  python3 tools/trades.py [client jar]
"""
import json
import sys
import zipfile
from pathlib import Path

repo = Path(__file__).resolve().parent.parent
prism = Path.home() / ".local/share/PrismLauncher/libraries/com/mojang/minecraft"
version = json.loads((repo / "fabric/fabric.mod.json").read_text())["depends"]["minecraft"].lstrip("~")
jar = Path(sys.argv[1]) if len(sys.argv) > 1 else prism / version / f"minecraft-{version}-client.jar"

IN_LIBRARY = {"type": "minecraft:entity_properties", "entity": "this",
              "predicate": {"location": {"dimension": "bookrooms:bookrooms"}}}


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n")


with zipfile.ZipFile(jar) as game:
    found = 0
    for name in sorted(game.namelist()):
        if not (name.startswith("data/minecraft/villager_trade/librarian/") and name.endswith("enchanted_book.json")):
            continue
        level = name.split("/")[-2]
        trade = json.loads(game.read(name))
        enchant = [m for m in trade["given_item_modifier"] if m["type"] == "minecraft:enchant_randomly"]
        if "merchant_predicate" in trade or len(enchant) != 1:
            sys.exit(f"{name} is not the shape this script knows: look at it and update the script")
        write(repo / name, trade | {"merchant_predicate": {"type": "minecraft:inverted", "term": IN_LIBRARY}})
        enchant[0]["options"] = "#bookrooms:library_trades"
        write(repo / f"data/bookrooms/villager_trade/librarian/{level}/enchanted_book.json", trade | {"merchant_predicate": IN_LIBRARY})
        write(repo / f"data/minecraft/tags/villager_trade/librarian/level_{level}.json",
              {"values": [f"bookrooms:librarian/{level}/enchanted_book"]})
        found += 1
        print(f"level {level}: {name.split('/')[-1]}")
    if not found:
        sys.exit(f"No librarian enchanted-book trades in {jar}")
