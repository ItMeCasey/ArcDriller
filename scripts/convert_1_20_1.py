"""Writes the 1.20.1 data files (version-1.20.1/src/main/resources/data) from the 1.21.1 ones in version-1.21.1: the folders are
plural here (recipes, loot_tables, tags/blocks) and a recipe's result names its item as "item" instead of "id"."""
import json
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "version-1.21.1/src/main/resources/data"
DST = ROOT / "version-1.20.1/src/main/resources/data"
RENAME = {"recipe": "recipes", "loot_table": "loot_tables"}


def convert(node, parent_key=None):
    if isinstance(node, dict):
        out = {}
        for key, value in node.items():
            if key == "result" and isinstance(value, dict) and "id" in value:
                out[key] = {"item": value["id"], **{k: v for k, v in value.items() if k != "id"}}
            else:
                out[key] = convert(value, key)
        return out
    if isinstance(node, list):
        return [convert(v) for v in node]
    return node


if DST.exists():
    shutil.rmtree(DST)
for path in SRC.rglob("*.json"):
    rel = path.relative_to(SRC).parts  # arcdriller/recipe/assembly/x.json
    parts = list(rel)
    parts[1] = RENAME.get(parts[1], parts[1])
    target = DST.joinpath(*parts)
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(convert(json.loads(path.read_text(encoding="utf-8"))), indent=2) + "\n", encoding="utf-8")

# the mineable tag (common holds the 1.21 and newer folder name)
tag = DST / "minecraft/tags/blocks/mineable/pickaxe.json"
tag.parent.mkdir(parents=True, exist_ok=True)
tag.write_text(json.dumps({"values": ["arcdriller:charging_station", "arcdriller:assembly_table", "arcdriller:generator", "arcdriller:wireless_charger"]}, indent=2) + "\n", encoding="utf-8")
print("converted data")
