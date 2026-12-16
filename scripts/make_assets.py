"""Writes the JSON resources and the drill and station placeholder textures. Run from anywhere; safe to run again."""
import json
import math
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


def drill_model():
    pieces = detail_models.augments()
    atlas, models = detail_models.bake({"drill": detail_models.drill(), **pieces})
    atlas.save(ASSETS / "textures/item/arc_drill_model.png")
    texture = f"{MOD}:item/arc_drill_model"
    hand = {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]}
    other = {"rotation": [0, 0, 0], "translation": [0, 1, -2.5], "scale": [0.7, 0.7, 0.7]}
    # the slot icon: muzzle up and to the right. The large view on the Upgrade tab is the same model, flatter and bigger.
    icon = {"rotation": gui_rotation(-65, 15, 38), "translation": [0, 0, 0], "scale": [0.85, 0.85, 0.85]}
    preview = {"rotation": [20, -65, 0], "translation": [0, 0, 0], "scale": [3.6, 3.6, 3.6]}
    ground = {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.45, 0.45, 0.45]}
    fixed = {"rotation": gui_rotation(-90, 0, 35), "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]}
    display = {"gui": icon, "ground": ground, "fixed": fixed, "firstperson_righthand": hand, "firstperson_lefthand": hand,
               "thirdperson_righthand": other, "thirdperson_lefthand": other}

    def piece(path, elements):
        write(ASSETS / f"models/item/{path}.json", {
            "textures": {"atlas": texture, "particle": texture}, "elements": elements, "display": display})
        write(ASSETS / f"models/item/preview/{path}.json",
              {"parent": f"{MOD}:item/{path}", "display": {"gui": preview}})

    def layers(folder):
        def part(path):
            return {"type": "minecraft:model", "model": f"{MOD}:item/{folder}{path}"}
        out = [part("arc_drill_held")]
        for name, tiers in detail_models.AUGMENT_TIERS.items():
            out.append({"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data",
                        "index": list(detail_models.AUGMENT_TIERS).index(name),
                        "entries": [{"threshold": tier, "model": part(f"augment/{name}_{tier}")}
                                    for tier in range(1, tiers + 1)],
                        "fallback": {"type": "minecraft:empty"}})
        return {"type": "minecraft:composite", "models": out}

    piece("arc_drill_held", models["drill"])
    for name, tiers in detail_models.AUGMENT_TIERS.items():
        for tier in range(1, tiers + 1):
            piece(f"augment/{name}_{tier}", models[f"{name}_{tier}"])
    write(RES / f"assets/{MOD}/items/arc_drill.json", {"model": layers("")})
    write(RES / f"assets/{MOD}/items/arc_drill_preview.json", {"oversized_in_gui": True, "model": layers("preview/")})


def gui_rotation(yaw, pitch, tilt):
    """Display rotation (applied X, Y, Z) for a model turned by yaw, tipped by pitch, then rolled on screen by tilt."""
    def turn(axis, degrees):
        c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
        i, j = [(1, 2), (2, 0), (0, 1)][axis]
        m = [[float(r == k) for k in range(3)] for r in range(3)]
        m[i][i], m[i][j], m[j][i], m[j][j] = c, -s, s, c
        return m

    def times(a, b):
        return [[sum(a[r][k] * b[k][c] for k in range(3)) for c in range(3)] for r in range(3)]

    m = times(turn(2, tilt), times(turn(0, pitch), turn(1, yaw)))
    return [round(math.degrees(v), 1) for v in (math.atan2(-m[1][2], m[2][2]), math.asin(m[0][2]), math.atan2(-m[0][1], m[0][0]))]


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


def generator_models():
    atlas, models = detail_models.bake({"generator": detail_models.generator(False), "generator_lit": detail_models.generator(True)})
    atlas.save(ASSETS / "textures/block/generator.png")
    texture = f"{MOD}:block/generator"
    for name, elements in models.items():
        write(ASSETS / f"models/block/{name}.json",
              {"parent": "minecraft:block/block", "textures": {"atlas": texture, "particle": texture}, "elements": elements})
    turns = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}}
    write(ASSETS / "blockstates/generator.json", {"variants": {
        f"facing={facing},lit={lit}": {"model": f"{MOD}:block/generator{'_lit' if lit == 'true' else ''}", **turn}
        for facing, turn in turns.items() for lit in ("false", "true")}})
    write(RES / f"assets/{MOD}/items/generator.json", {"model": {"type": "minecraft:model", "model": f"{MOD}:block/generator"}})


def wireless_models():
    name = "wireless_charger"
    atlas, models = detail_models.bake(detail_models.wireless_parts())
    atlas.save(ASSETS / f"textures/block/{name}.png")
    texture = f"{MOD}:block/{name}"
    for model_name, elements in models.items():
        model = {"textures": {"atlas": texture, "particle": texture}, "elements": elements}
        if "bar" not in model_name:
            model["parent"] = "minecraft:block/block"
        write(ASSETS / f"models/block/{model_name}.json", model)
    parts = []
    for facing, turn in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        def part(model, **when):
            apply = {"model": f"{MOD}:block/{model}"}
            if turn:
                apply["y"] = turn
            parts.append({"when": {"facing": facing, **when}, "apply": apply})
        for status in ("idle", "charging", "no_power"):
            part(f"{name}_{status}", status=status)
        for level in range(1, 5):
            part(f"wireless_bar_{level}", charge="|".join(str(v) for v in range(level, 5)))
    write(ASSETS / f"blockstates/{name}.json", {"multipart": parts})
    write(RES / f"assets/{MOD}/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{MOD}:block/{name}_idle"}})
    write(RES / f"data/{MOD}/loot_table/blocks/{name}.json", {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
                   "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}]}],
        "random_sequence": f"{MOD}:blocks/{name}"})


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
drill_model()

dock_models()
table_model()
generator_models()
wireless_models()
item("parallel_upgrade", "minecraft:item/generated", f"{MOD}:item/parallel_upgrade")
write(RES / f"assets/{MOD}/items/charging_station.json",
      {"model": {"type": "minecraft:model", "model": f"{MOD}:block/charging_station"}})

# in-game volume of each sound; the files are the takes picked from ElevenLabs
SOUNDS = {"beam_hum": 0.45, "dock_hum": 0.35, "block_pop": 0.6, "assembly_table": 0.8}
write(ASSETS / "sounds.json", {name: {"subtitle": f"subtitles.{MOD}.{name}",
                                      "sounds": [{"name": f"{MOD}:{name}", "volume": volume}]}
                               for name, volume in SOUNDS.items()})

write(ASSETS / "lang/en_us.json", {
    "gui.arcdriller.build": "Build",
    "gui.arcdriller.upgrade": "Upgrade",
    "gui.arcdriller.settings": "Drill Settings",
    "gui.arcdriller.safe_mining": "Safe Mining",
    "gui.arcdriller.volume": "Volume",
    "gui.arcdriller.width": "Width",
    "gui.arcdriller.height": "Height",
    "gui.arcdriller.depth": "Depth",
    "gui.arcdriller.filter": "Filter",
    "gui.arcdriller.filter.off": "Off",
    "gui.arcdriller.filter.void": "Void",
    "gui.arcdriller.filter.keep": "Keep",
    "itemGroup.arcdriller": "Arc Driller",
    "item.arcdriller.arc_drill": "Arc Drill",
    "item.arcdriller.battery_pack": "Battery Pack I",
    "item.arcdriller.battery_pack_2": "Battery Pack II",
    "item.arcdriller.battery_pack_3": "Battery Pack III",
    "item.arcdriller.battery_pack_4": "Battery Pack IV",
    "block.arcdriller.charging_station": "Charging Station",
    "block.arcdriller.assembly_table": "Assembly Table",
    "block.arcdriller.generator": "Arc Generator",
    "block.arcdriller.wireless_charger": "Arc Wireless Charger",
    "item.arcdriller.parallel_upgrade": "Parallel Upgrade",
    "gui.arcdriller.rate": "%s FE/t",
    "gui.arcdriller.charging_items": "Items: %s",
    "gui.arcdriller.charger_range": "Range: %s",
    "gui.arcdriller.charger_settings": "Settings",
    "gui.arcdriller.blacklist": "Blacklist",
    "gui.arcdriller.move_up": "Move Up",
    "gui.arcdriller.move_down": "Move Down",
    "gui.arcdriller.priority.armor": "Armor",
    "gui.arcdriller.priority.weapons": "Weapons",
    "gui.arcdriller.priority.cells": "Cells",
    "gui.arcdriller.priority.other": "Everything Else",
    "gui.arcdriller.eject": "Eject",
    "gui.arcdriller.fuel": "Arc Generator Fuel",
    "item.arcdriller.copper_coil": "Copper Coil",
    "item.arcdriller.quartz_lens": "Quartz Focusing Lens",
    "item.arcdriller.insulated_casing": "Insulated Casing",
    "item.arcdriller.arc_exciter": "Arc Exciter",
    "item.arcdriller.flux_resonator": "Flux Resonator",
    "item.arcdriller.capacitor_bank_cell": "Capacitor Bank Cell",
    "item.arcdriller.singularity_lens": "Singularity Phase Lens",
    "item.arcdriller.cryo_coil": "Cryo-Coil",
    "config.jade.plugin_arcdriller.dock": "Charging Station",
    "tooltip.arcdriller.energy": "%s / %s FE",
    "tooltip.arcdriller.stored": "Energy",
    "gui.arcdriller.energy": "Energy",
    "gui.arcdriller.burning": "Fuel",
    **{f"item.arcdriller.{part}": name for part, name in NEW_PARTS.items()},
    **{f"item.arcdriller.{augment}_upgrade": f"{name} Upgrade" for augment, name in {**TIERED, **SINGLE}.items()},
    "subtitles.arcdriller.beam_hum": "Drill beam hums",
    "subtitles.arcdriller.dock_hum": "Charging Station hums",
    "subtitles.arcdriller.block_pop": "Block pops",
    "subtitles.arcdriller.assembly_table": "Assembly Table works",
})

mc = "minecraft:"
iron, copper, redstone = mc + "iron_ingot", mc + "copper_ingot", mc + "redstone"
# the two blocks and the first Battery Pack are crafted; every part and the drill are built on the Assembly Table
shaped("battery_pack", [" I ", "RCR", "III"], {"I": iron, "C": copper, "R": mc + "redstone_block"})
shaped("assembly_table", ["CTC", "IKI", "I I"], {"C": copper, "T": mc + "crafting_table", "I": iron, "K": mc + "iron_block"})
shaped("charging_station", ["C C", "CBC", "ISI"],
       {"C": f"{MOD}:copper_coil", "B": f"{MOD}:capacitor_bank_cell", "I": iron, "S": f"{MOD}:insulated_casing"})


shaped("generator", ["IRI", "CFC", "IRI"], {"I": iron, "R": redstone, "C": copper, "F": mc + "furnace"})
write(RES / f"data/{MOD}/loot_table/blocks/generator.json", {
    "type": "minecraft:block",
    "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
               "entries": [{"type": "minecraft:item", "name": f"{MOD}:generator"}]}],
    "random_sequence": f"{MOD}:blocks/generator"})


# ---- parts and upgrade chips, and what the Assembly Table builds

for part in NEW_PARTS:
    item(part, "minecraft:item/generated", f"{MOD}:item/{part}")

def counted_art_chip(augment):
    """Speed and Fortune have two pictures: the plainer one for levels I to III, the brighter one from IV."""
    name = f"{augment}_upgrade"
    for suffix in ("low", "high"):
        write(ASSETS / f"models/item/{name}_{suffix}.json",
              {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{name}_{suffix}"}})

    def model(suffix):
        return {"type": "minecraft:model", "model": f"{MOD}:item/{name}_{suffix}"}

    write(RES / f"assets/{MOD}/items/{name}.json", {"model": {
        "type": "minecraft:range_dispatch", "property": "minecraft:count", "normalize": False,
        "entries": [{"threshold": 4, "model": model("high")}], "fallback": model("low")}})


for augment in [*TIERED, *SINGLE]:
    if augment in ("speed", "fortune"):
        counted_art_chip(augment)
    else:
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
    # the optics chips need a lens, the power-hungry ones cooling; five of a chip is the endgame
    cooled = ("speed", "capacity", "efficiency")
    for augment, ingredients in own.items():
        core = "cryo_coil" if augment in cooled else "singularity_lens"
        assembly(f"{augment}_upgrade", "upgrade", (1, "control_board"), (4, redstone), (1, core), *ingredients)
    assembly("wireless_charger", "assembly", (1, "insulated_casing"), (4, "copper_coil"), (1, "arc_exciter"), (1, "flux_resonator"),
             (2, "capacitor_bank_cell"), (1, "control_board"))
    assembly("parallel_upgrade", "upgrade", (1, "control_board"), (4, redstone), (1, "cryo_coil"), (3, "power_conduit"))
    assembly("silk_touch_upgrade", "upgrade", (1, "control_board"), (1, "quartz_lens"), (4, m + "feather"), (2, m + "emerald"))
    assembly("auto_smelt_upgrade", "upgrade", (1, "control_board"), (1, m + "blast_furnace"), (2, m + "blaze_rod"),
             (2, m + "magma_cream"))


assembly_recipes()

write(RES / f"data/{MOD}/loot_table/blocks/charging_station.json", {
    "type": "minecraft:block",
    "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
               "entries": [{"type": "minecraft:item", "name": f"{MOD}:charging_station"}]}],
    "random_sequence": f"{MOD}:blocks/charging_station"})
write(COMMON / "data/minecraft/tags/block/mineable/pickaxe.json", {"values": [f"{MOD}:charging_station", f"{MOD}:assembly_table", f"{MOD}:generator", f"{MOD}:wireless_charger"]})
