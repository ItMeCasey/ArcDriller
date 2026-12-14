# Laser Miner & Charging Station Mod — Development Plan

## 1. Concept & Core Loop
A mid-to-late-game Minecraft tech mod featuring a **handheld Laser Drill** and a matching **Charging Station Dock**.
- **Forward Electric Arc (Cyan/White):** Actively arcs forward from the emitter tip to fracture blocks.
- **Return Plasma Stream (Red/Magenta):** Flows backward from the broken block into the drill/machine as a glowing tractor beam carrying mined item drops.
- **Docking Charger:** The handheld drill physically docks into the Charging Station's recessed cradle to recharge and display live energy transfer.

---

## 2. Target Loaders & Versions
| Era | Versions | Loaders | Java | Rendering Architecture |
| :--- | :--- | :--- | :--- | :--- |
| **Legacy Modern** | `1.20.1` | Forge, Fabric | Java 17 | Classic `BlockEntityRenderer` + `RenderType.create` |
| **Transition** | `1.21.1` | Forge, Fabric, NeoForge | Java 21 | Classic BER + Data Components & `Codec` serialization |
| **RenderState Era** | `26.1.2`, `26.2` | Forge, Fabric, NeoForge | Java 25 | `RenderState` + `Submit` pattern, updated lightmap |
| **Pipeline Era** | `26.3`, `26.4` | Forge, Fabric, NeoForge | Java 25 | `RenderPass` / `RenderPipeline` (Vulkan-ready shaders & optional OIT) |

### Recommended Architecture
Use a **multi-version, multi-loader monorepo** (e.g., **Stonecutter**):
- **`common/`**: Pure Java beam geometry generator (`IBeamVertexGenerator`), sine-wave ribbon math, midpoint-displacement lightning arcs, mining area scanner, upgrade tier formulas, and base `BaseEnergyMachineBlockEntity` logic.
- **`platform/` adapters**: Thin `PlatformHelper` implementations wrapping Energy (`IEnergyStorage` on Forge/NeoForge, Team Reborn Energy on Fabric) and Item Transfer (`IItemHandler` / Fabric Transfer API).
- **`render/` adapters**: Thin `IBeamSubmitter` interface per rendering era (`1.20.1`/`1.21.1`, `26.1.2`/`26.2`, `26.3`/`26.4`).

---

## 3. Beam Graphics Implementation (3-Layer Additive VFX)
1. **Additive Blending:** Use `ADDITIVE_TRANSPARENCY` (`SRC_ALPHA`, `ONE`), `depthMask(false)`, `NO_CULL`, and `LightTexture.FULL_BRIGHT` (`0xF000F0`) so beams glow brightly in dark caves.
2. **Layer 1 — Red/Magenta Wavy Stream (Return Path):**
   - Crossed quad strips (90° apart) displaced by a flowing sine wave:
     ```java
     float wave = Mth.sin(t * frequency - gameTime * speed) * amplitude;
     ```
   - Scroll UVs backward toward the miner/drill to convey suction/return motion.
   - Add a slightly wider, dimmer purple/magenta halo ribbon behind it for soft bloom.
3. **Layer 2 — Cyan/White Electric Arc (Breaking Line):**
   - Procedural jagged polyline using **Midpoint Displacement**, regenerated every 2–3 ticks.
   - Render camera-facing billboard quads with a soft radial cyan glow at 1–2 arc intersections and on the target block face.
4. **Layer 3 — Returning Items Inside the Stream:**
   - Track `{ItemStack stack, float progress}` on the client.
   - Lerp items from the broken block back to the emitter along the same sine-wave curve while spinning and scaling down slightly.
5. **Render Bounds:** Override `shouldRenderOffScreen()` to `true` and expand `getRenderBoundingBox()` to cover the full beam length.

---

## 4. Prerequisite Components (Easy → Hard)
| Tier | Component | Role |
| :--- | :--- | :--- |
| **Easy** | Copper Coil | Early Charging Station internals and low-tier capacitors |
| **Easy** | Quartz Focusing Lens | Basic beam-shaping optic for starter Laser Drill |
| **Easy** | Insulated Casing | Structural housing for both machines |
| **Medium** | Arc Exciter | High-voltage emitter generating the cyan electric line |
| **Medium** | Flux Resonator | Plasma core generating the red/magenta tractor-return stream |
| **Medium** | Capacitor Bank Cell | High burst power cell for Charging Station & high-tier upgrades |
| **Hard** | Singularity Phase Lens | Precision optic required for wide/deep beams & high Fortune |
| **Hard** | Cryo-Coil | Superconducting core preventing thermal runaway at Tier 4–5 |

---

## 5. Sequential 5-Tier Upgrade Ladder
Every upgrade type has **5 sequential tiers**, where **Tier N requires Tier N-1** in its crafting recipe (plus escalating material/component costs and FE/t draw):
- **Speed (T1–T5):** Reduces ticks required per block break / increases FE/t charge transfer rate.
- **Fortune (T1–T5):** Applies escalating Fortune loot modifiers to broken blocks.
- **Capacity (T1–T5):** Expands internal FE energy buffer and output storage capacity.
- **Range (T1–T5):** Extends forward beam reach (and wireless charging aura radius).
- **Width (T1–T5):** Expands horizontal cross-section of the mining cut.
- **Height (T1–T5):** Expands vertical cross-section of the mining cut.

### Quality-of-Life & Balance Additions
- **In-place upgrade swapping** or clear tooltip indicators showing the required previous tier.
- **Power/Thermal Curve:** Steep FE/t cost scaling on higher Speed, Range, Width, and Height tiers.
- **Item Filter / Void Toggle:** Whitelist/blacklist or trash mode for bulk stone/cobblestone/deepslate.
- **Visual Scaling by Tier:** Wider red stream for Width/Height, extra cyan arc hotspots for Range, richer crimson/violet/gold plasma tints for Fortune.

---

## 6. Included Graphics Manifest
- `graphics/reference_beam.png` — Original target beam VFX reference (cyan electric arc + red/magenta plasma wave).
- `graphics/handheld_drill_and_charger_mockup.png` — Blockbench concept mockup of the **handheld Laser Drill** and its matching **Charging Station dock**.
- `graphics/mounted_miner_and_charger_mockup.png` — Blockbench concept mockup of the block-mounted Laser Miner variant and dock.
- `graphics/items_sheet_16x16_strict.png` — Strict chunky **16x16 pixel art** 4x4 sprite sheet (transparent background) for all 8 components and 8 upgrade chips.
- `graphics/items_sheet_detailed_alt.png` — Earlier higher-detail 4x4 sprite sheet kept for reference.

### 16x16 Sprite Sheet Layout (`graphics/items_sheet_16x16_strict.png`)
- **Row 1 (Early/Mid Components):** Copper Coil · Quartz Lens · Insulated Casing · Arc Exciter
- **Row 2 (Mid/Late Components):** Flux Resonator · Capacitor Bank Cell · Singularity Lens · Cryo-Coil
- **Row 3 (Speed & Fortune Upgrades):** Speed (T1–T2) · Speed (T3–T5) · Fortune (T1–T2) · Fortune (T3–T5)
- **Row 4 (Power & Area Upgrades):** Capacity · Range · Width · Height

---

## 7. Recommended Development Roadmap
1. **Milestone 1 (Core Loop):** Build the handheld Laser Drill item, Charging Station block, basic FE buffer, and server-side block breaking + item return on a single target version (`NeoForge 1.21.1` or `26.3`).
2. **Milestone 2 (Docking & Upgrades):** Implement the Blockbench docking animation/cradle, GUI upgrade slots, prerequisite components, and sequential 5-tier upgrade recipes.
3. **Milestone 3 (Basic Beam Renderer):** Add `IBeamVertexGenerator` in `common/` and draw a straight additive-blended red quad to validate coordinate math and bounding boxes.
4. **Milestone 4 (Full VFX & Audio):** Add sine-wave vertex displacement, scrolling UVs, midpoint-displacement cyan lightning arcs, hotspot billboards, returning item animations, and crackling laser audio.
5. **Milestone 5 (Multi-Version Porting):** Roll out `PlatformHelper` and `IBeamSubmitter` adapters across `Fabric 26.x`, `Forge 26.x`, `1.21.1`, and `1.20.1`.
