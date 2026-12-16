# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-15
Summary: Arc Driller is in beta on CurseForge for 17 builds: 26.4 at 2026.12.5, NeoForge and Forge 26.1.2 at 2026.12.3, and the rest at 2026.12.2.
Spend: ElevenLabs sound effects, 82 credits

## Foundation
- [x] Design plan and decisions written (w:1)
- [x] Local repository, license and readme (w:1)
- [x] GitHub repository (w:1)
- [x] NeoForge 26.3 module builds (w:2)
- [x] CI and release workflows (w:2)

## Core loop
- [x] Handheld drill with energy buffer, block breaking and item return (w:4)
- [x] Charging station block with FE input that charges the docked drill (w:4)
- [x] Component items and base recipes (w:2)
- [x] Arc Generator: burns furnace fuel, takes Capacity, Speed and Efficiency chips (w:4)

## Docking and upgrades
- [x] Drill and station models with docked display (w:4)
- [x] Assembly table block, model and recipe (w:2)
- [x] Assembly table screen: fit upgrades and build parts, on Barely Core (w:4)
- [x] Upgrade chips as items with their recipes, all ten augments (w:4)
- [x] Cyan lightning grows more intense with upgrade tier (w:2)
- [x] Upgrade chip icons for all ten augments (w:1)
- [x] Augment effects by tier: speed, fortune, capacity, range, cut size, efficiency, silk touch, auto-smelt (w:5)
- [x] Battery Packs, four tiers: carried, feed the drill, charged at the dock (w:3)
- [x] Augments and their tiers visible on the drill model (w:4)
- [x] Recipes and assembly table design, RECIPES.md (w:2)
- [x] Assembly table recipe type and the part, assembly and chip recipes (w:4)
- [x] 16 drill parts with icons, and the drill assembled from them on the assembly table (w:4)
- [x] Item filter and void toggle (w:2)
- [x] Drill settings page on shift + right-click, built with Barely Core: augments view, sound volume and mute, cut size (w:3)
- [x] Safe Mining switch in the drill settings page, on by default: the drill leaves chests, machines and other block entities alone (w:2)

## Beam and audio
- [x] Straight additive beam (w:2)
- [x] Sine plasma stream, lightning arcs and hotspots (w:5)
- [x] Returning items inside the stream (w:3)
- [x] Beam, charging and block pop sounds (w:1)
- [x] Assembly table sound played when something is built or an upgrade is fitted (w:1)

## Compatibility and tooling
- [x] BEI, JEI and REI (EMI has no 26.3 build) (w:3)
- [x] SMWTI and Jade info (w:2)
- [x] ModJS global with docs and tests (w:4)
- [x] KubeJS support: datapack recipes and a helper script; no 26.3 KubeJS build to run it against (w:2)
- [x] Addon support on 26.3: other handhelds can use the Assembly Table, Charging Station, chips and beam renderer (2026.12.6) (w:3)
- [~] Addon support on 1.21.1 and 1.20.1 (2026.12.8): code done, all five builds pass unit tests and self test locally; not committed or released, not checked in a client (w:3)

## Ports
- [x] Move to Barely Core 2026.12.3 (w:2)
- [x] Everything loader-neutral goes through Barely Core: registration, menus, messages, storage, tab, events, screens, tooltips (w:4)
- [x] NeoForge, Forge and Fabric 26.3: build, self test and client tour (w:4)
- [~] NeoForge, Forge and Fabric 26.4: all three build and pass the self test; released as 2026.12.5; client tour on NeoForge only (w:4)
- [~] Arc Wireless Charger with the Parallel chip and settings tab: on every version, self test passes on each; client check on NeoForge 26.3 only; not released (w:4)
- [x] NeoForge, Forge and Fabric 26.2: build, self test and client tour (w:3)
- [x] NeoForge, Forge and Fabric 26.1.2: build, self test and client tour (w:2)
- [x] NeoForge, Forge and Fabric 1.21.1 (w:4)
- [x] Forge and Fabric 1.20.1 (NeoForge 1.20.1 uses the Forge build) (w:4)
- [ ] Jade, REI and SMWTI where a build exists for the loader and version (Fabric has no BEI or SMWTI) (w:2)

## Testing and release
- [x] Unit tests (w:2)
- [x] Headless self test (w:3)
- [~] Client check with screenshots (w:2)
- [~] First CurseForge release live: 2026.12.1 uploaded as beta, under review (w:2)

## Documentation and branding
- [x] Branding and listing text (w:3)
- [x] Wiki built (w:3)
- [x] Wiki live (w:1)

## Arc Effects
- [x] Drill beam and returning items drawn by Arc Effects, NeoForge 26.3, on branch `arc-effects`, pixel-compared in game (w:3)
- [ ] The other loaders and versions (w:5)
