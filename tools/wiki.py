#!/usr/bin/env python3
"""Builds the wiki (showcase/wiki/*.html), and the header and footer every page of the site shares.

Each page is an article written by hand in tools/wiki/pages/<slug>.html, with {{name}} where a figure goes
and {{component:argument}} where a generated piece goes (a drops table, an enchantment's levels...). The
figures come from the files the jar is built from (enchantments, loot tables, recipes, lang, and constants
and attributes in the Java), so the wiki says what the mod actually does. The infobox on the right of each
page is built here from the same files. The site's shared header and footer are written into the main
page (showcase/index.html) too, between its site-header and site-footer markers, so every page has the same
top bar. build.sh runs this. Run by hand: python3 tools/wiki.py
"""
import functools
import hashlib
import html
import json
import re
import shutil
from pathlib import Path
from PIL import Image

root = Path(__file__).resolve().parent.parent
src = root / "tools/wiki"
site = root / "showcase"
out = site / "wiki"
lang = json.loads((root / "assets/bookrooms/lang/en_us.json").read_text())
GITHUB_URL = "https://github.com/ChickenSplash/bookrooms"


def read(path):
    return json.loads((root / path).read_text())


def java_text(cls):
    """A class's source, found by its name anywhere in src/; "Layout" is the whole layout package (world/layout/)."""
    src = root / "src/dev/chickensplash/bookrooms"
    if cls == "Layout":
        return "\n".join(p.read_text() for p in sorted((src / "world/layout").glob("*.java")))
    found = list(src.rglob(cls + ".java"))
    if len(found) != 1:
        raise SystemExit(f"wiki.py: no single {cls}.java in src/")
    return found[0].read_text()


def java(cls, name):
    """A constant (static final), attribute or builder value from the mod's Java, as a number."""
    text = java_text(cls)
    for pattern in (rf"static final \w+ (?:\w+ = [0-9.]+f?, )*{name} = ([0-9.]+)f?[,;]", rf"Attributes\.{name}, ([0-9.]+)\)",
                    rf"\b{name} = ([0-9.]+);", rf"\.{name}\(([0-9.]+)f?[,)]"):
        m = re.search(pattern, text)
        if m:
            v = float(m[1])
            return int(v) if v == int(v) else v
    raise SystemExit(f"wiki.py: {name} not found in {cls}.java")


def num(v):
    return str(int(v)) if v == int(v) else f"{v:g}"


def pct(p):
    p *= 100
    return f"{p:.0f}%" if p >= 10 or p == int(p) else f"{p:.1f}%"


def roman(n):
    return ["", "I", "II", "III", "IV", "V"][n]


def esc(s):
    return html.escape(str(s))


def slugify(text):
    return re.sub(r"[^a-z0-9]+", "-", re.sub(r"<[^>]+>", "", text).lower()).strip("-")


# ---------- names and pictures ----------

T = "../textures/"
NAMES = {"minecraft:book": "Book", "minecraft:paper": "Paper", "minecraft:written_book": "Written book",
         "minecraft:enchanted_book": "Enchanted book", "minecraft:fire_aspect": "Fire Aspect",
         "bookrooms:book_staff": "Book staff", "bookrooms:book_nest": "Book nest", "bookrooms:book_bed": "Book bed",
         "bookrooms:flying_book": "Flying book",
         "bookrooms:chainwarden_lantern": "Chainwarden lantern", "bookrooms:marionette_lantern": "Marionette lantern",
         "bookrooms:soulwick_lantern": "Soulwick lantern", "minecraft:soul_lantern": "Soul lantern", "minecraft:soul_sand": "Soul sand",
         "minecraft:iron_chain": "Iron chain", "minecraft:iron_nugget": "Iron nugget", "minecraft:lantern": "Lantern",
         "minecraft:copper_ingot": "Copper ingot", "minecraft:copper_nugget": "Copper nugget", "minecraft:copper_chain": "Copper chain"}
ICONS = {"minecraft:book": T + "book.png", "minecraft:paper": T + "paper.png", "minecraft:written_book": T + "written_book.png",
         "minecraft:enchanted_book": T + "enchanted_book.png", "bookrooms:book_staff": "img/book_staff.png",
         "bookrooms:flying_book": "img/flying_book.png",
         "bookrooms:book_nest": T + "bookshelf.png", "bookrooms:book_bed": T + "book_bed.png", "minecraft:lantern": T + "lantern.png",
         "bookrooms:chainwarden_lantern": T + "lantern.png", "bookrooms:marionette_lantern": T + "lantern.png",
         "bookrooms:soulwick_lantern": T + "soul_lantern.png", "minecraft:soul_lantern": T + "soul_lantern.png", "minecraft:soul_sand": T + "soul_sand.png"}
LINKS = {"bookrooms:flying_book": "flying-book.html#as-an-item",
         "bookrooms:book_staff": "book-staff.html", "bookrooms:book_nest": "book-nest.html", "bookrooms:book_bed": "book-bed.html",
         "bookrooms:chainwarden_lantern": "living-lanterns.html", "bookrooms:marionette_lantern": "living-lanterns.html",
         "bookrooms:soulwick_lantern": "living-lanterns.html"}
for _kind in ("leather", "copper", "iron", "golden", "diamond", "netherite"):
    _id = f"bookrooms:{_kind}_book_armor"
    NAMES[_id], ICONS[_id], LINKS[_id] = f"{_kind.capitalize()} book armour", f"img/{_kind}_book_armor.png", "book-armour.html"
EFFECTS = {"minecraft:poison": "Poison", "minecraft:wither": "Wither", "minecraft:freezing": "Freezing"}
TAGS = {"bookrooms:flying_book": "Flying books only", "#minecraft:enchantable/fire_aspect": "Swords, spears, maces and flying books"}
RARITY = {10: "Common", 5: "Uncommon", 2: "Rare", 1: "Very rare"}


def name(id):
    if id in NAMES:
        return NAMES[id]
    ns, path = id.split(":")
    for kind in ("item", "block", "entity", "enchantment"):
        if f"{kind}.{ns}.{path}" in lang:
            return lang[f"{kind}.{ns}.{path}"]
    return path.replace("_", " ").capitalize()


def linked(id):
    return f'<a href="{LINKS[id]}">{esc(name(id))}</a>' if id in LINKS else esc(name(id))


def icon(id):
    return f'<img class="ic" src="{ICONS[id]}" alt="">' if id in ICONS else ""


def hearts(points):
    """Health or damage as the game shows it: a heart for every 2 points."""
    h = points / 2
    words = "half a heart" if points == 1 else f"{num(h)} heart{'s' if h != 1 else ''}"
    return f'<span class="hearts"><img src="{T}{"heart_half" if points < 2 else "heart"}.png" alt="">{num(points)} ({words})</span>'


def code(s):
    return f"<code>{esc(s)}</code>"


# ---------- loot ----------

def as_list(x):
    return x if isinstance(x, list) else [x] if x else []


def rolls_of(pool):
    r = pool["rolls"]
    return list(range(r["min"], r["max"] + 1)) if isinstance(r, dict) else [r]


def chance_in_chest(pool, p):
    """The chance a chest holds at least one of an entry drawn with chance p on each roll."""
    rs = rolls_of(pool)
    return sum(1 - (1 - p) ** n for n in rs) / len(rs)


def pool_chance(pool):
    c = pool.get("condition")
    return c["chance"] if c and c.get("type") == "minecraft:random_chance" else 1


def count_of(entry):
    for m in as_list(entry.get("modifier")):
        if m["type"] == "minecraft:set_count":
            c = m["count"]
            return f'{c["min"]} to {c["max"]}' if isinstance(c, dict) else str(c)
    return "1"


def note_of(entry):
    notes = []
    for m in as_list(entry.get("modifier")):
        t = m["type"]
        if t == "minecraft:enchant_with_levels":
            notes.append(f'enchanted as at level {m["levels"]}')
        elif t == "minecraft:enchant_randomly":
            notes.append("with one of the library's own enchantments" if "library_loot" in m.get("options", "") else "with a random enchantment")
        elif t == "bookrooms:gibberish":
            notes.append("of made-up words")
        elif t == "minecraft:copy_components":
            notes.append("with its books inside")
    return ", ".join(notes)


def shown_id(entry):
    return "minecraft:enchanted_book" if re.search(r"enchant_(randomly|with_levels)", json.dumps(entry.get("modifier", ""))) else entry["name"]


def item_label(entry):
    note = note_of(entry)
    return f'<div class="item">{icon(shown_id(entry))}<span>{linked(entry["name"])}{f"<small>{esc(note)}</small>" if note else ""}</span></div>'


def drop_rows(path):
    """(entry, count, chance or condition) for every line of a mob's or block's loot table."""
    rows = []
    for pool in read(f"data/bookrooms/loot_table/{path}.json")["pools"]:
        entries = pool["entries"]
        if entries[0]["type"] == "minecraft:alternatives":
            for e in entries[0]["children"]:
                rows.append((e, count_of(e), "With Silk Touch" if "silk_touch" in json.dumps(e.get("condition", "")) else "Otherwise"))
            continue
        w = sum(e.get("weight", 1) for e in entries)
        for e in entries:
            rows.append((e, count_of(e), pct(pool_chance(pool) * e.get("weight", 1) / w)))
    return rows


# ---------- enchantments ----------

library_loot = read("data/bookrooms/tags/enchantment/library_loot.json")["values"]
trades = read("data/bookrooms/tags/enchantment/library_trades.json")["values"]
chest = read("data/bookrooms/loot_table/chests/library.json")
main_pool = chest["pools"][0]
armour_pool = chest["pools"][2]   # its first entry is nothing at all
chest_total = sum(e.get("weight", 1) for e in main_pool["entries"])
lib_roll = next(e for e in main_pool["entries"] if "library_loot" in json.dumps(e.get("modifier", "")))["weight"] / chest_total
ENCH = sorted((f.stem for f in (root / "data/bookrooms/enchantment").glob("*.json")),
              key=lambda s: (library_loot.index("bookrooms:" + s) if "bookrooms:" + s in library_loot else 99, s))


def ench(e):
    return read(f"data/bookrooms/enchantment/{e}.json")


def effects(e, level):
    """(icon, text) for what a hit does at a level."""
    if e == "thick_pages":
        return [("heart", f"{num((java('BookEntity', 'MAX_HEALTH') + java('BookEntity', 'THICK_PAGES_HEALTH') * level) / 2)} hearts")]
    if e == "fresh_ink":
        secs = (java("BookEntity", "FRESH_INK_TICKS") - java("BookEntity", "FRESH_INK_LESS") * level) / 20
        return [("heart", f"A heart every {num(secs * 2)} seconds")]
    lines = []
    for hook in ench(e).get("effects", {}).get("minecraft:post_attack", []):
        eff = hook["effect"]
        for part in eff.get("effects", [eff]):
            if part["type"] == "bookrooms:freeze":
                lines.append(("freezing", "Frozen through at once"))
            elif part["type"] == "minecraft:apply_mob_effect":
                amp = part["min_amplifier"] + 1
                d = part["min_duration"]
                secs = d["base"] + d["per_level_above_first"] * (level - 1)
                label = EFFECTS.get(part["to_apply"], name(part["to_apply"])) + (f" {roman(amp)}" if amp > 1 else "")
                lines.append((part["to_apply"].split(":")[1], f"{label} for {num(secs)} s"))
    return lines


def ench_applies(e):
    items = ench(e).get("supported_items")
    return TAGS.get(items, items) if items else "No item: it stays a book"


def ench_clashes(e):
    ex = ench(e).get("exclusive_set")
    if not ex:
        return []
    return [v for v in read("data/" + ex[1:].replace(":", "/tags/enchantment/", 1) + ".json")["values"] if v != "bookrooms:" + e]


def ench_sources(e):
    """(short, long) ways to get it."""
    id, found = "bookrooms:" + e, []
    if id in library_loot:
        found.append(('<a href="library-chests.html">Library chests</a>',
                      f'<a href="library-chests.html">Library chests</a>: in about {pct(chance_in_chest(main_pool, lib_roll / len(library_loot)))} of chests, at a random level'))
        if "#bookrooms:library_loot" in trades:
            found.append(("Librarians", "Librarians who take their job in the Bookrooms, in place of the usual enchanted books"))
    for r in sorted((root / "data/bookrooms/recipe").glob("*.json")):
        if id in json.dumps(json.loads(r.read_text())["result"]):
            found.append(("Crafting", 'Crafting: a book and a <a href="book-staff.html">book staff</a>, anywhere in the grid (costs the staff 1 use)'))
    return found


def ench_link(v):
    return f'<a href="{v.split(":")[1]}.html">{esc(name(v))}</a>' if v.startswith("bookrooms:") else esc(name(v))


# ---------- components: {{name:argument}} in a page ----------

def table(head, rows):
    return f'<div class="wrap"><table class="data"><thead><tr>{"".join(f"<th>{h}</th>" for h in head)}</tr></thead><tbody>{"".join(rows)}</tbody></table></div>'


def c_drops(path):
    return table(["Drop", "Count", "Chance"], [f"<tr><td>{item_label(e)}</td><td class=n>{c}</td><td class=n>{p}</td></tr>" for e, c, p in drop_rows(path)])


def c_chest(_):
    rows = []
    for e in main_pool["entries"]:
        p = e.get("weight", 1) / chest_total
        rows.append(f"<tr><td>{item_label(e)}</td><td class=n>{count_of(e)}</td><td class=n>{e.get('weight', 1)}</td><td class=n>{pct(p)}</td><td class=n>{pct(chance_in_chest(main_pool, p))}</td></tr>")
    for pool in chest["pools"][1:]:
        total = sum(e.get("weight", 1) for e in pool["entries"])
        for e in pool["entries"]:
            if e["type"] == "minecraft:empty":
                continue
            if len(pool["entries"]) > 1:   # the book armour: draws of its own, most of them empty
                p = e["weight"] / total
                rows.append(f"<tr><td>{item_label(e)}</td><td class=n>{count_of(e)}</td><td class=n>own draws</td><td class=n>{pct(p)}</td><td class=n>{pct(chance_in_chest(pool, p))}</td></tr>")
                continue
            rows.append(f"<tr><td>{item_label(e)}</td><td class=n>{count_of(e)}</td><td class=n>own roll</td><td class=n>{pct(pool_chance(pool))}</td><td class=n>{pct(pool_chance(pool))}</td></tr>")
    return table(["Item", "Count", "Weight", "Each draw", "Chests with one"], rows)


def c_levels(e):
    rows = []
    for lv in range(1, ench(e)["max_level"] + 1):
        fx = effects(e, lv)
        if fx:
            cells = "".join(f'<span class="fx"><img class="ic" src="{T}{k}.png" alt="">{esc(t)}</span>' for k, t in fx)
            rows.append(f"<tr><th>{esc(name('bookrooms:' + e))} {roman(lv)}</th><td>{cells}</td></tr>")
    return table(["Level", {"thick_pages": "A flying book's health", "fresh_ink": "A hurt flying book heals"}.get(e, "Each direct hit")], rows) if rows else ""


def c_sources(e):
    return "<ul>" + "".join(f"<li>{long}</li>" for _, long in ench_sources(e)) + "</ul>"


def c_enchantments(_):
    rows = []
    for e in ENCH:
        fx, top = effects(e, 1), ench(e)["max_level"]
        what = ("; ".join(t for _, t in fx) + (f" at level I, longer at {roman(top)}" if top > 1 else "")) if fx else ""
        if e == "thick_pages":
            what = f"More health for a flying book: {effects(e, 1)[0][1]} at level I, {effects(e, top)[0][1]} at {roman(top)}"
        if e == "fresh_ink":
            what = f"Slowly heals a flying book: a heart every {num((java('BookEntity', 'FRESH_INK_TICKS') - java('BookEntity', 'FRESH_INK_LESS') * top) / 10)} seconds at {roman(top)}"
        rows.append(f'<tr><td><div class="item"><img class="ic" src="{T}enchanted_book.png" alt=""><a href="{e}.html">{esc(name("bookrooms:" + e))}</a></div></td>'
                    f"<td class=n>{roman(top)}</td><td>{esc(ench_applies(e))}</td><td>{esc(what)}</td></tr>")
    return table(["Enchantment", "Max", "Goes on", "What it does"], rows)


def c_tiles(_):
    tiles = []
    for group, pages in groups():
        if group:
            tiles.append(f'<a class="tile" href="{pages[0]["slug"]}.html"><img src="{pages[0]["icon"]}" alt=""><h3>{group}</h3>'
                         f'<p>{esc(", ".join(p["title"] for p in pages))}</p></a>')
    return f'<div class="tiles">{"".join(tiles)}</div>'


def c_clash(e):
    clash = ench_clashes(e)
    return f"<li>Can't be on the same item as {', '.join(ench_link(v) for v in clash)}.</li>" if clash else ""


COMPONENTS = {"drops": c_drops, "chest": c_chest, "levels": c_levels, "sources": c_sources,
              "enchantments": c_enchantments, "tiles": c_tiles, "clash": c_clash}  # more added below


# ---------- infoboxes ----------

def infobox(title, media, rows, caption=""):
    def row(r):
        if r[0] == "head":
            return f'<tr class="ib-head"><th colspan="2">{r[1]}</th></tr>'
        if r[1].startswith("<code>"):   # ids run long: a row of their own, label above
            return f'<tr><td class="ib-code" colspan="2"><span>{r[0]}</span>{r[1]}</td></tr>'
        return f"<tr><th>{r[0]}</th><td>{r[1]}</td></tr>"
    body = "".join(row(r) for r in rows)
    return (f'<aside class="infobox"><div class="ib-title">{esc(title)}</div>{media}'
            f'{f"<div class=ib-caption>{caption}</div>" if caption else ""}<table>{body}</table></aside>')


def armour_menu(chosen=""):
    """The menu that dresses the flying book's 3D model (see showcase/mobs.js)."""
    options = "".join(f'<option value="{k}"{" selected" if k == chosen else ""}>{k.capitalize() or "None"}</option>' for k in ["", *(k[0] for k in armour_kinds())])
    return f'<label class="armour">Armour <select data-armor autocomplete="off">{options}</select></label>'


def mob_media(mob, poses, label, extra=""):
    buttons = "".join(f'<button type="button" data-pose="{p}" aria-pressed="{str(i == 0).lower()}">{p}</button>' for i, p in enumerate(poses))
    return (f'<div data-mob="{mob}"><div class="ib-media"><canvas role="img" aria-label="{esc(label)}"></canvas>'
            '<div class="zoom"><button type="button" data-zoom="1.25" aria-label="Zoom in">+</button><button type="button" data-zoom="0.8" aria-label="Zoom out">-</button></div></div>'
            f'<div class="poses" role="group" aria-label="Pose">{buttons}{extra}</div></div>')


def img_media(path, alt, shot=False):
    return f'<div class="ib-media"><img{" class=shot" if shot else ""} src="{path}" alt="{esc(alt)}"></div>'


def drops_cell(path):
    items = "".join(f"<li>{icon(shown_id(e))}<span>{esc(name(e['name']))}{f' ×{c}' if c != '1' else ''} · {p}</span></li>" for e, c, p in drop_rows(path))
    return f'<ul class="ib-list">{items}</ul>'


def book_size():
    m = re.search(r"BookEntity::new.*?\.sized\(([0-9.]+)f, ([0-9.]+)f\)", java_text("Content"), re.S)
    return f"{num(float(m[1]))} × {num(float(m[2]))} blocks"


def ib_flying_book():
    return infobox("Flying book", mob_media("book", ["Fly", "Angry"], "A 3D model of a flying book flapping its two halves like wings", armour_menu()), [
        ("head", "Statistics"),
        ("Behaviour", "Neutral"),
        ("Health", hearts(D["book_health"]) + f'<br>Up to {effects("thick_pages", 4)[0][1]} with <a href="thick_pages.html">Thick Pages</a>'),
        ("Attack", hearts(D["book_damage"])),
        ("Size", book_size()),
        ("Flying speed", f'{num(java("BookEntity", "FLYING_SPEED"))}, faster as it dives'),
        ("Experience", num(D["book_xp"])),
        ("head", "Spawning"),
        ("Lives in", f'<a href="book-nest.html">Book nests</a>, {D["nest_books"]} each'),
        ("Also from", 'Its <a href="#as-an-item">item</a>'),
        ("head", "Drops"),
        ("Killed", drops_cell("entities/book") + "and its armour"),
        ("head", "Technical"),
        ("ID", code("bookrooms:book")),
        ("Item", code("bookrooms:flying_book")),
    ], "Drag to turn it round")


def ib_archivist():
    return infobox("Archivist", mob_media("archivist", ["Idle", "Walk", "Crawl", "Attack", "Summon"], "A 3D model of the Archivist: a tall, thin, hunched figure in a robe of written pages, with a closed book for a face"), [
        ("head", "Statistics"),
        ("Behaviour", "Hostile"),
        ("Health", hearts(D["archivist_health"])),
        ("Attack", hearts(D["archivist_damage"])),
        ("Size", f'{num(java("ArchivistEntity", "WIDTH"))} × {num(java("ArchivistEntity", "HEIGHT"))} blocks ({num(java("ArchivistEntity", "CRAWL_HEIGHT"))} high crawling)'),
        ("Follows", f'Up to {D["archivist_follow"]} blocks'),
        ("Speed", f'{num(java("ArchivistEntity", "MOVEMENT_SPEED"))}, and {num(round(java("ArchivistEntity", "MOVEMENT_SPEED") + java("ArchivistEntity", "ANGRY_SPEED"), 3))} with prey (a zombie is 0.23)'),
        ("Experience", num(D["archivist_xp"])),
        ("head", "Spawning"),
        ("From", f'The library\'s bookshelves: {D["archivist_chance"]} broken brings one'),
        ("head", "Drops"),
        ("Killed", drops_cell("entities/archivist")),
        ("head", "Technical"),
        ("ID", code("bookrooms:archivist")),
    ], "Drag to turn it round")


def seconds(ticks):
    return num(ticks / 20)


def ib_chainwarden():
    c = "ChainwardenEntity"
    return infobox("Chainwarden", mob_media("chainwarden", ["Idle", "Walk", "Slam", "Chain pull", "Fold"], "A 3D model of the Chainwarden: an iron cage on two legs round a lit lantern, with a helm and a heavy fist on a chain for each arm"), [
        ("head", "Statistics"),
        ("Behaviour", "Hostile"),
        ("Health", hearts(D["cw_health"])),
        ("Armour", num(java(c, "ARMOR"))),
        ("Slam", hearts(D["cw_damage"]) + ", thrown upward"),
        ("Chain pull", hearts(D["cw_pull"]) + ", dragged in"),
        ("Pull range", f'{D["cw_pull_min"]} to {D["cw_follow"]} blocks, clear line'),
        ("Size", f'{num(java(c, "WIDTH"))} × {num(java(c, "HEIGHT"))} blocks'),
        ("Follows", f'Up to {D["cw_follow"]} blocks'),
        ("Experience", num(java(c, "xpReward"))),
        ("head", "Spawning"),
        ("Sleeps as", '<a href="living-lanterns.html">An iron lantern</a>'),
        ("How many", f'1 in {D["lantern_one_in"]} iron lanterns'),
        ("head", "Drops"),
        ("Killed", drops_cell("entities/chainwarden")),
        ("head", "Technical"),
        ("ID", code("bookrooms:chainwarden")),
    ], "Drag to turn it round")


def ib_marionette():
    c = "MarionetteEntity"
    return infobox("Marionette", mob_media("marionette", ["Idle", "Move", "Strike", "Hoist", "Fold"], "A 3D model of the Marionette: a jointed copper puppet hanging on strings under a copper lantern, on a chain from the ceiling"), [
        ("head", "Statistics"),
        ("Behaviour", "Hostile"),
        ("Health", hearts(D["mar_health"])),
        ("Strike", hearts(D["mar_damage"])),
        ("Hoist", f'Lifts up to {D["mar_rise"]} blocks, then throws down'),
        ("Size", f'{num(java(c, "WIDTH"))} × {num(java(c, "HEIGHT"))} blocks'),
        ("Follows", f'Up to {num(java(c, "FOLLOW_RANGE"))} blocks, under its own ceiling'),
        ("Experience", num(java(c, "xpReward"))),
        ("head", "Spawning"),
        ("Sleeps as", '<a href="living-lanterns.html">A copper lantern</a>'),
        ("How many", f'1 in {D["lantern_one_in"]} copper lanterns'),
        ("head", "Drops"),
        ("Killed", drops_cell("entities/marionette")),
        ("head", "Technical"),
        ("ID", code("bookrooms:marionette")),
    ], "Drag to turn it round")


def ib_soulwick():
    c = "SoulwickEntity"
    return infobox("Soulwick", mob_media("soulwick", ["Idle", "Drift", "Claw", "Fold"], "A 3D model of the Soulwick: a hooded wraith in a slate cloak worn to rags, with no legs and long bone claws, a soul lantern burning blue inside its hood where its face should be"), [
        ("head", "Statistics"),
        ("Behaviour", "Hostile, roams"),
        ("Health", hearts(D["sw_health"])),
        ("Claw", hearts(D["sw_damage"]) + f', Slowness for {D["sw_chill"]} seconds'),
        ("Size", f'{num(java(c, "WIDTH"))} × {num(java(c, "HEIGHT"))} blocks'),
        ("Follows", f'Up to {D["sw_follow"]} blocks, on its own floor'),
        ("Seen", f'Within {D["sw_visible"]} blocks'),
        ("Type", "Undead"),
        ("Walks through", "Bookshelves"),
        ("Experience", num(java(c, "xpReward"))),
        ("head", "Spawning"),
        ("Sleeps as", '<a href="living-lanterns.html">A soul lantern</a>'),
        ("How many", f'1 in {D["sw_one_in"]} soul lanterns'),
        ("head", "Drops"),
        ("Killed", drops_cell("entities/soulwick")),
        ("head", "Technical"),
        ("ID", code("bookrooms:soulwick")),
    ], "Drag to turn it round")


def ib_living_lanterns():
    return infobox("Living lanterns", img_media(T + "lantern.png", "A living lantern: it looks just like a lantern"), [
        ("head", "Blocks"),
        ("Look like", "An iron lantern, a copper lantern, a soul lantern"),
        ("Hold", '<a href="chainwarden.html">Chainwarden</a>, <a href="marionette.html">Marionette</a>, <a href="soulwick.html">Soulwick</a>'),
        ("Tool", "Pickaxe"),
        ("Generate", f'1 in {D["lantern_one_in"]} iron lanterns, 1 in {D["lantern_one_in"]} copper ones, 1 in {D["sw_one_in"]} soul ones'),
        ("head", "Drops"),
        ("Broken", "Itself with Silk Touch; otherwise its mob wakes"),
        ("head", "Technical"),
        ("IDs", code("bookrooms:chainwarden_lantern")),
        ("", code("bookrooms:marionette_lantern")),
        ("", code("bookrooms:soulwick_lantern")),
    ])


def ib_book_staff():
    return infobox("Book staff", img_media("img/book_staff.png", "The book staff: a wooden wand with a gold tip and a red bookmark ribbon"), [
        ("head", "Item"),
        ("Type", "Tool"),
        ("Durability", f'{D["staff_uses"]} uses, never breaks'),
        ("Rarity", 'Rare (an aqua name)'),
        ("Stacks", "No"),
        ("Takes", "Unbreaking, Mending"),
        ("head", "Obtaining"),
        ("Found in", f'<a href="library-chests.html">Library chests</a> ({D["staff_chance"]})'),
        ("Used in", '<a href="flying-book.html#as-an-item">Flying books</a> (crafting)'),
        ("head", "Technical"),
        ("ID", code("bookrooms:book_staff")),
    ])


def armour_kinds():
    """(id, armour, toughness, knockback resistance) of each kind, from BookArmorItem.Kind."""
    found = re.findall(r"([A-Z]+)\((\d+), (\d+), ([0-9.]+)\)", java_text("BookArmorItem").split("enum Kind {")[1].split(";")[0])
    if len(found) != 6:
        raise SystemExit("wiki.py: couldn't read the kinds of book armour from BookArmorItem.java")
    return [(k.lower(), int(a), int(t), float(r)) for k, a, t, r in found]


def c_book_armour(_):
    made = {"leather": "3 leather", "copper": "3 copper ingots", "iron": "3 iron ingots", "golden": "3 gold ingots", "diamond": "3 diamonds",
            "netherite": "Diamond book armour, upgraded"}
    rows = [f'<tr><td><div class="item"><img class="ic" src="img/{k}_book_armor.png" alt="">{k.capitalize()}</div></td><td class=n>{a}</td><td class=n>{t or "-"}</td>'
            f'<td>{made[k]}{"; fireproof" if k == "netherite" else ""}</td></tr>' for k, a, t, _ in armour_kinds()]
    return table(["Kind", "Armour", "Toughness", "Made from"], rows)


COMPONENTS["book_armour"] = c_book_armour


def ib_book_armour():
    kinds = armour_kinds()
    return infobox("Book armour", mob_media("book", ["Fly", "Angry"], "A 3D model of a flying book wearing book armour: plates round its covers and spine", armour_menu("iron")), [
        ("head", "Item"),
        ("Worn by", 'Your <a href="flying-book.html">flying books</a>'),
        ("Armour", f"{kinds[0][1]} to {kinds[-1][1]}"),
        ("Durability", "Never wears out"),
        ("Stacks", "No"),
        ("head", "Obtaining"),
        ("Crafted from", "3 of its material"),
        ("Found in", f'<a href="library-chests.html">Library chests</a>, {D["armour_chance"]} of them'),
        ("head", "Technical"),
        *[("IDs" if i == 0 else "", code(f"bookrooms:{k[0]}_book_armor")) for i, k in enumerate(kinds)],
    ], "Drag to turn it round")


def ib_book_bed():
    return infobox("Book bed", img_media(T + "book_bed.png", "The book bed: a giant open book with a page for a blanket and a red ribbon hanging off its foot"), [
        ("head", "Block"),
        ("Size", "2 blocks long, 7 pixels high"),
        ("Tool", "Any"),
        ("Stacks", "No"),
        ("Works in", "The Bookrooms"),
        ("Explodes in", "Every other dimension"),
        ("head", "Obtaining"),
        ("Crafted from", "3 books over 3 planks"),
        ("head", "Drops"),
        ("Broken", "Itself"),
        ("head", "Technical"),
        ("ID", code("bookrooms:book_bed")),
    ])


def ib_book_nest():
    return infobox("Book nest", img_media(T + "bookshelf.png", "A book nest: it looks just like a bookshelf"), [
        ("head", "Block"),
        ("Looks like", "A bookshelf"),
        ("Holds", f'Up to {D["nest_max"]} <a href="flying-book.html">flying books</a>'),
        ("Tool", "Axe"),
        ("Generates", f'1 in {D["nest_one_in"]} library bookshelves, with {D["nest_books"]} books'),
        ("head", "Drops"),
        ("Broken", drops_cell("blocks/book_nest")),
        ("head", "Technical"),
        ("ID", code("bookrooms:book_nest")),
    ])


def ib_library_chests():
    rs = rolls_of(main_pool)
    return infobox("Library chest", img_media("../shots/chest.webp", "A chest in a corner of the library, lit by a soul lantern", shot=True), [
        ("head", "Loot"),
        ("Where", "Corners and dead ends, all over the Bookrooms"),
        ("Draws", f"{rs[0]} to {rs[-1]} per chest"),
        ("Book staff", D["staff_chance"] + " of chests"),
        ("Book armour", D["armour_chance"] + " of chests"),
        ("Filled", "When first opened"),
        ("head", "Technical"),
        ("Loot table", code("bookrooms:chests/library")),
    ])


def ib_enchantment(e):
    x = ench(e)
    return infobox(name("bookrooms:" + e), img_media(T + "enchanted_book.png", "An enchanted book"), [
        ("head", "Enchantment"),
        ("Max level", roman(x["max_level"])),
        ("Goes on", esc(ench_applies(e))),
        ("Rarity", RARITY.get(x["weight"], str(x["weight"]))),
        ("Can't go with", ", ".join(ench_link(v) for v in ench_clashes(e)) or "None"),
        ("head", "Obtaining"),
        ("Found", "<br>".join(s for s, _ in ench_sources(e))),
        ("head", "Technical"),
        ("ID", code("bookrooms:" + e)),
    ])


def ib_enchantments():
    return infobox("Enchanted books", img_media(T + "enchanted_book.png", "An enchanted book"), [
        ("head", "The library's own"),
        *[(ench_link("bookrooms:" + e), "Max level " + roman(ench(e)["max_level"])) for e in ENCH],
    ])



# ---------- generation: zones and structures, from the layout package (world/layout/) ----------

def layout(name):
    return java("Layout", name)


def zones():
    """Each zone from the Zone enum: id, title, corridor width weights (1 to 4), loops, rooms, ceilings, lanterns."""
    text = java_text("Layout")
    found = []
    for m in re.finditer(r'(\w+)\("(\w+)", "([^"]+)", new int\[\] \{([^}]*)\}, ([0-9.]+), (\d+), (\d+), new int\[\] \{([^}]*)\}, ([0-9.]+), ([0-9.]+), ([0-9.]+)\)', text):
        found.append({"key": m[1], "id": m[2], "title": m[3], "widths": [int(x) for x in m[4].split(",")], "loops": float(m[5]),
                      "rooms": (int(m[6]), int(m[7])), "room_mix": [int(x) for x in m[8].split(",")],
                      "lower": float(m[9]), "oak": float(m[10]), "lantern": float(m[11])})
    weights = [int(x) for x in re.search(r"static final int\[\] WEIGHTS = \{([^}]*)\}", text)[1].split(",")]
    for z, w in zip(found, weights):
        z["share"] = w / sum(weights)
    if len(found) != 5 or not (root / f"data/bookrooms/worldgen/biome/{found[0]['id']}.json").exists():
        raise SystemExit("wiki.py: couldn't read the zones from Zone.java")
    return found


ZONES = zones()
ROOM_NAMES = ["plain rooms", "pillared halls", "rings round a solid core", "crosses", "L shapes"]
# The stair roll in Layout.stairs: 2 in 3 per gap, then of 10, 2 spirals, 7 corridor stairs, 1 stairwell.
if not all(t in java_text("Layout") for t in ("boolean present = r.nextInt(3) != 0;", "if (roll < 2) {", "if (roll < 9) {")):
    raise SystemExit("wiki.py: the stair odds changed in Layout.stairs: update the stairs page")
# A screenshot for a page: showcase/shots/<name>.webp if it's there, else a placeholder saying what to take.
SHOTS = {
    "room": "A Reading Room under a lantern", "stairwell": "Stairs up to the next level", "opening": "An opening, four floors deep",
    "enchanting": "An enchanting room, ringed with bookshelves", "window": "A wall low enough to climb", "lectern": "A lectern halfway down a corridor",
    "stone-floor": "A stone brick district, and a portal home", "chest": "A chest in a corner, by soul lantern light",
    "the-stacks": "The Stacks: ordinary corridors, a few rooms", "the-narrows": "The Narrows: a tight, dark 1-wide corridor",
    "the-halls": "The Halls: a wide pillared hall", "the-webs": "The Webs: cobwebs round a spawner, under a low oak ceiling",
    "spiral": "A spiral staircase tower, from inside", "corridor-stairs": "Corridor stairs carrying a wide corridor up",
    "gallery": "A gallery, looking down from a balcony", "rooms": "A ring room round its solid core",
    "portal": "A lit portal in the overworld", "spawner": "A cave spider spawner in The Webs",
}


def shot(name, big=False):
    """A screenshot, or a placeholder naming the file to save."""
    caption = SHOTS[name]
    if (site / "shots" / (name + ".webp")).exists():
        return f'<img class="shot" src="../shots/{name}.webp" alt="{esc(caption)}">'
    return (f'<div class="placeholder" role="img" aria-label="Screenshot to come: {esc(caption)}"><span>Screenshot to come</span>'
            f'<small>{esc(caption)}</small><code>shots/{name}.webp</code></div>')


def shot_media(name):
    return f'<div class="ib-media wide">{shot(name)}</div>'


def c_figure(name):
    return f'<figure class="fig">{shot(name)}<figcaption>{esc(SHOTS[name])}</figcaption></figure>'


def zone_by(zid):
    return next(z for z in ZONES if z["id"] == zid)


def widths_text(z):
    ws = [i + 1 for i, w in enumerate(z["widths"]) if w]
    top = max(range(4), key=lambda i: z["widths"][i]) + 1
    return f"{ws[0]} to {ws[-1]}, mostly {top}"


def rooms_text(z):
    lo, hi = z["rooms"]
    return "Few or none" if hi <= 1 else f"{lo} to {hi} per region"


def c_zones(_):
    rows = []
    for z in ZONES:
        slug = z["id"].replace("_", "-")
        share = "Overlay" if z["key"] == "WEBS" else pct(z["share"])
        lo, hi = z["rooms"]
        rows.append(f'<tr><td><a href="{slug}.html">{esc(z["title"])}</a></td><td class=n>{share}</td><td>{widths_text(z)}</td>'
                    f'<td class=n>{lo} to {hi}</td><td class=n>{pct(z["lantern"])}</td></tr>')
    return table(["Zone", "Share", "Corridor width", "Rooms a region", "Lanterns"], rows)


def c_room_mix(zid):
    z = zone_by(zid)
    total = sum(z["room_mix"])
    return "<ul>" + "".join(f"<li>{pct(w / total)} {n}</li>" for w, n in zip(z["room_mix"], ROOM_NAMES) if w) + "</ul>"


def ib_zone(zid):
    z = zone_by(zid)
    slug = z["id"].replace("_", "-")
    return infobox(z["title"], shot_media(slug if slug != "the-reading-rooms" else "room"), [
        ("head", "Zone"),
        ("Share", "Laid over the other zones in lumps, through 1 to 5 levels" if z["key"] == "WEBS" else f'{pct(z["share"])} of the library\'s zones'),
        ("Corridors", widths_text(z)),
        ("Rooms", rooms_text(z)),
        ("Lanterns", f'In {pct(z["lantern"])} of 8 × 8 squares'),
        ("Low ceilings", f'{pct(z["lower"])} of corridor patches'),
        ("head", "Technical"),
        ("Biome", code("bookrooms:" + z["id"])),
    ])


def ib_dimension():
    return infobox("The Bookrooms", shot_media("room"), [
        ("head", "Dimension"),
        ("Levels", f'{layout("LEVELS")}, 6 blocks each'),
        ("Height", f'{layout("HEIGHT")} blocks, bedrock above and below'),
        ("Reached by", '<a href="portal.html">Bookrooms portal</a>'),
        ("Light", "None but lanterns"),
        ("Zones", ", ".join(f'<a href="{z["id"].replace("_", "-")}.html">{esc(z["title"])}</a>' for z in ZONES)),
        ("head", "Technical"),
        ("Dimension", code("bookrooms:bookrooms")),
    ])


def ib_struct(title, shot_name, rows, find=None):
    rows = [("head", "Structure"), *rows]
    if find:
        rows += [("head", "Finding it"), ("Command", code(f"/bookrooms find {find}")), ("Who", "Operators")]
    return infobox(title, shot_media(shot_name), rows)

# ---------- the pages ----------

# ---------- the book staff's screen, drawn as client/BooksScreen draws it, with made-up books ----------

STAFF_BOOKS = [  # name, ribbon, armour, enchantments, health, most, state, mode, stance, where, coordinates
    ("Dewey", "#3ab3da", "diamond", "Thick Pages IV, Sharpness V +1", 9, 12, "flying", "follow", "attack", "3 blocks above", "396, 71, -160"),
    ("Flying Book", "#b02e26", None, None, 4, 4, "in_nest", "stay", "neutral", "14 blocks NE", "406, 68, -170"),
    ("Index", "#80c71f", "golden", "Fresh Ink II", 3, 4, "out_of_reach", "stay", "passive", "371 blocks SW", "101, 64, 63"),
]
STAFF_COLOURS = {"follow": "#e4a23c", "stay": "#8ab4f0", "attack": "#f08070", "neutral": "#c8c8c8", "passive": "#8fc77c"}


def staff_word(kind, key):
    return f'<span style="color:{STAFF_COLOURS[key]}">{esc(lang[f"bookrooms.book_{kind}.{key}"])}</span>'


def c_staff_screen(_):
    """The screen, with numbered marks that its notes (c_staff_notes) explain."""
    def mark(n):
        return f'<a class="gui-n" href="#staff-{n}">{n}</a>'

    def picture(file, cls=""):
        return f'<img class="{cls}" src="{T}{file}.png" alt="">'

    def heart(health, i):
        return "heart" if health >= 2 * i + 2 else "heart_half" if health == 2 * i + 1 else "heart_empty"

    rows = []
    for i, (title, ribbon, armour, enchants, health, most, state, mode, stance, where, at) in enumerate(STAFF_BOOKS):
        first, far = i == 0, state == "out_of_reach"
        worn = f'<img src="img/{armour}_book_armor.png" alt="{armour} armour">' if armour else ""
        hearts = "".join(picture(heart(health, h)) for h in range(most // 2))
        rows.append(f'<div class="gui-row{" picked" if first else ""}{" far" if far else ""}">'
                    f'<i class="gui-ribbon" style="background:{ribbon}"></i>{picture("book", "gui-book")}<span class="gui-slot">{worn}</span>'
                    f'<div class="gui-l"><b>{esc(title)}</b>{mark(3) if first else ""}<br>'
                    f'<span class="{"ench" if enchants else "none"}">{esc(enchants or lang["bookrooms.books.no_ability"])}</span><br>'
                    f'<span class="gui-hearts">{hearts}</span> <span class="state">{esc(lang["bookrooms.books." + state])}</span>{mark(4) if first else mark(7) if far else ""}</div>'
                    f'<div class="gui-r">{mark(5) if first else ""}{staff_word("mode", mode)} <span class="none">·</span> {staff_word("stance", stance)}<br>'
                    f'{mark(6) if first else ""}{esc(where)}<br>{esc(at)}</div>'
                    + (f'<span class="at-pick">{mark(1)}</span><span class="at-slot">{mark(2)}</span>' if first else "") + "</div>")

    def button(icon, label, n=None):
        return f'<span class="gui-b"><img src="{icon}" alt="">{esc(label)}{mark(n) if n else ""}</span>'

    def order(icon, key, n=None):
        return button(f"{T}{icon}.png", lang["bookrooms." + key], n)

    foot = [[order("lead", "book_mode.follow", 9), order("bookshelf_item", "book_mode.stay")],
            [order("iron_sword", "book_stance.attack", 10), order("shield", "book_stance.neutral"), order("poppy", "book_stance.passive")],
            [order("paper", "books.heal", 11), button("img/flying_book.png", lang["bookrooms.books.drop"], 12),
             order("shears", "books.disown", 13), button(f"{T}oak_door.png", "Done")]]
    return ('<div class="gui-wrap"><div class="gui"><div class="gui-head">' + esc(lang["bookrooms.books.title"])
            + f'<br><span>{esc(lang["bookrooms.books.uses"] % "212")}{mark(8)}</span></div>'
            + f'<div class="gui-list">{"".join(rows)}</div>'
            + f'<div class="gui-foot"><p>{esc(lang["bookrooms.books.picked"] % "1")}</p>'
            + "".join(f'<div class="gui-bs">{"".join(b)}</div>' for b in foot) + "</div></div></div>")


def c_staff_notes(_):
    """One short note a mark, from tools/wiki/staff_notes.html: a line each, its name, a |, then what it says."""
    lines = [l.split("|", 1) for l in (root / "tools/wiki/staff_notes.html").read_text().strip().splitlines()]
    return '<div class="wrap"><table class="data notes"><tbody>' + "".join(
        f'<tr id="staff-{n}"><td><span class="gui-n">{n}</span></td><th>{title.strip()}</th><td>{text.strip()}</td></tr>'
        for n, (title, text) in enumerate(lines, 1)) + "</tbody></table></div>"


COMPONENTS.update({"staff_screen": c_staff_screen, "staff_notes": c_staff_notes, "zones": c_zones, "room_mix": c_room_mix, "figure": c_figure})
SHELF = T + "bookshelf.png"


PAGES = [
    {"slug": "index", "title": "Wiki home", "group": None, "icon": "../logo.svg"},
    {"slug": "bookrooms", "title": "The Bookrooms", "group": "Generation", "icon": "../logo.svg", "infobox": ib_dimension},
    *[{"slug": z["id"].replace("_", "-"), "title": z["title"], "group": "Generation", "icon": SHELF, "infobox": (lambda z=z: ib_zone(z["id"])),
       "source": "zone", "zone": z["id"]} for z in ZONES],
    {"slug": "portal", "title": "Bookrooms portal", "group": "Structures", "icon": T + "lantern.png", "infobox": lambda: ib_struct("Bookrooms portal", "stone-floor", [
        ("Frame", "Bookshelves, round a 1 to 3 wide, 2 to 3 high opening"), ("Lit with", "A lantern: plain, soul or copper"), ("Links", "Overworld and Bookrooms, 1:1"), ("Arrive on", "Level 3")])},
    {"slug": "stairs", "title": "Stairs", "group": "Structures", "icon": SHELF, "infobox": lambda: ib_struct("Stairs", "stairwell", [
        ("Where", "Between every two levels, 2 in 3 regions"), ("Kinds", "Corridor stairs 70%, spirals 20%, stairwells 10%")], "stairs")},
    {"slug": "big-openings", "title": "Big openings", "group": "Structures", "icon": SHELF, "infobox": lambda: ib_struct("Big opening", "opening", [
        ("Chance", f'1 in {layout("OPENING_ONE_IN")} regions'), ("Size", f'{layout("OPENING_MIN")} to {layout("OPENING_MAX")} blocks across'), ("Depth", "1 to 4 floors")], "opening")},
    {"slug": "galleries", "title": "Galleries", "group": "Structures", "icon": SHELF, "infobox": lambda: ib_struct("Gallery", "gallery", [
        ("Chance", f'1 in {layout("GALLERY_ONE_IN")} regions'), ("Size", f'{layout("GALLERY_MIN")} to {layout("GALLERY_MAX")} blocks across'), ("Height", "1 to 5 levels")], "gallery")},
    {"slug": "enchanting-rooms", "title": "Enchanting rooms", "group": "Structures", "icon": SHELF, "infobox": lambda: ib_struct("Enchanting room", "enchanting", [
        ("Chance", f'1 in {layout("LIBRARY_ONE_IN")} regions, per level'), ("Bookshelves", "28 in a ring, enough for level 30")], "enchanting")},
    {"slug": "rooms", "title": "Rooms", "group": "Structures", "icon": SHELF, "infobox": lambda: ib_struct("Rooms", "room", [
        ("Shapes", "Plain, pillared hall, ring, cross, L"), ("Per region", "0 to 6, by zone"), ("Corridors", "1 to 4 blocks wide")], "corridor")},
    {"slug": "furnishings", "title": "Furnishings", "group": "Structures", "icon": T + "lantern.png", "infobox": lambda: ib_struct("Furnishings", "lectern", [
        ("Lanterns", "Plain, soul and copper"), ("Lecterns", "Corners and dead ends"), ("Chiseled shelves", f'1 in {layout("CHISELED_ONE_IN")} wall columns'), ("Spawners", "The Webs only")], "spawner")},
    {"slug": "flying-book", "title": "Flying book", "group": "Mobs", "icon": "img/book_spawn_egg.png", "infobox": ib_flying_book},
    {"slug": "archivist", "title": "Archivist", "group": "Mobs", "icon": "img/archivist_spawn_egg.png", "infobox": ib_archivist},
    {"slug": "chainwarden", "title": "Chainwarden", "group": "Mobs", "icon": "img/chainwarden_spawn_egg.png", "infobox": ib_chainwarden},
    {"slug": "marionette", "title": "Marionette", "group": "Mobs", "icon": "img/marionette_spawn_egg.png", "infobox": ib_marionette},
    {"slug": "soulwick", "title": "Soulwick", "group": "Mobs", "icon": "img/soulwick_spawn_egg.png", "infobox": ib_soulwick},
    {"slug": "book-staff", "title": "Book staff", "group": "Items and blocks", "icon": "img/book_staff.png", "infobox": ib_book_staff},
    {"slug": "book-armour", "title": "Book armour", "group": "Items and blocks", "icon": "img/iron_book_armor.png", "infobox": ib_book_armour},
    {"slug": "book-bed", "title": "Book bed", "group": "Items and blocks", "icon": T + "book_bed.png", "infobox": ib_book_bed},
    {"slug": "book-nest", "title": "Book nest", "group": "Items and blocks", "icon": T + "bookshelf.png", "infobox": ib_book_nest},
    {"slug": "living-lanterns", "title": "Living lanterns", "group": "Items and blocks", "icon": T + "lantern.png", "infobox": ib_living_lanterns},
    {"slug": "enchantments", "title": "All enchantments", "group": "Enchantments", "icon": T + "enchanted_book.png", "infobox": ib_enchantments},
    {"slug": "flying-book-enchantments", "title": "For flying books", "group": "Enchantments", "icon": "img/flying_book.png"},
    *[{"slug": e, "title": name("bookrooms:" + e), "group": "Enchantments", "icon": T + "enchanted_book.png",
       "infobox": (lambda e=e: ib_enchantment(e)), "source": "enchantment", "ench": e} for e in ENCH],
    {"slug": "library-chests", "title": "Library chests", "group": "Loot", "icon": T + "book.png", "infobox": ib_library_chests},
]


def groups():
    seen = []
    for p in PAGES:
        if not seen or seen[-1][0] != p["group"]:
            seen.append((p["group"], []))
        seen[-1][1].append(p)
    return seen


D = {
    "staff_chance": pct(pool_chance(chest["pools"][1])),
    "armour_chance": pct(chance_in_chest(armour_pool, 1 - armour_pool["entries"][0]["weight"] / sum(e["weight"] for e in armour_pool["entries"]))),
    "armour_draws": f"{rolls_of(armour_pool)[0]} to {rolls_of(armour_pool)[-1]}",
    "staff_uses": num(java("Content", "durability")),
    "book_health": java("BookEntity", "MAX_HEALTH"),
    "book_damage": java("BookEntity", "ATTACK_DAMAGE"),
    "book_xp": java("BookEntity", "xpReward"),
    "archivist_health": java("ArchivistEntity", "MAX_HEALTH"),
    "lantern_one_in": num(java("Layout", "LIVING_LANTERN_ONE_IN")),
    "lantern_rest": seconds(java("Lanterns", "REST_TICKS")),
    "cw_health": java("ChainwardenEntity", "MAX_HEALTH"),
    "cw_damage": java("ChainwardenEntity", "ATTACK_DAMAGE"),
    "cw_pull": java("ChainwardenEntity", "PULL_DAMAGE"),
    "cw_pull_min": num(java("ChainwardenEntity", "PULL_MIN")),
    "cw_follow": num(java("ChainwardenEntity", "FOLLOW_RANGE")),
    "cw_xp": num(java("ChainwardenEntity", "xpReward")),
    "cw_shield": num(java("ChainwardenEntity", "SHIELD_DISABLE")),
    "cw_slam_wait": seconds(java("ChainwardenEntity", "SLAM_WAIT")),
    "cw_pull_wait": seconds(java("ChainwardenEntity", "PULL_WAIT")),
    "cw_pull_wait_max": seconds(java("ChainwardenEntity", "PULL_WAIT") * 1.5),
    "cw_drag_limit": seconds(java("ChainwardenEntity", "DRAG_LIMIT")),
    "cw_idle": seconds(java("ChainwardenEntity", "IDLE_TICKS")),
    "cw_settle": seconds(java("ChainwardenEntity", "SETTLE_AFTER")),
    "cw_ceiling": num(java("ChainwardenEntity", "CEILING_REACH")),
    "cw_width": num(java("ChainwardenEntity", "WIDTH")),
    "cw_height": num(java("ChainwardenEntity", "HEIGHT")),
    "mar_health": java("MarionetteEntity", "MAX_HEALTH"),
    "mar_damage": java("MarionetteEntity", "ATTACK_DAMAGE"),
    "mar_rise": num(java("MarionetteEntity", "HOIST_MAX_RISE")),
    "mar_throw": num(java("MarionetteEntity", "THROW_FALL")),
    "mar_xp": num(java("MarionetteEntity", "xpReward")),
    "mar_hoist_wait": seconds(java("MarionetteEntity", "HOIST_WAIT")),
    "mar_hoist_wait_max": seconds(java("MarionetteEntity", "HOIST_WAIT") * 2),
    "mar_hoist_first": seconds(java("MarionetteEntity", "HOIST_WAIT") / 2),
    "mar_min_drop": num(java("MarionetteEntity", "MIN_DROP")),
    "mar_max_drop": num(java("MarionetteEntity", "MAX_DROP")),
    "mar_idle": seconds(java("MarionetteEntity", "IDLE_TICKS")),
    "mar_give_up": seconds(java("MarionetteEntity", "GIVE_UP_AFTER")),
    "mar_forget": seconds(java("MarionetteEntity", "FORGET_TICKS")),
    "lantern_standing": num(java("Lanterns", "STANDING_RANGE")),
    "sw_health": java("SoulwickEntity", "MAX_HEALTH"),
    "sw_damage": java("SoulwickEntity", "ATTACK_DAMAGE"),
    "sw_chill": seconds(java("SoulwickEntity", "CHILL_TICKS")),
    "sw_slash_wait": seconds(java("SoulwickEntity", "SLASH_WAIT")),
    "sw_follow": num(java("SoulwickEntity", "FOLLOW")),
    "sw_seek_height": num(java("SoulwickEntity", "SEEK_HEIGHT")),
    "sw_visible": num(java("SoulwickEntity", "VISIBLE_RANGE")),
    "sw_clear": num(java("SoulwickEntity", "VISIBLE_RANGE") - java("SoulwickEntity", "FADE_FROM")),
    "sw_roam": seconds(java("SoulwickEntity", "ROAM_TICKS")),
    "sw_roam_max": seconds(java("SoulwickEntity", "ROAM_TICKS") * 2),
    "sw_idle": seconds(java("SoulwickEntity", "IDLE_TICKS")),
    "sw_settle": seconds(java("SoulwickEntity", "SETTLE_AFTER")),
    "sw_ceiling": num(java("SoulwickEntity", "CEILING_REACH")),
    "sw_flicker_range": num(java("SoulwickEntity", "FLICKER_RANGE")),
    "sw_xp": num(java("SoulwickEntity", "xpReward")),
    "sw_one_in": num(java("Layout", "SOULWICK_ONE_IN")),
    "sw_wander_every": num(round(java("SoulLivingLanternBlock", "WANDER_ONE_IN") * 10 / 20 / 60)),
    "archivist_damage": java("ArchivistEntity", "ATTACK_DAMAGE"),
    "archivist_xp": java("ArchivistEntity", "xpReward"),
    "archivist_follow": num(java("ArchivistEntity", "FOLLOW_RANGE")),
    "archivist_chance": "1 in " + num(round(1 / java("Archivists", "CHANCE"))),
    "archivist_cap": num(java("Archivists", "ARCHIVIST_CAP")),
    "archivist_cap_range": num(java("Archivists", "CAP_RANGE")),
    "call_book_cap": num(java("Nests", "BOOK_CAP")),
    "nest_max": num(java("BookNestBlockEntity", "MAX")),
    "nest_books": "3 to 6",
    "nest_one_in": num(java("MazeChunkGenerator", "NEST_ONE_IN")),
    "nest_cap": num(java("BookNestBlockEntity", "CAP")),
    "alarm_range": num(java("Nests", "ALARM_RANGE")),
    "call_range": num(java("Nests", "CALL_RANGE")),
    "give_up_range": num(java("BookEntity", "GIVE_UP_RANGE")),
    "roam_range": num(java("BookEntity", "ROAM_RANGE")),
    "guard_range": num(java("BookEntity", "GUARD_RANGE")),
    "teleport_range": num(java("BookEntity", "TELEPORT_RANGE")),
    "travel_range": num(java("BookEntity", "TRAVEL_RANGE")),
    "follow_fight_range": num(java("BookEntity", "FOLLOW_FIGHT_RANGE")),
    "book_cap": num(java("BookEntity", "MAX_PER_PLAYER")),
    "reveal_range": num(java("BookStaffItem", "REVEAL_RANGE")),
    "height": num(java("Layout", "HEIGHT")), "region": num(java("Layout", "REGION")), "stone_one_in": num(java("Layout", "STONE_FLOOR_ONE_IN")),
    "opening_one_in": num(java("Layout", "OPENING_ONE_IN")), "opening_min": num(java("Layout", "OPENING_MIN")), "opening_max": num(java("Layout", "OPENING_MAX")),
    "gallery_one_in": num(java("Layout", "GALLERY_ONE_IN")), "gallery_min": num(java("Layout", "GALLERY_MIN")), "gallery_max": num(java("Layout", "GALLERY_MAX")),
    "library_one_in": num(java("Layout", "LIBRARY_ONE_IN")), "corner_one_in": num(java("Layout", "CORNER_ONE_IN")), "chiseled_one_in": num(java("Layout", "CHISELED_ONE_IN")),
}
# The nest's book count is 3 + nextInt(4) in the generator: stop if that changes, so the wiki can't drift.
if "nest.fill(3 + r.nextInt(4))" not in java_text("MazeChunkGenerator"):
    raise SystemExit("wiki.py: the nest's book count changed in MazeChunkGenerator: update nest_books")

GITHUB_SVG = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M8 0C3.58 0 0 3.58 0 8c0 3.54 2.29 6.53 5.47 7.59.4.07.55-.17.55-.38 0-.19-.01-.82-.01-1.49-2.01.37-2.53-.49-2.69-.94-.09-.23-.48-.94-.82-1.13-.28-.15-.68-.52-.01-.53.63-.01 1.08.58 1.23.82.72 1.21 1.87.87 2.33.66.07-.52.28-.87.51-1.07-1.78-.2-3.64-.89-3.64-3.95 0-.87.31-1.59.82-2.15-.08-.2-.36-1.02.08-2.12 0 0 .67-.21 2.2.82.64-.18 1.32-.27 2-.27.68 0 1.36.09 2 .27 1.53-1.04 2.2-.82 2.2-.82.44 1.1.16 1.92.08 2.12.51.56.82 1.27.82 2.15 0 3.07-1.87 3.75-3.65 3.95.29.25.54.73.54 1.48 0 1.07-.01 1.93-.01 2.2 0 .21.15.46.55.38A8.013 8.013 0 0016 8c0-4.42-3.58-8-8-8z"/></svg>'
WIKI_SVG = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M1 2h5a2 2 0 0 1 2 2v10a1.5 1.5 0 0 0-1.5-1.5H1zm14 0h-5a2 2 0 0 0-2 2v10a1.5 1.5 0 0 1 1.5-1.5H15z"/></svg>'

MENU_SVG = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M1 3h14v2H1zm0 4h14v2H1zm0 4h14v2H1z"/></svg>'
CLOSE_SVG = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M3.4 2 8 6.6 12.6 2 14 3.4 9.4 8l4.6 4.6-1.4 1.4L8 9.4 3.4 14 2 12.6 6.6 8 2 3.4z"/></svg>'
# The page list is a popover on small screens, which the browser opens and closes by itself (button, tap outside, Escape).
# This adds: open at the current page, and close on following a link within the page or on growing to the desktop layout.
DRAWER_JS = """<script>
{const side=document.getElementById('pages'),close=()=>side.matches(':popover-open')&&side.hidePopover();
side.addEventListener('toggle',e=>{if(e.newState==='open')side.querySelector('[aria-current]')?.scrollIntoView({block:'center',behavior:'instant'})});
side.addEventListener('click',e=>{if(e.target.closest('a'))close()});
matchMedia('(max-width:1100px)').addEventListener('change',close)}
</script>"""


def site_header(up, wiki):
    """The top bar of every page. up: the way back to the site's root ('' or '../')."""
    return (f'<header class="site-top"><div class="in">'
            + (f'<button class="menu" type="button" popovertarget="pages" aria-label="Wiki pages">{MENU_SVG}</button>' if wiki else "") +
            f'<a class="brand" href="{up}index.html"><img src="{up}logo.svg" alt="">Bookrooms</a>'
            f'<nav class="site-nav" aria-label="Site">'
            f'<a href="{up}wiki/index.html"{" aria-current=page" if wiki else ""} aria-label="Wiki">{WIKI_SVG}Wiki</a>'
            f'<a href="{GITHUB_URL}" aria-label="GitHub">{GITHUB_SVG}GitHub</a></nav></div></header>')


def site_footer(up):
    return (f'<footer class="site-foot"><div class="in">Bookrooms by ChickenSplash · <a href="{up}wiki/index.html">Wiki</a> · '
            f'<a href="{GITHUB_URL}">Source</a> · GPL-3.0-or-later · Not affiliated with Mojang or Microsoft. '
            "Block, item and effect pictures are Mojang's textures; the mobs, the staff and the portal swirl are the mod's own. "
            "Screenshots taken with shaders.</div></footer>")


def fill(text, context):
    def sub(m):
        key, arg = m[1], m[2]
        if arg is not None:
            return COMPONENTS[key](context.get(arg, arg))
        v = context.get(key, D.get(key))
        if v is None:
            raise SystemExit(f"wiki.py: no value for {{{{{key}}}}}")
        return num(v) if isinstance(v, (int, float)) else v
    return re.sub(r"\{\{(\w+)(?::([\w/.-]+))?\}\}", sub, text)


def page(p):
    context = {}
    if "ench" in p:
        e = p["ench"]
        blurb = src / "enchantments" / (e + ".html")
        context = {"ench": e, "ench_name": name("bookrooms:" + e), "blurb": fill(blurb.read_text().strip(), {}) if blurb.exists() else ""}
    if "zone" in p:
        blurb = src / "zones" / (p["zone"] + ".html")
        z = zone_by(p["zone"])
        lo, hi = z["rooms"]
        context = {"zone": p["zone"], "blurb": fill(blurb.read_text().strip(), {}),
                   "zone_rooms": f"{lo} to {hi} rooms in each region, of these shapes:" if hi > 1 else "Hardly any rooms: at most one a region, of these shapes:"}
    source = p.get("source", p["slug"])
    body = fill((src / "pages" / (source + ".html")).read_text(), context)

    # Every section heading gets an id, for the page list's "on this page" links.
    toc = []

    def anchor(m):
        hid = slugify(m[1])
        toc.append((hid, re.sub(r"<[^>]+>", "", m[1])))
        return f'<h2 id="{hid}">{m[1]}</h2>'
    body = re.sub(r"<h2>(.*?)</h2>", anchor, body)

    side = []
    for group, pages in groups():
        if group:
            side.append(f"<h4>{group}</h4>")
        for q in pages:
            here = q is p
            side.append(f'<a href="{q["slug"]}.html"{" aria-current=page" if here else ""}><img src="{q["icon"]}" alt="">{esc("Home" if q["slug"] == "index" else q["title"])}</a>')
            if here and toc:
                side.append('<div class="toc">' + "".join(f'<a href="#{i}">{esc(t)}</a>' for i, t in toc) + "</div>")
    home = p["slug"] == "index"
    crumbs = "" if home else f'<div class="crumbs"><a href="index.html">Wiki</a> › {esc(p["group"])}</div>'
    title = "Bookrooms wiki" if home else f'{p["title"]} · Bookrooms wiki'
    about = "its mobs, items, enchantments and loot" if home else p["title"].lower()
    box = p["infobox"]() if "infobox" in p else ""
    viewer = '<script src="../models.js"></script>\n<script src="../mobs.js"></script>\n' if "data-mob" in box else ""
    return f"""<!doctype html>
<html lang="en-GB">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<title>{esc(title)}</title>
<meta name="description" content="The Bookrooms mod for Minecraft: {esc(about)}.">
<meta name="color-scheme" content="dark">
<link rel="icon" type="image/svg+xml" href="../logo.svg">
<link rel="icon" type="image/png" href="../favicon.png">
<link rel="stylesheet" href="../site.css">
<link rel="stylesheet" href="wiki.css">
</head>
<body>
<!-- Made by tools/wiki.py from tools/wiki/pages/{source}.html and the mod's files: don't edit. -->
{site_header("../", True)}
<div class="wiki{" has-box" if box else ""}">
<nav class="side" id="pages" popover aria-label="Wiki pages"><div class="side-top">Wiki pages<button type="button" popovertarget="pages" popovertargetaction="hide" aria-label="Close">{CLOSE_SVG}</button></div>{"".join(side)}</nav>
<div class="title">{crumbs}<h1>{esc("Bookrooms wiki" if home else p["title"])}</h1></div>
<article>
{body}
</article>
{box}
</div>
{site_footer("../")}
{DRAWER_JS}
{viewer}</body>
</html>
"""


def splice(text, marker, content):
    a, b = f"<!-- {marker}: written by tools/wiki.py -->", f"<!-- /{marker} -->"
    i, j = text.index(a) + len(a), text.index(b)
    return text[:i] + "\n" + content + "\n" + text[j:]


@functools.cache
def file_code(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()[:8]


def versioned(text, folder):
    """Adds ?v=<code from the file's contents> to every picture, stylesheet and script a page in folder loads. The web
    server lets browsers keep those addresses for a year without asking again; a changed file gets a new one."""
    def sub(m):
        return f'{m[1]}="{m[2]}?v={file_code((folder / m[2]).resolve())}"'
    return re.sub(r'\b(src|href)="([\w./-]+\.(?:png|webp|svg|css|js))(?:\?v=\w+)?"', sub, text)


(out / "img").mkdir(parents=True, exist_ok=True)
for item in ("book_staff", "book_spawn_egg", "archivist_spawn_egg", "chainwarden_spawn_egg", "marionette_spawn_egg", "soulwick_spawn_egg",
             *(k[0] + "_book_armor" for k in armour_kinds())):
    shutil.copy(root / f"assets/bookrooms/textures/item/{item}.png", out / f"img/{item}.png")
# The flying book is the game's own book with a ribbon on top, as in its item model.
ribboned = Image.open(root / "showcase/textures/book.png").convert("RGBA")
ribboned.alpha_composite(Image.open(root / "assets/bookrooms/textures/item/flying_book_ribbon_red.png"))
ribboned.save(out / "img/flying_book.png")
written = set()
for p in PAGES:
    (out / (p["slug"] + ".html")).write_text(versioned(page(p), out))
    written.add(p["slug"] + ".html")
for old in out.glob("*.html"):
    if old.name not in written:
        old.unlink()
main = site / "index.html"
main.write_text(versioned(splice(splice(main.read_text(), "site-header", site_header("", False)), "site-footer", site_footer("")), site))
print("Wrote", out, "and the main page's header, footer and file codes")
