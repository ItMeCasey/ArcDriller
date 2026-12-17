# Arc Driller

[![Discord](https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white)](https://discord.gg/HB7KVBDSmB)

A Minecraft tech mod: a handheld laser drill that breaks blocks with an electric arc and pulls the drops back in a plasma
stream, a charging station it docks into and a generator that burns furnace fuel.

First target: NeoForge 26.3. License: MIT.

## Build

In `neoforge-26.3` (Java 25):

    ./gradlew build
    ./gradlew test runGameTestServer -PdevTools

The self test ends with `SELFTEST DONE failures=0`. Gradle still reports the run as failed, because the test stops the
GameTest server itself, so read the log line rather than the exit code.

Needs [Barely Core](https://www.curseforge.com/minecraft/mc-mods/barely-core). The build takes it from the studio's private
Maven (`IMC_MAVEN_USER` and `IMC_MAVEN_PASSWORD`). BEI, JEI, REI, SMWTI, Jade, ModJS and KubeJS are optional.

`scripts/make_assets.py` writes the textures and JSON resources. [docs/scripting.md](docs/scripting.md) covers scripts,
[RECIPES.md](RECIPES.md) the recipes and [UPGRADES.md](UPGRADES.md) the augments.
