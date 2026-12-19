#!/usr/bin/env python3
"""The Marionette's model, its four textures and the data for its design page.

Writes:
  assets/bookrooms/entity_models/marionette.json           the boxes (see client/ModelFile)
  assets/bookrooms/textures/entity/marionette.png          copper
  assets/bookrooms/textures/entity/marionette_exposed.png, _weathered.png, _oxidized.png
  design/marionette.html                                    its data block only: the same model and textures, and the
                                                            game's own copper lantern and chain textures

The puppet is made of the copper its lantern is made of, so each texture takes its colours from the game's
copper block, lantern and chain textures at that stage of weathering (the palettes below were read off them;
the pixels here are all painted by this script). The lantern itself and the chain it hangs by are not in
these textures: the game draws its own copper lantern and copper chain block models in their place
(client/MarionetteRenderer), so the lantern a Marionette unfolds from is the very one that hung there.

Each box gets the game's usual cube layout at its texOffs: top and bottom side by side above a strip of
side, front, side, back. Run: python3 tools/marionette.py
The design page's data needs the game's textures, read from Prism Launcher's client jar; without the jar
that page is left as it is and everything else is still written.
"""
import base64
import io
import json
import random
import zipfile
from pathlib import Path
from PIL import Image

root = Path(__file__).resolve().parent.parent
SIZE = (64, 64)

# ---------------------------------------------------------------------------------------------
# The model, in the game's terms: pixels, y down, feet at 24, front towards -z, +x its left.
# It hangs: "rig" is the point on the ceiling the chain runs from (the renderer moves it to the
# ceiling's height), "lamp" the bottom centre of the lantern's block (the renderer lowers it by
# the chain paid out), and the puppet hangs under the lamp from a rod. With no chain out the
# lantern's block is the one right under the ceiling and the puppet's feet are a pixel off a
# floor 3 blocks below it.
# ---------------------------------------------------------------------------------------------
UV = {
    "head": (0, 0), "shoulders": (0, 12), "chest": (0, 18), "pelvis": (0, 25), "waist": (18, 18), "collar": (18, 22),
    "jaw": (18, 25), "bar_x": (0, 30), "bar_z": (28, 0), "bar_front": (28, 7), "rod": (28, 9), "string": (32, 9),
    "arm": (36, 9), "shoulder": (44, 9), "fore": (36, 18), "elbow": (44, 15), "hand": (44, 20),
    "thigh": (0, 32), "knee": (8, 32), "shin": (20, 32), "foot": (28, 32),
}
BOXES = {}  # name -> (w, h, d), filled in as the model is written, for the painter


def box(name, x, y, z, w, h, d):
    BOXES[name] = (w, h, d)
    return {"uv": list(UV[name]), "from": [x, y, z], "size": [w, h, d]}


def part(name, pivot, boxes=(), children=()):
    return {"name": name, "pivot": list(pivot), "boxes": list(boxes), "children": list(children)}


def arm(side):
    s = 1 if side == "l" else -1
    return part("arm_" + side, (6 * s, 2, 0), [box("shoulder", -1.5, -1.5, -1.5, 3, 3, 3), box("arm", -1, -1, -1, 2, 7, 2)], [
        part("fore_" + side, (0, 6, 0), [box("elbow", -1.5, -1, -1.5, 3, 2, 3), box("fore", -1, 0, -1, 2, 6, 2), box("hand", -1.5, 6, -1.5, 3, 2, 3)]),
    ])


def leg(side):
    s = 1 if side == "l" else -1
    return part("leg_" + side, (2 * s, 10, 0), [box("thigh", -1, 0, -1, 2, 7, 2)], [
        part("shin_" + side, (0, 7, 0), [box("knee", -1.5, -1, -1.5, 3, 2, 3), box("shin", -1, 0, -1, 2, 5, 2)], [
            part("foot_" + side, (0, 5, 0), [box("foot", -1, 0, -3, 2, 1, 4)]),
        ]),
    ])


def string(name, x, z):
    return part(name, (x, -0.5, z), [box("string", -0.5, 0, -0.5, 1, 16, 1)])


model = {
    "texture": "marionette",
    "size": list(SIZE),
    "parts": [part("all", (0, 24, 0), [], [
        part("rig", (0, -48, 0), [], [
            part("lamp", (0, 16, 0), [], [
                # The control cross the strings run from: in the pixel between the lantern's underside and its block's.
                part("cross", (0, 0, 0), [box("bar_x", -6.5, -1, -0.5, 13, 1, 1), box("bar_z", -0.5, -1, -5.5, 1, 1, 6), box("bar_front", -5, -1, -5.5, 10, 1, 1)]),
                string("string_arm_l", 6, 0), string("string_arm_r", -6, 0), string("string_leg_l", 4.5, -5), string("string_leg_r", -4.5, -5),
                part("neck", (0, 0, 0), [box("rod", -0.5, 0, -0.5, 1, 2, 1)], [
                    part("head", (0, 5, 0), [box("head", -3, -3, -3, 6, 6, 6)], [
                        part("jaw", (0, 1, -2.5), [box("jaw", -2, 0, -1, 4, 2, 2)]),
                    ]),
                    part("torso", (0, 8, 0), [box("collar", -1, 0, -1, 2, 1, 2), box("shoulders", -5, 1, -2, 10, 2, 4), box("chest", -3, 3, -1.5, 6, 4, 3),
                                              box("waist", -1.5, 7, -1, 3, 2, 2), box("pelvis", -3, 9, -1.5, 6, 2, 3)],
                         [arm("l"), arm("r"), leg("l"), leg("r")]),
                ]),
            ]),
        ]),
    ])],
}


def dump(node, depth):
    """The model as the other model files are written: a box a line."""
    pad = "  " * depth
    if isinstance(node, dict) and "uv" in node:
        return "{ " + ", ".join(f'"{k}": {json.dumps(v)}' for k, v in node.items()) + " }"
    if isinstance(node, dict):
        return "{\n" + ",\n".join(f'{pad}  "{k}": {dump(v, depth + 1)}' for k, v in node.items()) + f"\n{pad}}}"
    if isinstance(node, list) and node and isinstance(node[0], dict):
        return "[\n" + ",\n".join(f"{pad}  {dump(v, depth + 1)}" for v in node) + f"\n{pad}]"
    return json.dumps(node)


# ---------------------------------------------------------------------------------------------
# The textures. Everything is painted once as tones (0 darkest to 8 lightest, or one of the
# specials below), then coloured four times over, each stage with its own ramp and its own
# patina speckled in, so the four are the same puppet at four ages.
# ---------------------------------------------------------------------------------------------
DEEP, GLOW, GLINT = -1, -2, -3   # a hole into the dark inside; the lantern's green light; its brightest point
STAGES = {
    # name: (ramp of 9 from the game's textures at that stage, patina colours, how much of it, how it sits: -1 darker spots, 0 any, 1 lighter)
    "marionette": (["#84412b", "#904931", "#9a5038", "#a75a40", "#b26247", "#c26b4c", "#c87456", "#d67b5b", "#e3826c"], [], 0.05, -1),
    "marionette_exposed": (["#665849", "#786a56", "#796454", "#8f705b", "#947661", "#a87762", "#b17c6c", "#ba8277", "#ce8d83"],
                           ["#7f7257", "#988c69", "#7a9869"], 0.2, 0),
    "marionette_weathered": (["#3e5e54", "#497164", "#557f63", "#6c8251", "#6c975c", "#64a077", "#66a977", "#70b088", "#7ab799"],
                             ["#6a7147", "#748d57", "#8d8770"], 0.17, 0),
    "marionette_oxidized": (["#3b6655", "#39725b", "#3e816b", "#458b78", "#4c9484", "#53a178", "#4fab90", "#59b292", "#6ec59f"], [], 0.07, 1),
}
LIGHT = {GLOW: "#99eb99", GLINT: "#dcf8dc"}

tones = {}  # (x, y) -> tone


def put(x, y, tone):
    tones[(x, y)] = tone if tone < 0 else max(0, min(8, tone))


def rgb(hex_):
    n = int(hex_[1:], 16)
    return (n >> 16, n >> 8 & 255, n & 255)


def plate(x0, y0, w, h, tone, bevel=True):
    """A sheet of copper: a lighter top edge, a darker bottom edge and right side, as the game's copper has."""
    for y in range(h):
        for x in range(w):
            t = tone
            if bevel and h > 2 and y == 0:
                t += 1
            if bevel and h > 1 and y == h - 1:
                t -= 1
            if bevel and w > 2 and x == w - 1:
                t -= 1
            put(x0 + x, y0 + y, t)


def rivet(x, y, tone=2):
    put(x, y, tone)


# What each kind of face is painted with; (x0, y0, w, h) is the face's place on the texture.
def face_front(x0, y0, w, h):
    """The mask: a brow, two eye holes with the lantern's light in them, and the dark of the mouth behind the jaw."""
    plate(x0, y0, w, h, 5)
    for x in (1, 4):
        put(x0 + x, y0 + 1, DEEP)
        put(x0 + x, y0 + 2, GLOW)
    put(x0 + 1, y0 + 2, GLINT)
    put(x0 + 4, y0 + 2, GLINT)
    for x in (0, 2, 3, 5):          # the shadow under the brow
        put(x0 + x, y0 + 1, 4)
    put(x0 + 2, y0 + 3, 6)          # the bridge of the nose
    put(x0 + 3, y0 + 3, 6)
    for x in range(1, 5):           # the mouth, covered by the jaw until it drops
        put(x0 + x, y0 + 4, DEEP)
        put(x0 + x, y0 + 5, DEEP)
    put(x0, y0 + 4, 3)
    put(x0 + 5, y0 + 4, 3)


def face_side(x0, y0, w, h):
    plate(x0, y0, w, h, 4)
    cx, cy = x0 + w // 2 - 1, y0 + h // 2 - 1
    for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):   # the bolt its jaw hangs from
        put(cx + dx, cy + dy, 2)
    put(cx, cy, 6)


def face_back(x0, y0, w, h):
    plate(x0, y0, w, h, 4)
    for y in range(1, h - 1):       # a seam down the back of the head
        put(x0 + w // 2, y0 + y, 3)
    rivet(x0 + 1, y0 + 1)
    rivet(x0 + w - 2, y0 + 1)


def face_top(x0, y0, w, h):
    plate(x0, y0, w, h, 6, bevel=False)
    for x in range(w):
        put(x0 + x, y0 + h - 1, 5)
    for dx in (0, 1):               # the socket the rod goes into
        for dy in (0, 1):
            put(x0 + w // 2 - 1 + dx, y0 + h // 2 - 1 + dy, 1)


def under(x0, y0, w, h):
    plate(x0, y0, w, h, 2, bevel=False)


def jaw_front(x0, y0, w, h):
    plate(x0, y0, w, h, 6, bevel=False)
    for x in range(w):
        put(x0 + x, y0 + h - 1, 4)
    rivet(x0, y0, 3)
    rivet(x0 + w - 1, y0, 3)


def sheet(tone):
    return lambda x0, y0, w, h: plate(x0, y0, w, h, tone)


def bar(x0, y0, w, h):
    plate(x0, y0, w, h, 4, bevel=False)
    if w > 3:                        # a knob at each end, where a string is tied
        put(x0, y0, 6)
        put(x0 + w - 1, y0, 6)


def shoulders_front(x0, y0, w, h):
    plate(x0, y0, w, h, 5, bevel=False)
    for x in range(w):
        put(x0 + x, y0, 6)
        put(x0 + x, y0 + h - 1, 4)
    rivet(x0 + 1, y0 + 1)
    rivet(x0 + w - 2, y0 + 1)


def chest_front(x0, y0, w, h):
    plate(x0, y0, w, h, 5)
    for y in (1, 2):                 # two slots, as a lantern's vents
        for x in range(1, w - 1):
            put(x0 + x, y0 + y, DEEP if x in (1, 2, 3, 4) and y == 1 else 3)
    put(x0 + 2, y0 + 1, GLOW)        # a little of the light shows through
    put(x0 + 3, y0 + 1, GLOW)


def pelvis_front(x0, y0, w, h):
    plate(x0, y0, w, h, 4, bevel=False)
    for x in range(w):
        put(x0 + x, y0, 5)
    rivet(x0 + 1, y0 + 1)
    rivet(x0 + w - 2, y0 + 1)


def limb(tone):
    """A rod of a limb, 2 wide: lit on one side, a band near each end."""
    def paint(x0, y0, w, h):
        for y in range(h):
            for x in range(w):
                put(x0 + x, y0 + y, tone if x == 0 else tone - 1)
        if h > 4:
            for x in range(w):
                put(x0 + x, y0 + 1, tone - 2)
                put(x0 + x, y0 + h - 1, tone - 2)
    return paint


def knob(x0, y0, w, h):
    """A joint: a dark ball with a bolt head catching the light."""
    plate(x0, y0, w, h, 3, bevel=False)
    for x in range(w):
        put(x0 + x, y0 + h - 1, 2)
    if w >= 3:
        put(x0 + w // 2, y0 + (h - 1) // 2, 7)


def hand_front(x0, y0, w, h):
    plate(x0, y0, w, h, 5, bevel=False)
    for x in range(w):               # fingers: grooves along the bottom edge
        put(x0 + x, y0 + h - 1, 5 if x % 2 == 0 else 2)


def palm(x0, y0, w, h):
    plate(x0, y0, w, h, 4, bevel=False)
    for y in range(h):               # the fingers, seen end on
        put(x0 + 1, y0 + y, 3)


def foot_top(x0, y0, w, h):
    plate(x0, y0, w, h, 5, bevel=False)
    for x in range(w):
        put(x0 + x, y0, 7)           # the toe


def wire(x0, y0, w, h):
    for y in range(h):
        for x in range(w):
            put(x0 + x, y0 + y, 1 if (y // 2) % 2 == 0 else 3)


def rod(x0, y0, w, h):
    plate(x0, y0, w, h, 2, bevel=False)


def paint(name, front, back=None, side=None, top=None, bottom=None):
    (u, v), (w, h, d) = UV[name], BOXES[name]
    back, side, top = back or front, side or front, top or front
    top(u + d, v, w, d)
    (bottom or under)(u + d + w, v, w, d)
    side(u, v + d, d, h)
    front(u + d, v + d, w, h)
    side(u + d + w, v + d, d, h)
    back(u + 2 * d + w, v + d, w, h)


def paint_all():
    paint("head", face_front, back=face_back, side=face_side, top=face_top)
    paint("jaw", jaw_front, back=under, side=sheet(4), top=sheet(5))
    paint("collar", knob, bottom=knob)
    paint("shoulders", shoulders_front, back=sheet(4), side=knob, top=sheet(6))
    paint("chest", chest_front, back=sheet(4), side=sheet(4), top=sheet(5))
    paint("waist", knob, bottom=knob)
    paint("pelvis", pelvis_front, back=sheet(3), side=sheet(3), top=sheet(5))
    for name in ("bar_x", "bar_z", "bar_front"):
        paint(name, bar, bottom=bar)
    paint("rod", rod, bottom=rod)
    paint("string", wire, bottom=wire)
    paint("arm", limb(6), top=knob)
    paint("fore", limb(5), top=knob)
    paint("thigh", limb(5), top=knob)
    paint("shin", limb(4), top=knob)
    for name in ("shoulder", "elbow", "knee"):
        paint(name, knob, bottom=knob)
    paint("hand", hand_front, back=sheet(4), side=sheet(4), top=sheet(5), bottom=palm)
    paint("foot", sheet(4), top=foot_top, bottom=sheet(3))


def colour(stage):
    ramp, patina, amount, lean = STAGES[stage]
    ramp = [rgb(c) for c in ramp]
    deep = tuple(round(v * 0.42) for v in ramp[0])
    rng = random.Random(41)          # the same speckle on every stage
    img = Image.new("RGBA", SIZE, (0, 0, 0, 0))
    px = img.load()
    for (x, y), tone in sorted(tones.items()):
        roll, pick, jitter = rng.random(), rng.random(), rng.random()
        if tone == DEEP:
            px[x, y] = deep + (255,)
        elif tone in LIGHT:
            px[x, y] = rgb(LIGHT[tone]) + (255,)
        elif roll < amount:
            if patina:               # weathering: a fleck of the stage's other colour
                px[x, y] = rgb(patina[min(len(patina) - 1, int(pick * len(patina)))]) + (255,)
            else:                    # clean or fully turned: only a tone's difference
                px[x, y] = ramp[max(0, min(8, tone + (lean if lean else (1 if pick < 0.5 else -1))))] + (255,)
        else:
            px[x, y] = ramp[max(0, min(8, tone + (1 if jitter < 0.08 else -1 if jitter > 0.92 else 0)))] + (255,)
    return img


def data_url(png_bytes):
    return "data:image/png;base64," + base64.b64encode(png_bytes).decode()


def png(img):
    out = io.BytesIO()
    img.save(out, "PNG")
    return out.getvalue()


def main():
    out = root / "assets/bookrooms/entity_models/marionette.json"
    out.write_text(dump(model, 0) + "\n")
    print("Wrote", out)
    paint_all()
    textures = {}
    for stage in STAGES:
        img = colour(stage)
        file = root / "assets/bookrooms/textures/entity" / (stage + ".png")
        img.save(file)
        textures[stage] = data_url(png(img))
        print("Wrote", file)

    # The design page: the model and textures above, and the game's own lantern and chain textures.
    clients = sorted((Path.home() / ".local/share/PrismLauncher/libraries/com/mojang/minecraft").glob("*/minecraft-*-client.jar"))
    if not clients:
        print("No client jar in Prism Launcher: design/marionette.html left as it is")
        return
    game = {}
    with zipfile.ZipFile(clients[-1]) as jar:
        for prefix in ("", "exposed_", "weathered_", "oxidized_"):
            for kind in ("copper_lantern", "copper_chain"):
                game[prefix + kind] = data_url(jar.read(f"assets/minecraft/textures/block/{prefix}{kind}.png"))
    data = {"model": model, "textures": list(textures.values()), "game": game}
    page = root / "design/marionette.html"
    html = page.read_text()
    start, end = html.index("/*DATA*/"), html.index("/*END*/")
    page.write_text(html[:start] + "/*DATA*/" + json.dumps(data, separators=(",", ":")) + html[end:])
    print("Wrote the data block of", page)


if __name__ == "__main__":
    main()
