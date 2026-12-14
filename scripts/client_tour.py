"""Runs the dev screenshot tour on a real client, hidden and muted, and leaves the frames in neoforge-26.3/run/screenshots.

The client runs through the studio's isolated launcher (its own hidden Windows desktop) and quits by itself when the tour ends.
"""
import os
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FOLDER = ROOT / "neoforge-26.3"
ISOLATED = r"C:\Users\casey\.claude\tools\launch-isolated.ps1"
DESKTOP = "ADTest"
LOG = Path(os.environ["LOCALAPPDATA"]) / "launch-isolated" / f"{DESKTOP}.log"
GRADLE = r'"C:\Program Files\Git\usr\bin\bash.exe" /c/Users/casey/.claude/tools/gradle-slot.sh ./gradlew'


def launcher(*args):
    subprocess.run(["powershell", "-NoProfile", "-File", ISOLATED, "-Desktop", DESKTOP, "-WorkDir", str(ROOT), *args],
                   stdout=subprocess.DEVNULL, check=False)


command = f'cd /d "{FOLDER}" && set "ARCDRILLER_SHOTS=1"&& {GRADLE} runClient -PdevTools --no-daemon'
if LOG.exists():
    LOG.unlink()
launcher("-Run", "-RunDir", str(FOLDER / "run"), "-Command", command)
result = 1
try:
    deadline = time.time() + 480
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
