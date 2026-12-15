"""Copies a module of one Minecraft version to another: python scripts/new_module.py <from> <to> <shared-from> <shared-to>
for example: new_module.py 26.3 26.2 version-26.3 version-26.2. Copies the shared folder once if it is missing, then the three loaders'
modules with the Minecraft version, the loader versions (from the table below) and the shared folder swapped in."""
import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LOADERS = {
    "26.2": {"neoforge": ("neo_version", "26.2.0.93"), "forge": ("forge_version", "65.1.6"), "fabric": ("fabric_version", "0.161.0+26.2")},
    "1.21.1": {"neoforge": ("neo_version", "21.1.200"), "forge": ("forge_version", "52.1.0"), "fabric": ("fabric_version", "0.116.17+1.21.1")},
    "1.20.1": {"neoforge": ("forge_version", "47.1.47"), "forge": ("forge_version", "47.4.0"), "fabric": ("fabric_version", "0.92.2+1.20.1")},
    "26.1.2": {"neoforge": ("neo_version", "26.1.2.125"), "forge": ("forge_version", "64.1.6"), "fabric": ("fabric_version", "0.155.3+26.1.2")},
}
IGNORE = shutil.ignore_patterns("build", "run", ".gradle", "*.log", "libs", "devlibs", ".idea")


def main(old, new, shared_old, shared_new):
    if not (ROOT / shared_new).exists():
        shutil.copytree(ROOT / shared_old, ROOT / shared_new)
    for loader in ("neoforge", "forge", "fabric"):
        src, dst = ROOT / f"{loader}-{old}", ROOT / f"{loader}-{new}"
        if dst.exists():
            continue
        shutil.copytree(src, dst, ignore=IGNORE)
        if (src / "libs").exists():
            shutil.copytree(src / "libs", dst / "libs")
        for path in dst.rglob("*"):
            if path.is_file() and path.suffix in (".gradle", ".properties", ".toml", ".json", ".java", ".mcmeta"):
                text = path.read_text(encoding="utf-8")
                text = text.replace(shared_old, shared_new).replace(f"26.3-{loader}", f"{new}-{loader}")
                text = text.replace(f"{loader}-{old}", f"{loader}-{new}")
                path.write_text(text, encoding="utf-8", newline="\n")
        props = dst / "gradle.properties"
        text = props.read_text(encoding="utf-8")
        text = re.sub(r"minecraft_version=.*", f"minecraft_version={new}", text)
        key, value = LOADERS[new][loader]
        text = re.sub(rf"{key}=.*", f"{key}={value}", text)
        if loader == "neoforge":
            text = re.sub(r"minecraft_version_range=.*", f"minecraft_version_range=[{new},26.9)", text)
            text = re.sub(r"neo_version_range=.*", f"neo_version_range=[{value},)", text)
        props.write_text(text, encoding="utf-8", newline="\n")
        print("made", dst.name)


main(*sys.argv[1:5])
