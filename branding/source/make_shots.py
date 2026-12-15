"""Cuts the in-game frames the gallery sheets use into branding/shots.

Frames come from `python scripts/client_tour.py` (beam and machines) and `python scripts/client_tour.py ui` (screens).
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
FRAMES = ROOT / "neoforge-26.3/run/screenshots"
OUT = ROOT / "branding/shots"

# name: (left, top, right, bottom) in a 1600x900 frame, clear of the hotbar
SCENE = (200, 0, 1600, 788)
SHOTS = {
    "cut_5": (260, 40, 1600, 794), "first_person_day_3": SCENE, "cut_side_5": (0, 0, 1280, 720),
    "dock_charging_2": (320, 130, 1280, 670), "machines": (320, 130, 1280, 670), "aug_all_5": (320, 180, 1280, 720),
    "dock_battery_4": (320, 130, 1280, 670), "generator_lit": (320, 130, 1280, 670),
    "screen_table_build": (624, 216, 976, 684), "screen_table_upgrade": (624, 216, 976, 684),
    "screen_settings": (624, 218, 976, 682), "screen_generator": (624, 284, 976, 616),
}

OUT.mkdir(parents=True, exist_ok=True)
for name, box in SHOTS.items():
    with Image.open(FRAMES / f"arcdriller_{name}.png") as frame:
        assert frame.size == (1600, 900), f"{name} is {frame.size}"
        frame.convert("RGB").crop(box).save(OUT / f"{name}.png", optimize=True)
    print("wrote", name)
