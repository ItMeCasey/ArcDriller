# Upgrade tiers

The effects are built and read from the drill's data. The chips, the table screen and the settings page are not.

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
- The settings page can turn Width, Height and Depth down without removing the chip.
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
