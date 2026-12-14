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
shaped("assembly_table", ["CTC", "IKI", "I I"],
       {"C": f"{MOD}:copper_coil", "T": mc + "crafting_table", "I": iron, "K": f"{MOD}:insulated_casing"})
shaped("charging_station", ["C C", "CBC", "ISI"],
       {"C": f"{MOD}:copper_coil", "B": f"{MOD}:capacitor_bank_cell", "I": iron, "S": f"{MOD}:insulated_casing"})

write(RES / f"data/{MOD}/loot_table/blocks/charging_station.json", {
    "type": "minecraft:block",
    "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
               "entries": [{"type": "minecraft:item", "name": f"{MOD}:charging_station"}]}],
    "random_sequence": f"{MOD}:blocks/charging_station"})
write(COMMON / "data/minecraft/tags/block/mineable/pickaxe.json", {"values": [f"{MOD}:charging_station", f"{MOD}:assembly_table"]})
