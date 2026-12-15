#!/usr/bin/env python3
"""Uploads the Arc Driller jar to CurseForge. The token is read from CURSEFORGE_TOKEN and never printed. Standard library only."""
import argparse
import json
import os
import sys
import urllib.error
import urllib.request
import uuid
from pathlib import Path

# The CurseForge project id; 0 until the project exists.
PROJECT_ID = 0
API = "https://minecraft.curseforge.com/api"
GAME_VERSIONS = ("26.3", "NeoForge", "Client", "Server", "Java 25")


def request(url, data=None, headers=None):
    token = os.environ.get("CURSEFORGE_TOKEN", "")
    if not token:
        sys.exit("CURSEFORGE_TOKEN is not set")
    req = urllib.request.Request(url, data=data, headers={"X-Api-Token": token, **(headers or {})})
    try:
        with urllib.request.urlopen(req, timeout=120) as response:
            return json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as error:
        sys.exit(f"CurseForge answered {error.code} for {url}: {error.read().decode('utf-8', 'replace')[:500]}")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--jar", type=Path, required=True)
    parser.add_argument("--version", required=True)
    parser.add_argument("--changelog-file", type=Path, required=True)
    parser.add_argument("--release-type", default="beta", choices=("alpha", "beta", "release"))
    parser.add_argument("--dry-run", action="store_true")
    args = parser.parse_args()

    known = request(f"{API}/game/versions")
    ids = []
    for name in GAME_VERSIONS:
        matches = [v["id"] for v in known if v["name"] == name]
        if not matches:
            sys.exit(f"CurseForge has no game version named '{name}'")
        ids.append(matches[0])
    print(f"Arc Driller {args.version}: {args.jar.name}, game version ids {ids}, {args.release_type}")
    if args.dry_run:
        print("dry run: nothing uploaded")
        return
    if not PROJECT_ID:
        sys.exit("PROJECT_ID is 0: create the CurseForge project and put its id in this script first")

    metadata = json.dumps({
        "changelog": args.changelog_file.read_text(encoding="utf-8"),
        "changelogType": "markdown",
        "displayName": f"Arc Driller {args.version} (Minecraft 26.3 NeoForge)",
        "gameVersions": ids,
        "releaseType": args.release_type,
        "relations": {"projects": [{"slug": "barelycore", "type": "requiredDependency"}]},
    })
    boundary = uuid.uuid4().hex
    body = b"".join([
        f'--{boundary}\r\nContent-Disposition: form-data; name="metadata"\r\nContent-Type: application/json\r\n\r\n{metadata}\r\n'.encode("utf-8"),
        f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="{args.jar.name}"\r\nContent-Type: application/java-archive\r\n\r\n'.encode("utf-8"),
        args.jar.read_bytes(),
        f"\r\n--{boundary}--\r\n".encode("utf-8"),
    ])
    result = request(f"{API}/projects/{PROJECT_ID}/upload-file", data=body,
                     headers={"Content-Type": f"multipart/form-data; boundary={boundary}"})
    print(f"uploaded {args.jar.name} as file id {result.get('id')}")


if __name__ == "__main__":
    main()
