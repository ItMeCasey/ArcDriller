# Recipes and the Assembly Table

The items, the recipe type and the recipes are built; the table's screen is not, so nothing can be built on the table yet.
Until it is, the crafting table recipes of the two blocks, the eight first parts, the drill and the Battery Packs stay. Vanilla items are named plainly; **bold** items are Arc Driller's.

## The two blocks (vanilla crafting table)

| Block | Pattern | Key |
|---|---|---|
| **Assembly Table** | `CTC` / `IKI` / `I I` | C copper ingot, T crafting table, I iron ingot, K iron block |
| **Charging Station** | `C C` / `CBC` / `ISI` | C **Copper Coil**, B **Capacitor Bank Cell**, I iron ingot, S **Insulated Casing** |

The table uses only vanilla materials, because every part is built on it. The station needs parts, so it comes second.

## Parts (Assembly Table)

The first eight keep the amounts they have today and move from the crafting table to the Assembly Table.

| Part | Ingredients |
|---|---|
| **Copper Coil** | 8 copper ingot, 1 iron ingot |
| **Quartz Lens** | 4 quartz, 1 glass |
| **Insulated Casing** | 4 iron ingot, 4 brick |
| **Arc Exciter** | 2 **Copper Coil**, 2 redstone dust, 1 gold ingot, 2 iron ingot, 1 redstone block |
| **Flux Resonator** | 4 gold ingot, 4 redstone dust, 1 ender pearl |
| **Capacitor Bank Cell** | 4 iron ingot, 2 copper ingot, 2 redstone dust, 1 redstone block |
| **Singularity Lens** | 4 diamond, 4 eye of ender, 1 **Quartz Lens** |
| **Cryo Coil** | 8 blue ice, 1 **Copper Coil** |
| **Drill Chassis** | 6 iron ingot, 1 **Insulated Casing** |
| **Pistol Grip** | 2 iron ingot, 2 leather |
| **Trigger Assembly** | 1 iron ingot, 1 gold ingot, 1 tripwire hook |
| **Power Conduit** | 1 **Copper Coil**, 2 copper ingot, 1 redstone dust |
| **Control Board** | 2 copper ingot, 2 redstone dust, 1 gold ingot, 1 green dye |
| **Emitter Barrel** | 3 iron ingot, 2 copper ingot |
| **Focusing Prongs** | 3 iron ingot, 1 amethyst shard |
| **Battery Pack** | 4 iron ingot, 1 copper ingot, 2 redstone block |

## Assemblies and the drill (Assembly Table)

| Result | Ingredients |
|---|---|
| **Emitter Head** | **Emitter Barrel**, **Focusing Prongs**, **Arc Exciter**, **Quartz Lens** |
| **Grip Assembly** | **Pistol Grip**, **Trigger Assembly** |
| **Power Pack** | **Battery Pack**, **Capacitor Bank Cell**, **Power Conduit** |
| **Laser Drill** | **Drill Chassis**, **Emitter Head**, **Grip Assembly**, **Power Pack**, **Flux Resonator**, **Control Board** |

The drill comes out empty and is charged at the dock. Its crafting table recipe is removed.

## Upgrades (Assembly Table)

Tier I is a **Control Board** plus 4 redstone dust plus the augment's own ingredient. Each later tier is the previous
chip, the tier's material, and the augment's ingredient again.

| Tier | Tier material |
|---|---|
| I | **Control Board**, 4 redstone dust |
| II | previous chip, 4 gold ingot |
| III | previous chip, 2 diamond, **Capacitor Bank Cell** |
| IV | previous chip, 4 diamond, **Cryo Coil** |
| V | previous chip, netherite ingot, **Singularity Lens** |

| Augment (tiers I to V) | Own ingredient, added at every tier |
|---|---|
| Speed | 2 **Copper Coil** |
| Fortune | 1 lapis block |
| Capacity | 1 **Battery Pack** |
| Range | 1 **Quartz Lens** |
| Width | 1 **Focusing Prongs**, 1 piston |
| Height | 1 **Focusing Prongs**, 1 sticky piston |
| Depth | 1 **Emitter Barrel** |
| Efficiency | 2 **Power Conduit** |

| One-tier augment | Ingredients |
|---|---|
| Silk Touch | **Control Board**, **Quartz Lens**, 4 feather, 2 emerald |
| Auto-smelt | **Control Board**, blast furnace, 2 blaze rod, 2 magma cream |

## The Assembly Table recipe type

`arcdriller:assembly`, plain datapack JSON, so packs and scripts can add, change and remove recipes. Up to six
different ingredients, each with a count. No shape.

```json
{
  "type": "arcdriller:assembly",
  "category": "part",
  "ingredients": [
    { "ingredient": "minecraft:copper_ingot", "count": 8 },
    { "ingredient": "minecraft:iron_ingot", "count": 1 }
  ],
  "result": { "id": "arcdriller:copper_coil", "count": 1 }
}
```

Categories: `part`, `assembly`, `drill`, `upgrade`.

## Using the table

The screen is built with Barely Core. It has two tabs.

**Build** (parts, assemblies, the drill, upgrade chips)
1. The list on the left shows every assembly recipe, grouped by category.
2. Picking one shows each ingredient as have / need.
3. **Build** takes the ingredients from your inventory and gives you the result. The table's sound plays.

Nothing has to be laid out by hand. The server checks the ingredients again before taking them.

**Upgrade** (fitting chips to the drill)
1. Put the drill in the drill slot. A larger view of it sits in the middle.
2. Around it are ten augment slots, one per augment, placed like the parts they change on the drill.
3. Dropping a chip into its slot fits it. The drill's model and beam change at once.
4. Taking the chip out removes the upgrade and gives the chip back.

Rules:
- A slot holds one chip of any tier. Swapping in a higher tier returns the old one.
- Tiers are gated by crafting only: a tier V chip was built from the tier IV chip.
- Silk Touch and Fortune exclude each other: with one fitted, the other slot refuses.
- The fitted chips are stored on the drill, so they stay with it everywhere.
- Lowering Capacity trims the stored charge to the new size.
- Closing the screen gives the drill back. The table keeps nothing.

## What building this needs

- Items for the eight new parts, three assemblies and the chips (the chips share the icons already cut).
- The recipe type, the table menu, and the augment data on the drill.
- Recipe viewer pages (BEI, JEI, REI, EMI) for the assembly category and ModJS support, then KubeJS.
- Tier effects: see UPGRADES.md.

## Battery Pack as a carried battery

Built: the Battery Pack part is also the battery a drill draws from (see UPGRADES.md). Shape ` I ` / `RCR` / `III`: 4 iron
ingot (I), 2 redstone block (R), 1 copper ingot (C).
