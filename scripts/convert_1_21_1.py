"""Writes the 1.21.1 data files (version-1.21.1/src/main/resources/data) from the 26.x ones in version-26.2: ingredients are
objects there, loot pool conditions are lists, and 1.21.1 has no item definition files (models/item is enough)."""
import json
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "version-26.2/src/main/resources"
DST = ROOT / "version-1.21.1/src/main/resources"


def ingredient(value):
    if isinstance(value, str):
        return {"tag": value[1:]} if value.startswith("#") else {"item": value}
    return value


def convert(node):
    if isinstance(node, dict) and node.get("type") == "minecraft:crafting_transmute":
        return {"type": "arcdriller:battery_upgrade", "input": node["input"], "material": node["material"],
                "material_count": node["material_count"], "result": node["result"]["id"]}
    if isinstance(node, dict):
        out = {}
        for key, value in node.items():
            if key == "ingredient":
                out[key] = ingredient(value)
            elif key == "key" and isinstance(value, dict):
                out[key] = {k: ingredient(v) for k, v in value.items()}
            elif key == "condition" and isinstance(value, dict):
                out["conditions"] = [{"condition": value["type"], **{k: v for k, v in value.items() if k != "type"}}]
            else:
                out[key] = convert(value)
        return out
    if isinstance(node, list):
        return [convert(v) for v in node]
    return node


if (DST / "data").exists():
    shutil.rmtree(DST / "data")
shutil.rmtree(DST / "assets/arcdriller/items", ignore_errors=True)
for path in (SRC / "data").rglob("*.json"):
    target = DST / "data" / path.relative_to(SRC / "data")
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(convert(json.loads(path.read_text(encoding="utf-8"))), indent=2) + "\n", encoding="utf-8")
print("converted data")


# Item models. 26.x picks them in the item definitions; 1.21.1 reads models/item/<name>.json, so each item gets one that
# points at the model its definition used (a count-dependent chip model uses the low one; the drill's augments are drawn by
# DrillModel in code).
COMMON = ROOT / "common/src/main/resources"
MODELS = DST / "assets/arcdriller/models/item"
MODELS.mkdir(parents=True, exist_ok=True)
for path in (SRC / "assets/arcdriller/items").glob("*.json"):
    name = path.stem
    if name == "arc_drill_preview":
        continue
    node = json.loads(path.read_text(encoding="utf-8"))["model"]
    target = None
    if node["type"] == "minecraft:model":
        target = node["model"]
    elif node["type"] == "minecraft:range_dispatch" and "count" in node["property"]:
        target = node["fallback"]["model"]
    elif name == "arc_drill":
        target = f"arcdriller:item/arc_drill_held"
    if target is None:
        raise SystemExit(f"no model for {name}")
    if target == f"arcdriller:item/{name}" and (COMMON / f"assets/arcdriller/models/item/{name}.json").exists():
        continue
    (MODELS / f"{name}.json").write_text(json.dumps({"parent": target}, indent=2) + "\n", encoding="utf-8")
print("wrote item models")


# 1.21.1 only allows element rotations of -45, -22.5, 0, 22.5 and 45 degrees. The dock's two cradle rails are tilted 29.358
# degrees, so for this version they become short unrotated steps that follow the same line (a copy of the model, kept out of
# the shared jar contents by the build files).
import math

BLOCK = DST / "assets/arcdriller/models/block"
BLOCK.mkdir(parents=True, exist_ok=True)
model = json.loads((COMMON / "assets/arcdriller/models/block/charging_station.json").read_text(encoding="utf-8"))
elements = []
for element in model["elements"]:
    rotation = element.get("rotation")
    if not rotation or rotation["angle"] in (-45, -22.5, 0, 22.5, 45):
        elements.append(element)
        continue
    angle = math.radians(abs(rotation["angle"]))
    origin_y, origin_z = rotation["origin"][1], rotation["origin"][2]
    length = element["to"][2] - element["from"][2]
    steps = 9
    for k in range(steps):
        s0, s1 = length * k / steps, length * (k + 1) / steps
        low = origin_y + (s0 + s1) / 2 * math.sin(angle) - 0.1
        part = {key: value for key, value in element.items() if key != "rotation"}
        part["from"] = [element["from"][0], round(low, 4), round(origin_z + s0 * math.cos(angle), 4)]
        part["to"] = [element["to"][0], round(low + 0.9, 4), round(origin_z + s1 * math.cos(angle) + 0.02, 4)]
        elements.append(part)
model["elements"] = elements
(BLOCK / "charging_station.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")
print("wrote the dock model")
