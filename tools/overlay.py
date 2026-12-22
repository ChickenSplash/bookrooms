#!/usr/bin/env python3
"""Writes overlay/1.21.1/ and overlay/1.20.1/: the mod's data and assets as those versions read them, made from the 26.4 files.

The files in data/ and assets/ are written for 26.4. 1.21.1 reads some of them in an older shape, so its jar
takes these in their place (the build puts overlay/<version>/ over data/ and assets/, and leaves out what
overlay/<version>/remove.txt lists; see buildSrc/src/main/kotlin/bookrooms.gradle.kts):
  loot tables     "functions" for "modifier", "conditions" for "condition", "function" and "condition" for
                  the "type" of each; the named predicate minecraft:tool/can_silk_touch written out in full
  enchantments    the same for "requirements"; #minecraft:enchantable/sword for melee_weapon (no spears);
                  the mod's own bookrooms:freezing for the game's Freezing effect, which 1.21.1 lacks
  recipes         each ingredient as {"item": ...}, and #minecraft:netherite_tool_materials as the ingot
  item tags       the flying book in #minecraft:enchantable/sword and sharp_weapon for melee_weapon
  block tags      #minecraft:bats_spawnable_on (new in 26.x) written out as 26.4 has it
  dimension type  the old fields for the attributes (beds explode, no anchors, fixed time)
  biomes          the old spawners, and the dimension's fog, sky and sounds as each biome's effects
  item models     classic models/item/ files for the 26.x item definitions in assets/bookrooms/items/
  blockstates     the Marionette's lantern as a plain lantern at every stage (1.21.1 has no copper lanterns)
  icon            textures/mob_effect/freezing.png for bookrooms:freezing
Copper that 1.21.1 lacks: the Marionette drops a plain chain for its copper chain, and no copper nuggets.
1.20.1 takes all of 1.21.1's, then more:
  folders         loot_tables, recipes, tags/blocks and tags/items (the plural names)
  loot tables     copy_nbt for copy_components (the nest's books as BlockEntityTag.books), enchant_randomly with a
                  list for a tag (bookrooms:library_loot) or none for any (minecraft:on_random_loot),
                  enchant_with_levels with treasure, looting_enchant, and the old silk touch predicate
  recipes         the result of a crafting or smithing recipe as {"item": ...}
  enchantments    none: the mod's are code in 1.20.1 (enchant/Enchantments), and so are the trades
                  and which items take them: the flying book needs code there to take a sword's (not written yet)
Run again after changing any of those files:
  python3 tools/overlay.py
"""
import json
import shutil
from pathlib import Path

repo = Path(__file__).resolve().parent.parent
out = repo / "overlay/1.21.1"  # the overlay being written (see build)
old = False  # whether it is 1.20.1's, which takes the older shapes on top of 1.21.1's

SILK_TOUCH = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
    {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
# 26.4 ids that 1.21.1 knows by another name.
RENAMED = {"minecraft:iron_chain": "minecraft:chain", "minecraft:copper_chain": "minecraft:chain",
           "#minecraft:enchantable/melee_weapon": "#minecraft:enchantable/sword",
           "minecraft:freezing": "bookrooms:freezing"}
# 26.4's own tags that 1.21.1 lacks, written out (bats_spawnable_on is new; 26.4's list is this one tag).
EXPANDED = {"#minecraft:bats_spawnable_on": ["#minecraft:base_stone_overworld"]}
# 1.20.1's names for some data folders.
FOLDERS = {"loot_table": "loot_tables", "recipe": "recipes", "tags/block": "tags/blocks", "tags/item": "tags/items"}
OLD_SILK_TOUCH = {"condition": "minecraft:match_tool", "predicate": {"enchantments": [
    {"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}
# Items 1.21.1 does not have: a loot pool that gives only these is left out.
MISSING = {"minecraft:copper_nugget"}


def read(path):
    return json.loads((repo / path).read_text())


def folder(path):
    """The path where this overlay's version looks for it."""
    path = str(path)
    if old:
        for new, older in FOLDERS.items():
            path = path.replace(f"/{new}/", f"/{older}/")
    return path


def write(path, value):
    target = out / folder(path)
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(value, indent=2) + "\n")


def renamed(value):
    """The value with every 26.4-only id in it swapped for 1.21.1's."""
    if isinstance(value, dict):
        return {k: renamed(v) for k, v in value.items()}
    if isinstance(value, list):
        return [renamed(v) for v in value]
    return RENAMED.get(value, value)


def condition(value):
    """A loot condition, 26.4's {"type": ...} or a named predicate, as 1.21.1's {"condition": ...}."""
    if value == "minecraft:tool/can_silk_touch":
        return OLD_SILK_TOUCH if old else SILK_TOUCH
    if isinstance(value, str):
        raise SystemExit(f"no 1.21.1 form for the predicate {value}")
    result = {"condition" if k == "type" else k: v for k, v in value.items()}
    if "term" in result:
        result["term"] = condition(result["term"])
    if "terms" in result:
        result["terms"] = [condition(t) for t in result["terms"]]
    return result


def listed(value):
    return value if isinstance(value, list) else [value]


def loot(value):
    """A loot table part: modifiers as functions, conditions as lists, each keyed the old way."""
    if isinstance(value, list):
        return [loot(v) for v in value]
    if not isinstance(value, dict):
        return value
    result = {}
    for k, v in value.items():
        if k == "modifier":
            result["functions"] = [function(f) for f in listed(v)]
        elif k == "condition":
            result["conditions"] = [condition(c) for c in listed(v)]
        else:
            result[k] = loot(v)
    return result


def function(value):
    result = {"function": value["type"], **loot({k: v for k, v in value.items() if k != "type"})}
    return older(result) if old else result


def older(function):
    """A 1.21.1 loot function as 1.20.1 has it."""
    name = function["function"]
    if name == "minecraft:copy_components":
        if function != {"function": name, "include": ["bookrooms:books"], "source": "block_entity"}:
            raise SystemExit(f"no 1.20.1 form for {function}")
        return {"function": "minecraft:copy_nbt", "source": "block_entity",
                "ops": [{"source": "books", "target": "BlockEntityTag.books", "op": "replace"}]}
    if name == "minecraft:enchant_randomly":
        options = function.pop("options", None)
        if options is not None and options != "#minecraft:on_random_loot":
            function["enchantments"] = enchantments_in(options)
        return function
    if name == "minecraft:enchant_with_levels":
        if function.pop("options") != "#minecraft:on_random_loot":
            raise SystemExit(f"no 1.20.1 form for {function}")
        return {**function, "treasure": True}
    if name == "minecraft:enchanted_count_increase":
        if function.pop("enchantment") != "minecraft:looting":
            raise SystemExit(f"no 1.20.1 form for {function}")
        return {**function, "function": "minecraft:looting_enchant"}
    return function


def enchantments_in(tag):
    """The enchantments in one of the mod's enchantment tags (#namespace:path), with any tags it names written out."""
    namespace, path = tag.removeprefix("#").split(":")
    values = read(f"data/{namespace}/tags/enchantment/{path}.json")["values"]
    return [e for v in values for e in (enchantments_in(v) if v.startswith("#") else [v])]


def gives_only_missing(pool):
    return all(entry.get("name") in MISSING for entry in pool["entries"])


def loot_tables():
    for path in sorted((repo / "data").glob("*/loot_table/**/*.json")):
        table = read(path.relative_to(repo))
        table["pools"] = [loot(pool) for pool in table["pools"] if not gives_only_missing(pool)]
        write(path.relative_to(repo), renamed(table))


def enchantments():
    for path in sorted((repo / "data/bookrooms/enchantment").glob("*.json")):
        enchantment = read(path.relative_to(repo))
        for effects in enchantment["effects"].values():
            for effect in effects:
                if "requirements" in effect:
                    effect["requirements"] = condition(effect["requirements"])
        write(path.relative_to(repo), renamed(enchantment))


def ingredient(value):
    value = {"#minecraft:netherite_tool_materials": "minecraft:netherite_ingot"}.get(value, value)
    return {"tag": value[1:]} if value.startswith("#") else {"item": value}


def recipes():
    for path in sorted((repo / "data/bookrooms/recipe").glob("*.json")):
        value = read(path.relative_to(repo))
        for key in ("ingredient", "addition", "base", "template"):
            if key in value:
                value[key] = ingredient(value[key])
        if "key" in value:
            value["key"] = {k: ingredient(v) for k, v in value["key"].items()}
        if old:
            result = value["result"]
            # The staff's own recipe reads an item stack as 1.20.1 saves one; the game's read {"item": ...}.
            staffs = value["type"] == "bookrooms:book_staff"
            value["result"] = {"id": result["id"], "Count": result.get("count", 1)} if staffs else {"item": result["id"]}
        write(path.relative_to(repo), value)


def color(hex_color):
    return int(hex_color.lstrip("#"), 16)


def dimension():
    """The dimension type, and the biome effects its attributes become (1.21.1 keeps fog, sky and sound per biome)."""
    path = "data/bookrooms/dimension_type/bookrooms.json"
    new = read(path)
    attributes = new["attributes"]
    beds = attributes["minecraft:gameplay/bed_rule"]
    if beds["can_sleep"] != "never" or not beds["destroy_on_use"]:
        raise SystemExit("the bed rule changed: 1.21.1 only has beds that work or beds that explode")
    write(path, {
        "ambient_light": new["ambient_light"],
        "bed_works": False,
        "coordinate_scale": new["coordinate_scale"],
        "effects": "minecraft:overworld",
        "fixed_time": 18000,
        "has_ceiling": new["has_ceiling"],
        "has_raids": True,
        "has_skylight": new["has_skylight"],
        "height": new["height"],
        "infiniburn": new["infiniburn"],
        "logical_height": new["logical_height"],
        "min_y": new["min_y"],
        "monster_spawn_block_light_limit": new["monster_spawn_block_light_limit"],
        "monster_spawn_light_level": new["monster_spawn_light_level"],
        "natural": False,
        "piglin_safe": False,
        "respawn_anchor_works": attributes["minecraft:gameplay/respawn_anchor_works"],
        "ultrawarm": False,
    })
    sounds = attributes["minecraft:audio/ambient_sounds"]
    return {
        "additions_sound": sounds["additions"],
        "ambient_sound": sounds["loop"],
        "fog_color": color(attributes["minecraft:visual/fog_color"]),
        "mood_sound": sounds["mood"],
        "sky_color": color(attributes["minecraft:visual/sky_color"]),
    }


def biomes(effects):
    for path in sorted((repo / "data/bookrooms/worldgen/biome").glob("*.json")):
        new = read(path.relative_to(repo))
        spawns = new["attributes"]["minecraft:gameplay/natural_mob_spawns"]["argument"]
        spawners = {category: [{"type": s["type"], "weight": s["weight"], "minCount": s["count"], "maxCount": s["count"]}
                               for s in entries] for category, entries in spawns["spawns_by_category"].items()}
        write(path.relative_to(repo), {
            "carvers": {},
            "downfall": new["downfall"],
            "effects": {**effects, "water_color": color(new["effects"]["water_color"]), "water_fog_color": 329011},
            "features": new["features"],
            "has_precipitation": new["has_precipitation"],
            "spawn_costs": spawns["spawn_costs"],
            "spawners": spawners,
            "temperature": new["temperature"],
        })


def models():
    """Each 26.x item definition that names one model becomes the item's classic model, which inherits from it."""
    for path in sorted((repo / "assets/bookrooms/items").glob("*.json")):
        model = read(path.relative_to(repo))["model"]
        if model["type"] != "minecraft:model":
            raise SystemExit(f"{path.name}: only plain models have a 1.21.1 form")
        if "tints" in model:  # no tints there: the layers as they are painted for it (<texture>_red)
            classic = read(f"assets/bookrooms/models/item/{path.stem}.json")
            classic["textures"] = {k: v + "_red" if v.endswith("_ribbon") else v for k, v in classic["textures"].items()}
            write(f"assets/bookrooms/models/item/{path.stem}.json", classic)
            continue
        if model["model"] == f"bookrooms:item/{path.stem}":
            continue  # the classic model is already there
        parent = RENAMED.get(model["model"], model["model"]).replace("minecraft:item/copper_lantern", "minecraft:item/lantern")
        write(f"assets/bookrooms/models/item/{path.stem}.json", {"parent": parent})


def tags():
    """Block tags that name one of the game's tags 1.21.1 lacks, with that tag's contents in its place.
    1.20.1 takes every block and item tag, in its own folders (but item enchantability is code there)."""
    for path in sorted((repo / "data").glob("*/tags/item/**/*.json")) if old else []:
        if "/enchantable/" not in str(path):
            write(path.relative_to(repo), read(path.relative_to(repo)))
    if not old:
        melee = read("data/minecraft/tags/item/enchantable/melee_weapon.json")
        for name in ("sword", "sharp_weapon"):
            write(f"data/minecraft/tags/item/enchantable/{name}.json", melee)
    for path in sorted((repo / "data").glob("*/tags/block/**/*.json")):
        tag = read(path.relative_to(repo))
        if old or any(value in EXPANDED for value in tag["values"]):
            tag["values"] = [v for value in tag["values"] for v in EXPANDED.get(value, [value])]
            write(path.relative_to(repo), tag)


def blockstates():
    path = "assets/bookrooms/blockstates/marionette_lantern.json"
    variants = read(path)["variants"]
    write(path, {"variants": {key: {"model": "minecraft:block/lantern_hanging" if "hanging=true" in key else "minecraft:block/lantern"}
                              for key in variants}})


def icon():
    """An 18 by 18 snowflake for the Freezing effect, in the game's ice blues."""
    from PIL import Image
    image = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    dark, light, white = (44, 92, 160, 255), (138, 199, 240, 255), (235, 248, 255, 255)
    for i in range(2, 16):
        for x, y in ((8, i), (9, i), (i, 8), (i, 9)):
            image.putpixel((x, y), light)
    for i in range(4, 14):
        for x, y in ((i, i), (17 - i, i)):
            image.putpixel((x, y), dark)
    for x, y in ((8, 2), (9, 2), (8, 15), (9, 15), (2, 8), (2, 9), (15, 8), (15, 9), (8, 8), (9, 9), (8, 9), (9, 8)):
        image.putpixel((x, y), white)
    target = out / "assets/bookrooms/textures/mob_effect/freezing.png"
    target.parent.mkdir(parents=True, exist_ok=True)
    image.save(target)


def build(version):
    global out, old
    out, old = repo / f"overlay/{version}", version == "1.20.1"
    if out.exists():
        shutil.rmtree(out)
    loot_tables()
    if not old:
        enchantments()
    recipes()
    tags()
    biomes(dimension())
    models()
    blockstates()
    icon()
    removed = (
        f"# What the {version} jar leaves out of data/ and assets/: things {version} does not read. Written by tools/overlay.py.\n"
        f"# Trades are code in {version} (see mixin/LibrarianTradesMixin).\n"
        "data/*/villager_trade/**\n"
        "data/minecraft/tags/villager_trade/**\n"
        f"# 26.x item definitions: {version} takes models/item/ (written here).\n"
        "assets/bookrooms/items/**\n")
    if old:
        removed += (
            "# Enchantments are code in 1.20.1 (enchant/Enchantments), and so is which items take them.\n"
            "data/bookrooms/enchantment/**\n"
            "# The folders 1.20.1 knows by other names (written here under those).\n"
            "data/*/loot_table/**\n"
            "data/*/recipe/**\n"
            "data/*/tags/block/**\n"
            "data/*/tags/item/**\n")
    (out / "remove.txt").write_text(removed)


def main():
    build("1.21.1")
    build("1.20.1")


if __name__ == "__main__":
    main()
