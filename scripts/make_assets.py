"""Writes the JSON resources and the drill and station placeholder textures. Run from anywhere; safe to run again."""
import json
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


def station_texture(light):
    image = Image.new("RGBA", (16, 16), (58, 61, 70, 255))
    d = ImageDraw.Draw(image)
    d.rectangle([0, 0, 15, 15], outline=(30, 32, 38, 255))
    for x in (2, 7, 12):
        d.rectangle([x, 11, x + 1, 13], fill=light)
    return image


def box(start, end):
    faces = {f: {"texture": "#body"} for f in ("north", "south", "east", "west", "up", "down")}
    return {"from": start, "to": end, "faces": faces}


(ASSETS / "textures/item").mkdir(parents=True, exist_ok=True)
(ASSETS / "textures/block").mkdir(parents=True, exist_ok=True)
for part in PARTS:
    shutil.copy(ART / f"{part}.png", ASSETS / f"textures/item/{part}.png")
    item(part, "minecraft:item/generated", f"{MOD}:item/{part}")

drill_texture().save(ASSETS / "textures/item/arc_drill.png")
item("arc_drill", "minecraft:item/handheld", f"{MOD}:item/arc_drill")

station_texture((214, 120, 70, 255)).save(ASSETS / "textures/block/charging_station.png")
station_texture((120, 240, 250, 255)).save(ASSETS / "textures/block/charging_station_docked.png")
for suffix in ("", "_docked"):
    write(ASSETS / f"models/block/charging_station{suffix}.json", {
        "parent": "minecraft:block/block",
        "textures": {"body": f"{MOD}:block/charging_station{suffix}", "particle": f"{MOD}:block/charging_station"},
        "elements": [box([1, 0, 1], [15, 7, 15]), box([1, 7, 1], [5, 11, 15]), box([11, 7, 1], [15, 11, 15])]})
write(ASSETS / "blockstates/charging_station.json", {"variants": {
    "docked=false": {"model": f"{MOD}:block/charging_station"},
    "docked=true": {"model": f"{MOD}:block/charging_station_docked"}}})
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
