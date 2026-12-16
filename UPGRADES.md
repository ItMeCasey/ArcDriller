# Upgrade tiers

Chips are fitted on the Assembly Table's Upgrade tab.

The bare drill: reach 6, cuts one block, holds 1,000,000 FE, 200 FE a block. A block takes its hardness x 6 ticks
(4 to 40): stone 9 ticks, deepslate 18.

| Augment | I | II | III | IV | V |
|---|---|---|---|---|---|
| Speed: break time | 80% | 65% | 50% | 40% | 30% |
| Speed: energy a block | +10% | +25% | +45% | +70% | +100% |
| Fortune level (energy +20% a tier) | 1 | 2 | 3 | 4 | 5 |
| Capacity, FE | 2,500,000 | 5,000,000 | 10,000,000 | 25,000,000 | 50,000,000 |
| Range, blocks | 8 | 10 | 12 | 16 | 20 |
| Width, blocks | 2 | 3 | 4 | 5 | 7 |
| Height, blocks | 2 | 3 | 4 | 5 | 7 |
| Depth, blocks | 2 | 3 | 4 | 6 | 8 |
| Efficiency: energy saved | 10% | 20% | 30% | 40% | 50% |

Silk Touch and Auto-smelt: +50% energy each.

## How they combine

- Energy percentages multiply. Every block broken is paid for.
- A large cut takes the targeted block's time x (1 + extra blocks / 32), then Speed applies. Never under 2 ticks.
  The biggest cut (7 x 7 x 8, 392 blocks) takes about 6 seconds in stone, about 2 with Speed V.
- The cut is centered on the targeted block and goes away from the player. An even size adds its extra block to the
  right, or above.
- Blocks the drill cannot break are left standing. It stops when the energy runs out.
- The settings page (shift + use with the drill) can turn Width, Height and Depth down without removing the chip.
- The dock charges at 100,000 FE a tick, so a Capacity V drill takes about 25 seconds from empty, if the power keeps up.

## Battery Packs

Carried items. While a drill is drilling it tops itself up from any battery pack in the inventory, up to 100,000 FE a tick.
The Charging Station charges one in its cradle the same way it charges a drill. The station holds 10,000,000 FE and takes in
100,000 FE/tick.

| Tier | FE | Made from |
|---|---|---|
| I | 25,000,000 | 4 iron ingot, 2 redstone block, 1 copper ingot |
| II | 75,000,000 | Battery Pack I, 4 gold ingot |
| III | 200,000,000 | Battery Pack II, 4 diamond |
| IV | 500,000,000 | Battery Pack III, 2 netherite ingot |

Upgrading a pack keeps its charge.

## Arc Generator

Burns any furnace fuel and hands up to 100,000 FE a tick to the blocks around it. Chips go in its own three slots.
Coal, 1600 furnace ticks, gives 160,000 FE bare. A lava bucket leaves the bucket. It stops while it is full.

| Chip | 0 | I | II | III | IV | V |
|---|---|---|---|---|---|---|
| Speed: FE made a tick | 500 | 1,000 | 2,000 | 3,000 | 4,000 | 5,000 |
| Capacity: FE stored | 1,000,000 | 2,500,000 | 5,000,000 | 10,000,000 | 25,000,000 | 50,000,000 |
| Efficiency: FE a furnace tick | 100 | 120 | 140 | 160 | 180 | 200 |

Recipe (crafting table): iron ingots in the corners, redstone above and below, copper ingots left and right, a furnace
in the middle.

## Arc Wireless Charger

Charges the items of every player in range: armor first (worn first), then weapons and Arc tools, then Battery Packs, then
anything else that takes FE. Arc items charge from anywhere in the inventory; another mod's item charges while it is held.
It takes in up to 100,000 FE/tick. Chips go in its own five slots. Built on the Assembly Table.

| Chip | 0 | I | II | III | IV | V |
|---|---|---|---|---|---|---|
| Range: blocks | 8 | 12 | 16 | 24 | 32 | 48 |
| Capacity: FE stored | 5,000,000 | 10,000,000 | 25,000,000 | 50,000,000 | 100,000,000 | 250,000,000 |
| Speed: FE a tick into each item | 5,000 | 10,000 | 25,000 | 50,000 | 75,000 | 100,000 |
| Efficiency: FE lost in the air | 25% | 20% | 15% | 10% | 5% | 0% |
| Parallel: items at once, per player | 1 | 2 | 3 | 4 | 5 | |

The charger's Settings tab changes the order of the four kinds, and holds a blacklist of up to nine items it never charges.
