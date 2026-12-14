# Arc Driller: decisions

The full design is `laser_miner_mod_complete/MOD_PLAN.md`. This file records what was decided on top of it (2026-12-14).

- Name: Arc Driller. Mod id: `arcdriller`. Package: `com.itmecasey.arcdriller`.
- One sentence: a handheld laser drill that mines with an electric arc and recharges in its own docking station.
- First target: NeoForge 26.3. Other versions and loaders in the design are ported later.
- Layout: `common/` + `version-<mc>/` + `<loader>-<mc>/`, one jar per loader per version (replaces the Stonecutter suggestion).
- First release: handheld drill and charging station only. The block-mounted miner is later.
- Side: client and server. License: MIT.
- Energy: FE from other mods into the charging station; the mod adds no generator.
- Dependencies: none required. Optional: BEI, JEI, REI, EMI, SMWTI (or Jade), ModJS, KubeJS. Which have a 26.3 build is
  not checked yet.
- Beam by tier (Casey, 2026-12-14): as the drill goes up in upgrade tiers the cyan lightning gets more intense.
  To be built with the upgrades.
- Assembly table (Casey, 2026-12-14): a block where upgrades are fitted to the drill and parts are built.
  Upgrades are fitted only here; the charging station has no upgrade slots (decided 2026-12-14).
- Four augments added to the design's six (Casey, 2026-12-14):
  Efficiency (less FE per block; five tiers), Depth (cuts further into the wall per pass; five tiers),
  Silk Touch (returns the block itself; one tier; cannot be fitted with Fortune),
  Auto-smelt (ores return as ingots; one tier).
- Drill settings page (Casey, 2026-12-14): shift + right-click with the drill in hand opens it. It shows the fitted
  augments and upgrades and sets the drill's sound volume, including mute. Built with Barely Core.
- Art: the 16x16 item textures in `laser_miner_mod_complete/textures/item` are used as shipped; drill and station models
  are made from the mockups.
