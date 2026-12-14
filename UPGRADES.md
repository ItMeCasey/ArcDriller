# Upgrade tiers

The effects are built and read from the drill's data. The chips, the table screen and the settings page are not.

The bare drill: reach 6, cuts one block, holds 100,000 FE, 200 FE a block. A block takes its hardness x 6 ticks
(4 to 40): stone 9 ticks, deepslate 18.

| Augment | I | II | III | IV | V |
|---|---|---|---|---|---|
| Speed: break time | 80% | 65% | 50% | 40% | 30% |
| Speed: energy a block | +10% | +25% | +45% | +70% | +100% |
| Fortune level (energy +20% a tier) | 1 | 2 | 3 | 4 | 5 |
| Capacity, FE | 150,000 | 250,000 | 400,000 | 650,000 | 1,000,000 |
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
- The dock keeps charging at 500 FE a tick, so a Capacity V drill takes 100 seconds from empty.
