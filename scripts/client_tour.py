"""Runs the dev screenshot tour on a real client, hidden and muted, and leaves the frames in <build>/run/screenshots.

The client runs through the studio's isolated launcher (its own hidden Windows desktop) and quits by itself when the tour ends.
"""
import os
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
# the build to run: set ARCDRILLER_BUILD, for example forge-26.3 (default neoforge-26.3)
FOLDER = ROOT / os.environ.get("ARCDRILLER_BUILD", "neoforge-26.3")
ISOLATED = (__import__("os").path.expanduser("~") + '\\.claude\\tools\\launch-isolated.ps1')
DESKTOP = "ADTest"
LOG = Path(os.environ["LOCALAPPDATA"]) / "launch-isolated" / f"{DESKTOP}.log"
GRADLE = ('"C:\\Program Files\\Git\\usr\\bin\\bash.exe" ' + __import__("os").path.expanduser("~").replace("\\", "/") + '/.claude/tools/gradle-slot.sh ./gradlew')


def launcher(*args):
    subprocess.run(["powershell", "-NoProfile", "-File", ISOLATED, "-Desktop", DESKTOP, "-WorkDir", str(ROOT), *args],
                   stdout=subprocess.DEVNULL, check=False)


# "python client_tour.py jei" (or bei, rei) pictures the recipe viewer pages instead of running the tour
VIEWER = sys.argv[1] if len(sys.argv) > 1 else ""
setting = f"ARCDRILLER_VIEWER={VIEWER}" if VIEWER else "ARCDRILLER_SHOTS=1"
# a second argument adds mods to the run, e.g. "ui smwti"
MODS = sys.argv[2] if len(sys.argv) > 2 else VIEWER
mods = f" -PdevMods={MODS}" if MODS else ""
command = f'cd /d "{FOLDER}" && set "{setting}"&& {GRADLE} runClient -PdevTools{mods} --no-daemon'
if LOG.exists():
    LOG.unlink()
launcher("-Run", "-RunDir", str(FOLDER / "run"), "-Command", command)
result = 1
try:
    deadline = time.time() + 1800
    while time.time() < deadline:
        time.sleep(3)
        text = LOG.read_text(encoding="utf-8", errors="replace") if LOG.exists() else ""
        if "ARCDRILLER-SHOTS done" in text:
            result = 0
            time.sleep(10)
            break
        if "BUILD FAILED" in text or "BUILD SUCCESSFUL" in text:
            break
finally:
    launcher("-Kill")
text = LOG.read_text(encoding="utf-8", errors="replace") if LOG.exists() else ""
for line in text.splitlines():
    if any(key in line for key in ("ARCDRILLER-SHOTS done", "Exception", "Missing", "Unable to load", "FAILED", "error:")):
        print(line[:220])
print("frames:", len(list((FOLDER / "run" / "screenshots").glob("arcdriller_*.png"))), "exit", result)
sys.exit(result)
