"""Writes the JSON resources and the drill and station placeholder textures. Run from anywhere; safe to run again."""
import json
import random
import shutil
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "version-26.3/src/main/resources"
COMMON = ROOT / "common/src/main/resources"
MOD = "arcdriller"
ASSETS = COMMON / f"assets/{MOD}"
ART = ROOT / "laser_miner_mod_complete/textures/item"
PARTS = ["copper_coil", "quartz_lens", "insulated_casing", "arc_exciter", "flux_resonator", "capacitor_bank_cell",
         "singularity_lens", "cryo_coil"]


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def item(name, parent, texture):
    write(RES / f"assets/{MOD}/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{MOD}:item/{name}"}})
    write(ASSETS / f"models/item/{name}.json", {"parent": parent, "textures": {"layer0": texture}})


def shaped(name, pattern, key):
    write(RES / f"data/{MOD}/recipe/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": key,
        "result": {"id": f"{MOD}:{name}", "count": 1}})


def drill_texture():
    """A diagonal tool with copper coils, a red plasma window and a cyan emitter."""
    image = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(image)
    d.line([(3, 11), (11, 3)], fill=(38, 40, 46, 255), width=5)
    d.line([(4, 10), (10, 4)], fill=(92, 96, 106, 255), width=3)
    for x, y in [(8, 6), (9, 5)]:
        d.point((x, y), fill=(232, 70, 92, 255))
    for x, y in [(5, 9), (6, 8)]:
        d.point((x, y), fill=(214, 120, 70, 255))
    d.line([(12, 3), (13, 2)], fill=(120, 240, 250, 255), width=2)
    d.point((14, 1), fill=(235, 255, 255, 255))
    d.rectangle([4, 12, 5, 14], fill=(52, 40, 34, 255))
    d.rectangle([1, 12, 2, 13], fill=(232, 180, 60, 255))
    return image


# The held drill is built from boxes; each color is a 4x4 swatch of one palette texture.
PALETTE = {"dark": (40, 42, 50), "metal": (84, 88, 100), "light": (138, 144, 156), "copper": (214, 122, 72),
           "red": (240, 62, 96), "cyan": (130, 240, 255), "yellow": (232, 184, 56), "grip": (54, 42, 36)}

# The emitter points north (-z), which is forward in the first person hand. (from, to, color, glows)
DRILL_BOXES = [
    ([7.2, 7.2, 0.4], [8.8, 8.8, 3], "cyan", True),
    ([5.8, 7.4, 0], [6.8, 8.6, 3], "metal", False),
    ([9.2, 7.4, 0], [10.2, 8.6, 3], "metal", False),
    ([5.4, 5.4, 3], [10.6, 10.6, 5], "metal", False),
    ([5.2, 5.2, 3.8], [10.8, 10.8, 4.4], "yellow", False),
    ([6.2, 6.2, 5], [9.8, 9.8, 9], "dark", False),
    ([5.6, 5.6, 5.4], [10.4, 10.4, 6.1], "copper", False),
    ([5.6, 5.6, 6.6], [10.4, 10.4, 7.3], "copper", False),
    ([5.6, 5.6, 7.8], [10.4, 10.4, 8.5], "copper", False),
    ([6.3, 6.3, 9], [9.7, 9.7, 12], "red", True),
    ([5.8, 5.6, 9], [10.2, 6.4, 12], "dark", False),
    ([5.9, 9.6, 9], [6.5, 10.2, 12], "light", False),
    ([9.5, 9.6, 9], [10.1, 10.2, 12], "light", False),
    ([4.8, 5, 12], [11.2, 11.4, 16], "dark", False),
    ([11.2, 7, 13], [11.6, 9, 15], "yellow", False),
    ([4.4, 7, 13], [4.8, 9, 15], "yellow", False),
    ([7.1, 11.4, 6], [8.9, 12.2, 11], "dark", False),
    ([7.3, 10, 6], [8.7, 11.4, 6.8], "metal", False),
    ([7, 1.5, 10.6], [9, 5.6, 12.4], "grip", False),
    ([7.1, 2.5, 5.4], [8.9, 5.6, 6.8], "grip", False),
]


def drill_model():
    names = list(PALETTE)
    palette = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(palette)
    for i, name in enumerate(names):
        x, y = i % 4 * 4, i // 4 * 4
        d.rectangle([x, y, x + 3, y + 3], fill=PALETTE[name] + (255,))
    palette.save(ASSETS / "textures/item/arc_drill_palette.png")
    elements = []
    for start, end, color, glows in DRILL_BOXES:
        i = names.index(color)
        uv = [i % 4 * 4 + 1, i // 4 * 4 + 1, i % 4 * 4 + 3, i // 4 * 4 + 3]
        element = {"from": start, "to": end,
                   "faces": {f: {"uv": uv, "texture": "#p"} for f in ("north", "south", "east", "west", "up", "down")}}
        if glows:
            element["light_emission"] = 15
        elements.append(element)
    hand = {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]}
    other = {"rotation": [0, 0, 0], "translation": [0, 1, -2.5], "scale": [0.7, 0.7, 0.7]}
    write(ASSETS / "models/item/arc_drill_held.json", {
        "textures": {"p": f"{MOD}:item/arc_drill_palette", "particle": f"{MOD}:item/arc_drill_palette"},
        "elements": elements,
        "display": {"firstperson_righthand": hand, "firstperson_lefthand": hand,
                    "thirdperson_righthand": other, "thirdperson_lefthand": other}})
    write(ASSETS / "models/item/arc_drill.json",
          {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/arc_drill"}})
    write(RES / f"assets/{MOD}/items/arc_drill.json", {"model": {
        "type": "minecraft:select", "property": "minecraft:display_context",
        "cases": [{"when": ["gui", "ground", "fixed"], "model": {"type": "minecraft:model", "model": f"{MOD}:item/arc_drill"}}],
        "fallback": {"type": "minecraft:model", "model": f"{MOD}:item/arc_drill_held"}}})


def panel(base, grain, edge=None):
    """A speckled 16x16 metal texture, the same on every run."""
    rng = random.Random(sum(base))
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            n = rng.randint(-grain, grain)
            image.putpixel((x, y), tuple(max(0, min(255, c + n)) for c in base) + (255,))
    if edge:
        d = ImageDraw.Draw(image)
        d.rectangle([0, 0, 15, 15], outline=edge)
    return image


DOCK_TEXTURES = {
    "metal": panel((58, 61, 70), 6, (36, 38, 46, 255)),
    "trim": panel((100, 105, 118), 7),
    "copper": panel((198, 108, 64), 14),
    "black": panel((24, 25, 31), 3),
    "cyan": panel((130, 240, 255), 10),
    "red": panel((255, 96, 70), 10),
    "yellow": panel((232, 184, 56), 10),
}


def box(start, end, texture="metal", glows=False):
    faces = {f: {"texture": f"#{texture}"} for f in ("north", "south", "east", "west", "up", "down")}
    element = {"from": [round(v, 2) for v in start], "to": [round(v, 2) for v in end], "faces": faces}
    if glows:
        element["light_emission"] = 15
    return element


def dock_model(name, elements, parent=None):
    textures = {t: f"{MOD}:block/dock_{t}" for t in DOCK_TEXTURES}
    textures["particle"] = f"{MOD}:block/dock_metal"
    model = {"textures": textures, "elements": elements}
    if parent:
        model["parent"] = parent
    write(ASSETS / f"models/block/{name}.json", model)


def dock_models():
    """The front faces north. A viewer facing it has +x on their left, so the gauge is laid out from high x to low."""
    base = [
        box([0, 0, 0], [16, 2, 16]),
        box([1, 2, 1], [15, 6, 15]),
        # back stop of the cradle
        box([4.5, 6, 13.5], [11.5, 12.5, 15]),
        box([4.5, 12.5, 13.3], [11.5, 13.2, 15], "trim"),
        # floor of the channel
        box([5.5, 6, 2], [10.5, 6.3, 13.5], "black"),
    ]
    # cradle walls stepping up toward the back, mirrored left and right
    for z0, z1, top in ((1, 6, 8), (6, 10.5, 10), (10.5, 15, 12.5)):
        for x0, x1, lip in ((1, 4.5, 3.5), (11.5, 15, 11.5)):
            base.append(box([x0, 6, z0], [x1, top, z1]))
            base.append(box([lip, top, z0], [lip + 1, top + 0.7, z1], "trim"))
    # copper ribs over the shoulders
    for z, top in ((2.0, 8), (4.3, 8), (6.8, 10), (9.0, 10), (11.4, 12.5)):
        base.append(box([0.2, 3, z], [1, top + 0.5, z + 1.3], "copper"))
        base.append(box([1, top, z], [3, top + 0.5, z + 1.3], "copper"))
        base.append(box([15, 3, z], [15.8, top + 0.5, z + 1.3], "copper"))
        base.append(box([13, top, z], [15, top + 0.5, z + 1.3], "copper"))
    # corner caps
    for x in (0.6, 12.4):
        base.append(box([x, 2, 0.3], [x + 3, 3, 1.4], "trim"))
        base.append(box([x, 12.5, 12.6], [x + 3, 13.4, 15.4], "trim"))
    # battery frame, lamp sockets and vents
    base += [
        box([6.9, 2.3, 0.8], [14.1, 5.9, 1], "black"),
        box([6.9, 5.4, 0.5], [14.1, 5.9, 1], "trim"),
        box([6.9, 2.3, 0.5], [14.1, 2.8, 1], "trim"),
        box([13.6, 2.8, 0.5], [14.1, 5.4, 1], "trim"),
        box([6.9, 2.8, 0.5], [7.4, 5.4, 1], "trim"),
        box([6.3, 3.4, 0.5], [6.9, 4.8, 1], "trim"),
        box([2, 2.8, 0.7], [3.2, 5.2, 1], "black"),
        box([3.9, 2.8, 0.7], [5.1, 5.2, 1], "black"),
    ]
    for y in (3.0, 3.8, 4.6):
        base.append(box([15, y, 13], [15.2, y + 0.45, 14.6], "yellow"))
        base.append(box([0.8, y, 13], [1, y + 0.45, 14.6], "yellow"))
    dock_model("charging_station", base, "minecraft:block/block")

    for level in range(1, 5):
        x = 13.2 - level * 1.45
        dock_model(f"dock_bar_{level}", [box([x, 3.15, 0.55], [x + 1.05, 5.05, 0.8], "cyan", True)])
    dock_model("dock_lamp_charging", [box([3.9 + 0.2, 3.0, 0.5], [4.9, 5.0, 0.7], "red", True)])
    dock_model("dock_lamp_full", [box([2.2, 3.0, 0.5], [3.0, 5.0, 0.7], "cyan", True)])

    parts = []
    for facing, turn in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        def part(model, **when):
            apply = {"model": f"{MOD}:block/{model}"}
            if turn:
                apply["y"] = turn
            parts.append({"when": {"facing": facing, **when}, "apply": apply})
        part("charging_station")
        for level in range(1, 5):
            part(f"dock_bar_{level}", docked="true", charge="|".join(str(v) for v in range(level, 5)))
        part("dock_lamp_charging", charging="true")
        part("dock_lamp_full", docked="true", charging="false", charge="4")
    write(ASSETS / "blockstates/charging_station.json", {"multipart": parts})


(ASSETS / "textures/item").mkdir(parents=True, exist_ok=True)
(ASSETS / "textures/block").mkdir(parents=True, exist_ok=True)
for part in PARTS:
    shutil.copy(ART / f"{part}.png", ASSETS / f"textures/item/{part}.png")
    item(part, "minecraft:item/generated", f"{MOD}:item/{part}")

drill_texture().save(ASSETS / "textures/item/arc_drill.png")
drill_model()

for texture_name, image in DOCK_TEXTURES.items():
    image.save(ASSETS / f"textures/block/dock_{texture_name}.png")
dock_models()
write(RES / f"assets/{MOD}/items/charging_station.json",
      {"model": {"type": "minecraft:model", "model": f"{MOD}:block/charging_station"}})

write(ASSETS / "lang/en_us.json", {
    "itemGroup.arcdriller": "Arc Driller",
    "item.arcdriller.arc_drill": "Arc Drill",
    "block.arcdriller.charging_station": "Charging Station",
    "item.arcdriller.copper_coil": "Copper Coil",
    "item.arcdriller.quartz_lens": "Quartz Focusing Lens",
    "item.arcdriller.insulated_casing": "Insulated Casing",
    "item.arcdriller.arc_exciter": "Arc Exciter",
    "item.arcdriller.flux_resonator": "Flux Resonator",
    "item.arcdriller.capacitor_bank_cell": "Capacitor Bank Cell",
    "item.arcdriller.singularity_lens": "Singularity Phase Lens",
    "item.arcdriller.cryo_coil": "Cryo-Coil",
    "tooltip.arcdriller.energy": "%s / %s FE",
})

mc = "minecraft:"
iron, copper, redstone = mc + "iron_ingot", mc + "copper_ingot", mc + "redstone"
shaped("copper_coil", ["CCC", "CIC", "CCC"], {"C": copper, "I": iron})
shaped("quartz_lens", [" Q ", "QGQ", " Q "], {"Q": mc + "quartz", "G": mc + "glass"})
shaped("insulated_casing", ["IBI", "B B", "IBI"], {"I": iron, "B": mc + "brick"})
shaped("arc_exciter", ["C C", "RGR", "IKI"],
       {"C": f"{MOD}:copper_coil", "R": redstone, "G": mc + "gold_ingot", "I": iron, "K": mc + "redstone_block"})
shaped("flux_resonator", ["GRG", "RER", "GRG"], {"G": mc + "gold_ingot", "R": redstone, "E": mc + "ender_pearl"})
shaped("capacitor_bank_cell", ["ICI", "RKR", "ICI"], {"I": iron, "C": copper, "R": redstone, "K": mc + "redstone_block"})
shaped("singularity_lens", ["DED", "ELE", "DED"], {"D": mc + "diamond", "E": mc + "ender_eye", "L": f"{MOD}:quartz_lens"})
shaped("cryo_coil", ["BBB", "BCB", "BBB"], {"B": mc + "blue_ice", "C": f"{MOD}:copper_coil"})
shaped("arc_drill", ["LX ", "FSB", "  I"],
       {"L": f"{MOD}:quartz_lens", "X": f"{MOD}:arc_exciter", "F": f"{MOD}:flux_resonator", "S": f"{MOD}:insulated_casing",
        "B": f"{MOD}:capacitor_bank_cell", "I": iron})
shaped("charging_station", ["C C", "CBC", "ISI"],
       {"C": f"{MOD}:copper_coil", "B": f"{MOD}:capacitor_bank_cell", "I": iron, "S": f"{MOD}:insulated_casing"})

write(RES / f"data/{MOD}/loot_table/blocks/charging_station.json", {
    "type": "minecraft:block",
    "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
               "entries": [{"type": "minecraft:item", "name": f"{MOD}:charging_station"}]}],
    "random_sequence": f"{MOD}:blocks/charging_station"})
write(COMMON / "data/minecraft/tags/block/mineable/pickaxe.json", {"values": [f"{MOD}:charging_station"]})
