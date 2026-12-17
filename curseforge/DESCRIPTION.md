![Arc Driller](https://raw.githubusercontent.com/ItMeCasey/ArcDriller/main/branding/banners/banner.png)

[![Discord](https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white)](https://discord.gg/HB7KVBDSmB) [![Wiki](https://img.shields.io/badge/Wiki-Read-2ea44f)](https://itmecasey.com/wiki/arcdriller/)

**A handheld drill that mines with an electric arc, pulls the drops back to you, and recharges in its own docking station.**

Build the drill from parts on the Assembly Table, charge it from your power setup, and fit augment chips until one squeeze of the trigger clears a wall. The beam grows with the drill: wider and taller cuts arc over the whole face.

Docs and the numbers: [itmecasey.com/wiki/arcdriller](https://itmecasey.com/wiki/arcdriller/)

![Features](https://raw.githubusercontent.com/ItMeCasey/ArcDriller/main/branding/banners/h_features.png)

- **The drill:** hold use on a block. The arc breaks it and a plasma stream carries the drops into your inventory.
- **Arc Generator:** burns any furnace fuel into FE and fills what stands next to it. It takes Capacity, Speed and Efficiency chips, to hold more, make power faster and get more from each fuel.
- **Charging Station:** takes Forge Energy (FE) from other mods and fills the docked drill. A gauge and lamps show the charge.
- **Arc Wireless Charger:** a tesla coil that charges the armor, tools and Battery Packs of every player in range. Range, Capacity, Speed and Efficiency chips, plus a Parallel chip that charges up to five items at once. A settings tab sets what charges first and holds a blacklist.
- **Assembly Table:** a Build tab with every part, and an Upgrade tab with the drill in the middle and a slot for each chip.
- **Ten augments:** you can see them on the drill, in your hand, in the dock and on the table.
- **Battery Packs:** four tiers, from 25,000,000 to 500,000,000 FE. Carry one and the drill tops itself up while you mine.
- **Drill settings** (sneak and use): Safe Mining, sound volume, cut size, and a filter that voids or keeps up to nine items.
- **Safe Mining:** on by default, so chests and machines are left alone.

![Arc Wireless Charger](https://raw.githubusercontent.com/ItMeCasey/ArcDriller/main/gallery/wireless_charger.png)

![How it works](https://raw.githubusercontent.com/ItMeCasey/ArcDriller/main/branding/banners/h_how.png)

1. Craft an Assembly Table, a Charging Station and an Arc Generator.
2. Build the parts on the table, then the Arc Drill.
3. Feed the generator fuel and set it beside the Charging Station, then right-click the station with the drill to dock it.
4. Mine. Recharge at the dock, or carry Battery Packs.
5. Build augment chips and fit them on the Upgrade tab. A stack of chips in a slot is that augment's level.

![Augments](https://raw.githubusercontent.com/ItMeCasey/ArcDriller/main/branding/banners/h_augments.png)

| Augment | What it does | Highest level |
|---|---|---|
| Speed | Breaks faster, for more energy | 30% of the break time |
| Fortune | Fortune on everything mined | Fortune V |
| Capacity | Holds more energy | 50,000,000 FE |
| Efficiency | Uses less energy | 50% less |
| Range | Reaches farther | 20 blocks |
| Width and Height | Cuts a bigger face | 7 blocks each |
| Depth | Cuts further into the wall | 8 blocks |
| Silk Touch | Returns the block itself; not with Fortune | one level |
| Auto-smelt | Returns ores as ingots | one level |

![Compatibility](https://raw.githubusercontent.com/ItMeCasey/ArcDriller/main/branding/banners/h_compat.png)

| Minecraft | NeoForge | Forge | Fabric |
|---|---|---|---|
| 26.4 | yes | yes | yes |
| 26.3 | yes | yes | yes |
| 26.2 | yes | yes | yes |
| 26.1.2 | yes | yes | yes |
| 1.21.1 | yes | yes | yes |
| 1.20.1 | | yes | yes |

Requires [Barely Core](https://www.curseforge.com/minecraft/mc-mods/barely-core). Fabric also needs Fabric API.

Optional, where that mod has a build for your version and loader: Assembly Table recipes in **JEI** (every build), **BEI** (NeoForge and Forge) and **REI** (NeoForge, 26.1.2 to 26.3 and 1.21.1), the docked drill in **SMWTI** (NeoForge and Forge) and **Jade** (NeoForge, 26.1.2 to 26.3 and 1.21.1), and an `ArcDriller` global for **ModJS** scripts. Assembly recipes are datapack JSON.

![FAQ](https://raw.githubusercontent.com/ItMeCasey/ArcDriller/main/branding/banners/h_faq.png)

**Where does the power come from?** The Arc Generator, or any mod that makes FE.

**What can it break?** Whatever a diamond pickaxe can mine, obsidian included. Never bedrock.

**Does protection work?** Every block of a cut goes through the normal block break check.

**Source and issues:** [github.com/ItMeCasey/ArcDriller](https://github.com/ItMeCasey/ArcDriller)
