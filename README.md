# Vampirism Additions

[![Required: Vampirism](https://media.forgecdn.net/attachments/description/1073052/description_2a70e822-341c-49b2-ba95-866fce8c8836.png)](https://www.curseforge.com/minecraft/mc-mods/vampirism-become-a-vampire)

An addon for **Vampirism** that ports classic features from older versions and newer mechanics/content into modern Minecraft, expanding the vampire experience with wings, boss fights, structures, decor, items, and UI improvements.

## Supported Platforms

- **Minecraft 1.20.1** (Forge)
- **Minecraft 1.21.1** (NeoForge)

## Key Features

- **Dracula's Wings & Wings Reborn styles:** Backported flat bat wings from Vampirism 26.x plus alternate Wings Reborn styles with flight mechanics, flap audio, and toggle/flight keybinds.
- **Dracula Boss (3 Phases):** Full backport of the 3-phase Dracula boss fight from Vampirism 26.1.2, including AI behaviors, flying swords, flying needles, blood projectiles, blood siphon beams, volumetric raymarched Mist Form shader, boss bar overlay, sounds, and spawn egg.
- **Classic & New Mechanics:**
  - Vampire Level 15 progression (ritual using Pure Blood 6/5, End Altar Pillar, and Vampire Cloak requirement)
  - Blood Moon nocturnal event with configurable chance & effect multiplier
  - Weak Vampire Fang (dropped by converted villagers; 35-minute Sanguinare infection)
  - Leech Sword with 3D Blockbench model and vampire dungeon loot integration
  - Pure Blood 6/5 with custom royal amethyst-and-gold vial texture
  - Blood Burger (restores 5 blood to vampires; inflicts Toxicant on humans)
  - Altar of Sacrifice (grants Speed, Blood Saturation, and full Sunscreen VI aura)
  - Drinkable Blood fluid blocks & Chalice
  - Change Weather vampire skill & action
- **Decor & Equipment:**
  - 16 Colored Vampire Cloaks with 3D model
  - 16 Colored Candle Sticks, Candelabras, and Chandeliers
  - Updated Chandelier model from Vampirism 26.1.2
  - Vampire Soul Lantern & Blood-Infused Refined Iron Block
- **UI & Customization (1.21.1):**
  - Backported Vampirism 26.1.2 Appearance Screen with 9-slice layout and Lord Titles tooltip table
  - Interactive 8×8 Face Editor (toggle/reposition vampire eyes and fangs, glowing eyes, wing style switcher)
  - Custom 9×9 Blood Bar HUD drop sprites
- **Structures (command-only for now):**
  - Vampire Castles (`/place structure vampirism_additions:vampire_castle_1`, `_2`, `_3`) with walled town grounds and balanced loot tables (`castle_town` for grounds, `vampire_dungeon` for inner vault chests)
- **JEI / JER Integration:** Proper converted villager drop display for Weak Vampire Fang.

## Commands

- `/vadditions wings <1|2|3>` — Switch wing style
- `/vadditions bloodmoon <start|stop|status|chance|ratio>` — Manage Blood Moon event
- `/place structure vampirism_additions:vampire_castle_1` (or `_2`, `_3`) — Place Vampire Castle structures

## Building

Requires **JDK 21**:

```bash
./gradlew buildAll --no-daemon
```

Outputs are generated in:
- `build/libs/` (Forge 1.20.1)
- `neoforge-1.21.1/build/libs/` (NeoForge 1.21.1)

## Credits & Licenses

This mod is licensed under the **GNU Lesser General Public License v3.0 (LGPL-3.0)** — see [LICENSE.txt](LICENSE.txt).

- **Vampirism (Teamlapen):**
  - Source code portions and ports (e.g., Dracula's Wings, Dracula boss, appearance screen, classic mechanics) are used under **LGPL-3.0**.
  - Select textures and models (classic items, chandelier model, Dracula's Wings, Pure Blood 6 base, GUI sprites) are used under the **Vampirism Asset License v1.0** (non-commercial use and remixing in Vampirism addon mods with attribution).
  - Repository: https://github.com/Teamlapen/Vampirism
- **Wings (Paul Fulham / pau101):**
  - Wing textures, skill icon, Avian & Insectoid wing models, and flight physics: **MIT License** — Copyright © 2018 Paul Fulham.
  - Repository: https://github.com/pau101/Wings
- **Bloodmoon (Foufakirby):**
  - Blood Moon nocturnal event mechanics and buff scaling: **MIT License** — Copyright © Foufakirby.
- **Farmer's Delight (vectorwing):**
  - The Blood Burger texture silhouette/shading is inspired by and remixed from Farmer's Delight's hamburger art style.
  - Repository: https://github.com/vectorwing/FarmersDelight

> *Requires [Vampirism](https://www.curseforge.com/minecraft/mc-mods/vampirism-become-a-vampire) to be installed.*
