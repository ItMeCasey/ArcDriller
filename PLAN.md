# Arc Driller: decisions

The full design is `laser_miner_mod_complete/MOD_PLAN.md`. This file records what was decided on top of it (2026-12-14).

- Name: Arc Driller. Mod id: `arcdriller`. Package: `com.itmecasey.arcdriller`.
- One sentence: a handheld laser drill that mines with an electric arc and recharges in its own docking station.
- First target: NeoForge 26.3. Other versions and loaders in the design are ported later.
- Layout: `common/` + `version-<mc>/` + `<loader>-<mc>/`, one jar per loader per version (replaces the Stonecutter suggestion).
- First release: handheld drill and charging station only. The block-mounted miner is later.
- Side: client and server. License: MIT.
- Energy: FE from other mods, or from the Arc Generator (added 2026-12-14): it burns any furnace fuel, takes the Capacity,
  Speed and Efficiency chips and fills the blocks next to it.
- Dependencies: Barely Core (required, added 2026-12-14; move to v2 when it is published). Optional: BEI, JEI, REI, EMI, SMWTI (or Jade), ModJS, KubeJS. Which have a 26.3 build is
  not checked yet.
- Beam by tier (Casey, 2026-12-14): as the drill goes up in upgrade tiers the cyan lightning gets more intense.
  Built: a wide or tall cut adds bolts over its face, the red stream widens, and the bolts thicken with total tiers.
- Assembly table (Casey, 2026-12-14): a block where upgrades are fitted to the drill and parts are built.
  Upgrades are fitted only here; the charging station has no upgrade slots (decided 2026-12-14).
- Four augments added to the design's six (Casey, 2026-12-14):
  Efficiency (less FE per block; five tiers), Depth (cuts further into the wall per pass; five tiers),
  Silk Touch (returns the block itself; one tier; cannot be fitted with Fortune),
  Auto-smelt (ores return as ingots; one tier).
- Drill settings page (Casey, 2026-12-14): shift + right-click with the drill in hand opens it. It shows the fitted
  augments and upgrades and sets the drill's sound volume, including mute. Built with Barely Core.
- Augments show on the drill (Casey, 2026-12-14), in hand, in the dock and in the table's upgrade screen; overall size stays about the
  same. Speed: more, brighter copper coil rings. Fortune: chamber core red, violet, gold. Range: top sight and longer
  emitter rails. Width: side prongs at the muzzle. Height: top and bottom prongs. Depth: a lens before the emitter.
  Capacity: extra cells on the battery pack. Efficiency: frosty blue fins on the middle housing. Silk Touch: a
  silver-white muzzle collar. Auto-smelt: glowing orange vents. Five-tier parts change at tiers 1, 3 and 5, with small
  lights for the exact tier. Preview them by forcing them on before upgrades work.
- Drill parts (Casey, 2026-12-14): the 8 components in MOD_PLAN.md plus Drill Chassis, Pistol Grip, Trigger Assembly,
  Power Conduit, Control Board, Emitter Barrel, Focusing Prongs and Battery Pack. Built on the assembly table:
  emitter head (barrel, prongs, Arc Exciter, Quartz Lens), grip (pistol grip, trigger), power pack (battery pack,
  Capacitor Bank Cell, conduit), then the Laser Drill (chassis, those three, Flux Resonator, control board). Copper
  Coil and Insulated Casing go into the smaller parts; Singularity Lens and Cryo Coil are for high-tier upgrades.
- Chips (Casey, 2026-12-14): no tier pips and no tier items; one chip per augment, and the stack size is the level.
- Recipes and the assembly table design: see RECIPES.md.
- Art: the 16x16 item textures in `laser_miner_mod_complete/textures/item` are used as shipped; drill and station models
  are made from the mockups.
- Safe Mining (Casey, 2026-12-14): a slide switch in the drill settings page, on by default. On: the drill cannot break block
  entities (chests, machines and the like). Off: it can, and what they hold drops.
