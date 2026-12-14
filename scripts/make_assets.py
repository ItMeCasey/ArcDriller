"""Writes the JSON resources and the drill and station placeholder textures. Run from anywhere; safe to run again."""
import json
from pathlib import Path

from PIL import Image, ImageDraw

import detail_models

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "version-26.3/src/main/resources"
COMMON = ROOT / "common/src/main/resources"
MOD = "arcdriller"
ASSETS = COMMON / f"assets/{MOD}"
PARTS = ["copper_coil", "quartz_lens", "insulated_casing", "arc_exciter", "flux_resonator", "capacitor_bank_cell",
         "singularity_lens", "cryo_coil", "battery_pack"]


NEW_PARTS = {"drill_chassis": "Drill Chassis", "pistol_grip": "Pistol Grip", "trigger_assembly": "Trigger Assembly",
             "power_conduit": "Power Conduit", "control_board": "Control Board", "emitter_barrel": "Emitter Barrel",
             "focusing_prongs": "Focusing Prongs", "emitter_head": "Emitter Head", "grip_assembly": "Grip Assembly",
             "power_pack": "Power Pack"}
TIERED = {"speed": "Speed", "fortune": "Fortune", "capacity": "Capacity", "range": "Range", "width": "Width",
          "height": "Height", "depth": "Depth", "efficiency": "Efficiency"}
SINGLE = {"silk_touch": "Silk Touch", "auto_smelt": "Auto-smelt"}
ROMAN = ["I", "II", "III", "IV", "V"]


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


def drill_model():
    pieces = detail_models.augments()
    atlas, models = detail_models.bake({"drill": detail_models.drill(), **pieces})
    atlas.save(ASSETS / "textures/item/arc_drill_model.png")
    texture = f"{MOD}:item/arc_drill_model"
    hand = {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]}
    other = {"rotation": [0, 0, 0], "translation": [0, 1, -2.5], "scale": [0.7, 0.7, 0.7]}
    display = {"firstperson_righthand": hand, "firstperson_lefthand": hand,
               "thirdperson_righthand": other, "thirdperson_lefthand": other}

    def piece(path, elements):
        write(ASSETS / f"models/item/{path}.json", {
            "textures": {"atlas": texture, "particle": texture}, "elements": elements, "display": display})
        return {"type": "minecraft:model", "model": f"{MOD}:item/{path}"}

    held = [piece("arc_drill_held", models["drill"])]
    for name, tiers in detail_models.AUGMENT_TIERS.items():
        held.append({"type": "minecraft:range_dispatch", "property": f"{MOD}:augment_tier", "augment": name,
                     "entries": [{"threshold": tier, "model": piece(f"augment/{name}_{tier}", models[f"{name}_{tier}"])}
                                 for tier in range(1, tiers + 1)],
                     "fallback": {"type": "minecraft:empty"}})
    write(ASSETS / "models/item/arc_drill.json",
          {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/arc_drill"}})
    write(RES / f"assets/{MOD}/items/arc_drill.json", {"model": {
        "type": "minecraft:select", "property": "minecraft:display_context",
        "cases": [{"when": ["gui", "ground", "fixed"], "model": {"type": "minecraft:model", "model": f"{MOD}:item/arc_drill"}}],
        "fallback": {"type": "minecraft:composite", "models": held}}})


def table_model():
    atlas, models = detail_models.bake({"assembly_table": detail_models.table()})
    atlas.save(ASSETS / "textures/block/assembly_table.png")
    texture = f"{MOD}:block/assembly_table"
    write(ASSETS / "models/block/assembly_table.json",
          {"parent": "minecraft:block/block", "textures": {"atlas": texture, "particle": texture},
           "elements": models["assembly_table"]})
    turns = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}}
    write(ASSETS / "blockstates/assembly_table.json", {"variants": {
        f"facing={facing}": {"model": f"{MOD}:block/assembly_table", **turn} for facing, turn in turns.items()}})
    write(RES / f"assets/{MOD}/items/assembly_table.json",
          {"model": {"type": "minecraft:model", "model": f"{MOD}:block/assembly_table"}})
    write(RES / f"data/{MOD}/loot_table/blocks/assembly_table.json", {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
                   "entries": [{"type": "minecraft:item", "name": f"{MOD}:assembly_table"}]}],
        "random_sequence": f"{MOD}:blocks/assembly_table"})


def dock_models():
    atlas, models = detail_models.bake({"charging_station": detail_models.dock(), **detail_models.dock_parts()})
    atlas.save(ASSETS / "textures/block/charging_station.png")
    texture = f"{MOD}:block/charging_station"
    for name, elements in models.items():
        model = {"textures": {"atlas": texture, "particle": texture}, "elements": elements}
        if name == "charging_station":
            model["parent"] = "minecraft:block/block"
        write(ASSETS / f"models/block/{name}.json", model)

    parts = []
    for facing, turn in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        def part(model, **when):
            apply = {"model": f"{MOD}:block/{model}"}
            if turn:
                apply["y"] = turn
            parts.append({"when": {"facing": facing, **when}, "apply": apply})
        part("charging_station")
        for level in range(1, 5):
            part(f"dock_bar_{level}", charge="|".join(str(v) for v in range(level, 5)))
        part("dock_lamp_charging", charging="true")
        part("dock_lamp_full", charging="false", charge="4")
        for tier in range(1, 5):
            part(f"dock_battery_{tier}", battery=str(tier))
    write(ASSETS / "blockstates/charging_station.json", {"multipart": parts})


(ASSETS / "textures/item").mkdir(parents=True, exist_ok=True)
(ASSETS / "textures/block").mkdir(parents=True, exist_ok=True)
for part in PARTS:
    item(part, "minecraft:item/generated", f"{MOD}:item/{part}")

def battery_tiers():
    """Tiers II to IV: the tier I art with its glowing cells recolored, and their upgrade recipes."""
    base = Image.open(ASSETS / "textures/item/battery_pack.png").convert("RGBA")
    colors = {2: (110, 255, 110), 3: (205, 130, 255), 4: (255, 90, 80)}
    materials = {2: "gold_ingot", 3: "diamond", 4: "netherite_ingot"}
    counts = {2: 4, 3: 4, 4: 2}
    for tier, color in colors.items():
        image = base.copy()
        pixels = image.load()
        for y in range(image.height):
            for x in range(image.width):
                r, g, b, a = pixels[x, y]
                if a and g > 120 and b > 120 and g - r > 50:  # the cyan cells
                    light = max(g, b) / 255
                    pale = r / 255  # keep the near-white highlights pale
                    pixels[x, y] = tuple(int(c * light + (255 - c) * pale * light) for c in color) + (a,)
        image.save(ASSETS / f"textures/item/battery_pack_{tier}.png")
        item(f"battery_pack_{tier}", "minecraft:item/generated", f"{MOD}:item/battery_pack_{tier}")
        previous = "battery_pack" if tier == 2 else f"battery_pack_{tier - 1}"
        # transmute keeps the charge of the pack being upgraded
        write(RES / f"data/{MOD}/recipe/battery_pack_{tier}.json", {
            "type": "minecraft:crafting_transmute", "category": "misc", "input": f"{MOD}:{previous}",
            "material": f"minecraft:{materials[tier]}", "material_count": counts[tier],
            "result": {"id": f"{MOD}:battery_pack_{tier}"}})


battery_tiers()
drill_texture().save(ASSETS / "textures/item/arc_drill.png")
drill_model()

dock_models()
table_model()
write(RES / f"assets/{MOD}/items/charging_station.json",
      {"model": {"type": "minecraft:model", "model": f"{MOD}:block/charging_station"}})

# in-game volume of each sound; the files are the takes picked from ElevenLabs
SOUNDS = {"beam_hum": 0.45, "dock_hum": 0.35, "block_pop": 0.6, "assembly_table": 0.8}
write(ASSETS / "sounds.json", {name: {"subtitle": f"subtitles.{MOD}.{name}",
                                      "sounds": [{"name": f"{MOD}:{name}", "volume": volume}]}
                               for name, volume in SOUNDS.items()})

write(ASSETS / "lang/en_us.json", {
    "itemGroup.arcdriller": "Arc Driller",
    "item.arcdriller.arc_drill": "Arc Drill",
    "item.arcdriller.battery_pack": "Battery Pack I",
    "item.arcdriller.battery_pack_2": "Battery Pack II",
    "item.arcdriller.battery_pack_3": "Battery Pack III",
    "item.arcdriller.battery_pack_4": "Battery Pack IV",
    "block.arcdriller.charging_station": "Charging Station",
    "block.arcdriller.assembly_table": "Assembly Table",
    "item.arcdriller.copper_coil": "Copper Coil",
    "item.arcdriller.quartz_lens": "Quartz Focusing Lens",
    "item.arcdriller.insulated_casing": "Insulated Casing",
    "item.arcdriller.arc_exciter": "Arc Exciter",
    "item.arcdriller.flux_resonator": "Flux Resonator",
    "item.arcdriller.capacitor_bank_cell": "Capacitor Bank Cell",
    "item.arcdriller.singularity_lens": "Singularity Phase Lens",
    "item.arcdriller.cryo_coil": "Cryo-Coil",
    "tooltip.arcdriller.energy": "%s / %s FE",
    **{f"item.arcdriller.{part}": name for part, name in NEW_PARTS.items()},
    **{f"item.arcdriller.{augment}_upgrade_{tier}": f"{name} Upgrade {ROMAN[tier - 1]}"
       for augment, name in TIERED.items() for tier in range(1, 6)},
    **{f"item.arcdriller.{augment}_upgrade": f"{name} Upgrade" for augment, name in SINGLE.items()},
    "subtitles.arcdriller.beam_hum": "Drill beam hums",
    "subtitles.arcdriller.dock_hum": "Charging Station hums",
    "subtitles.arcdriller.block_pop": "Block pops",
    "subtitles.arcdriller.assembly_table": "Assembly Table works",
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
shaped("battery_pack", [" I ", "RCR", "III"], {"I": iron, "C": copper, "R": mc + "redstone_block"})
shaped("cryo_coil", ["BBB", "BCB", "BBB"], {"B": mc + "blue_ice", "C": f"{MOD}:copper_coil"})
shaped("arc_drill", ["LX ", "FSB", "  I"],
       {"L": f"{MOD}:quartz_lens", "X": f"{MOD}:arc_exciter", "F": f"{MOD}:flux_resonator", "S": f"{MOD}:insulated_casing",
        "B": f"{MOD}:capacitor_bank_cell", "I": iron})
shaped("assembly_table", ["CTC", "IKI", "I I"], {"C": copper, "T": mc + "crafting_table", "I": iron, "K": mc + "iron_block"})
shaped("charging_station", ["C C", "CBC", "ISI"],
       {"C": f"{MOD}:copper_coil", "B": f"{MOD}:capacitor_bank_cell", "I": iron, "S": f"{MOD}:insulated_casing"})


# ---- parts and upgrade chips, and what the Assembly Table builds

for part in NEW_PARTS:
    item(part, "minecraft:item/generated", f"{MOD}:item/{part}")

def tiered_chip(augment, tier):
    """The augment's chip art with one pip for each tier along the bottom."""
    source = f"{augment}_upgrade"
    if augment in ("speed", "fortune"):
        source += "_high" if tier > 3 else "_low"
    image = Image.open(ASSETS / f"textures/item/{source}.png").convert("RGBA")
    d = ImageDraw.Draw(image)
    size = image.width // 16
    left = (image.width - (tier * 2 - 1) * size * 3 // 2) // 2
    for pip in range(tier):
        x, y = left + pip * size * 3, image.height - size * 2
        d.rectangle([x, y, x + size * 2 - 1, y + size * 2 - 1], fill=(20, 21, 27, 255))
        d.rectangle([x + 1, y + 1, x + size * 2 - 2, y + size * 2 - 2], fill=(255, 214, 90, 255))
    name = f"{augment}_upgrade_{tier}"
    image.save(ASSETS / f"textures/item/{name}.png")
    item(name, "minecraft:item/generated", f"{MOD}:item/{name}")


for augment in TIERED:
    for tier in range(1, 6):
        tiered_chip(augment, tier)
for augment in SINGLE:
    item(f"{augment}_upgrade", "minecraft:item/generated", f"{MOD}:item/{augment}_upgrade")


def assembly(name, category, *ingredients):
    """An assembly recipe; each ingredient is (count, id), with a bare id meaning one of Arc Driller's."""
    write(RES / f"data/{MOD}/recipe/assembly/{name}.json", {
        "type": f"{MOD}:assembly", "category": category,
        "ingredients": [{"ingredient": i if ":" in i else f"{MOD}:{i}", "count": n} for n, i in ingredients],
        "result": {"id": f"{MOD}:{name}", "count": 1}})


def assembly_recipes():
    m = "minecraft:"
    iron, copper, gold, redstone = m + "iron_ingot", m + "copper_ingot", m + "gold_ingot", m + "redstone"
    block, diamond = m + "redstone_block", m + "diamond"
    assembly("copper_coil", "part", (8, copper), (1, iron))
    assembly("quartz_lens", "part", (4, m + "quartz"), (1, m + "glass"))
    assembly("insulated_casing", "part", (4, iron), (4, m + "brick"))
    assembly("arc_exciter", "part", (2, "copper_coil"), (2, redstone), (1, gold), (2, iron), (1, block))
    assembly("flux_resonator", "part", (4, gold), (4, redstone), (1, m + "ender_pearl"))
    assembly("capacitor_bank_cell", "part", (4, iron), (2, copper), (2, redstone), (1, block))
    assembly("singularity_lens", "part", (4, diamond), (4, m + "ender_eye"), (1, "quartz_lens"))
    assembly("cryo_coil", "part", (8, m + "blue_ice"), (1, "copper_coil"))
    assembly("drill_chassis", "part", (6, iron), (1, "insulated_casing"))
    assembly("pistol_grip", "part", (2, iron), (2, m + "leather"))
    assembly("trigger_assembly", "part", (1, iron), (1, gold), (1, m + "tripwire_hook"))
    assembly("power_conduit", "part", (1, "copper_coil"), (2, copper), (1, redstone))
    assembly("control_board", "part", (2, copper), (2, redstone), (1, gold), (1, m + "green_dye"))
    assembly("emitter_barrel", "part", (3, iron), (2, copper))
    assembly("focusing_prongs", "part", (3, iron), (1, m + "amethyst_shard"))
    assembly("battery_pack", "part", (4, iron), (1, copper), (2, block))
    assembly("emitter_head", "assembly", (1, "emitter_barrel"), (1, "focusing_prongs"), (1, "arc_exciter"), (1, "quartz_lens"))
    assembly("grip_assembly", "assembly", (1, "pistol_grip"), (1, "trigger_assembly"))
    assembly("power_pack", "assembly", (1, "battery_pack"), (1, "capacitor_bank_cell"), (1, "power_conduit"))
    assembly("arc_drill", "drill", (1, "drill_chassis"), (1, "emitter_head"), (1, "grip_assembly"), (1, "power_pack"),
             (1, "flux_resonator"), (1, "control_board"))

    own = {"speed": [(2, "copper_coil")], "fortune": [(1, m + "lapis_block")], "capacity": [(1, "battery_pack")],
           "range": [(1, "quartz_lens")], "width": [(1, "focusing_prongs"), (1, m + "piston")],
           "height": [(1, "focusing_prongs"), (1, m + "sticky_piston")], "depth": [(1, "emitter_barrel")],
           "efficiency": [(2, "power_conduit")]}
    materials = {1: [(1, "control_board"), (4, redstone)], 2: [(4, gold)], 3: [(2, diamond), (1, "capacitor_bank_cell")],
                 4: [(4, diamond), (1, "cryo_coil")], 5: [(1, m + "netherite_ingot"), (1, "singularity_lens")]}
    for augment, ingredients in own.items():
        for tier in range(1, 6):
            previous = [(1, f"{augment}_upgrade_{tier - 1}")] if tier > 1 else []
            assembly(f"{augment}_upgrade_{tier}", "upgrade", *previous, *materials[tier], *ingredients)
    assembly("silk_touch_upgrade", "upgrade", (1, "control_board"), (1, "quartz_lens"), (4, m + "feather"), (2, m + "emerald"))
    assembly("auto_smelt_upgrade", "upgrade", (1, "control_board"), (1, m + "blast_furnace"), (2, m + "blaze_rod"),
             (2, m + "magma_cream"))


assembly_recipes()

write(RES / f"data/{MOD}/loot_table/blocks/charging_station.json", {
    "type": "minecraft:block",
    "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
               "entries": [{"type": "minecraft:item", "name": f"{MOD}:charging_station"}]}],
    "random_sequence": f"{MOD}:blocks/charging_station"})
write(COMMON / "data/minecraft/tags/block/mineable/pickaxe.json", {"values": [f"{MOD}:charging_station", f"{MOD}:assembly_table"]})
