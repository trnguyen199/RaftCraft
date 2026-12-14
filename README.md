# RaftCraft

[![Minecraft Version](https://img.shields.io/badge/Minecraft-1.21.1-brightgreen?logo=minecraft)](https://www.minecraft.net/)
[![Mod Loaders](https://img.shields.io/badge/Mod%20Loaders-Fabric%20%7C%20Forge%20%7C%20NeoForge-blue)](#installation)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![CurseForge Downloads](https://img.shields.io/badge/CurseForge-Downloads-orange?logo=curseforge)](https://www.curseforge.com/minecraft/mc-mods/[CURSEFORGE_SLUG])
[![Discord](https://img.shields.io/badge/Discord-Join%20the%20community-5865F2?logo=discord)](https://discord.gg/YOUR_INVITE_CODE)

**RaftCraft** turns the open ocean into a survival challenge. Start with a small raft, collect drifting debris, keep your thirst under control, and explore new islands as you build a home on the waves.

## Features

- **Build and improve your raft** with raft planks, reinforced planks, sails, anchors, collection nets, and useful workstations.
- **Survive at sea** by collecting supplies with a Scrap Hook, purifying seawater, cooking food, and growing crops.
- **Watch your thirst**: drink fresh water or coconuts, and avoid drinking untreated seawater.
- **Defend your raft** from sharks with spears and reinforced construction.
- **Explore a changing ocean** with tropical islands, a pirate galleon, a lighthouse fortress, and an endgame sea-rig encounter.
- **Learn as you play** with the in-game Raft Survival Guide.

## Screenshots

<!-- Replace or supplement these screenshots with gameplay GIFs as the project grows. -->

| Raft survival | Ocean threats | New places to explore |
| --- | --- | --- |
| ![Starting raft and thirst HUD](curseforge_gallery/01_starter_raft_and_thirst_hud.png) | ![Great white shark](curseforge_gallery/03_great_white_shark.png) | ![Tropical sand island](curseforge_gallery/06_tropical_sand_island.png) |
| ![Water purifier and raft stations](curseforge_gallery/05_water_purifier_and_stations.png) | ![Grand pirate galleon](curseforge_gallery/08_grand_pirate_galleon.png) | ![Ancient sea rig boss](curseforge_gallery/10_ancient_sea_rig_boss.png) |

More screenshots are available in [`curseforge_gallery/`](curseforge_gallery/).

## Installation

The current source build targets **Minecraft 1.21.1** and **Java 21**. Install the matching Minecraft version and **one** of the supported mod loaders, then place the RaftCraft JAR for that loader in your `mods` folder.

| Loader | Required dependencies |
| --- | --- |
| Fabric | Fabric Loader 0.16.14 or newer and Fabric API (`0.116.18+1.21.1` for the configured build) |
| Forge | Forge 52.x for Minecraft 1.21.1 |
| NeoForge | NeoForge 21.1.x for Minecraft 1.21.1 |

For the intended starting experience, select the **Raft Survival** world preset when creating a new world.

Do not install more than one RaftCraft loader variant in the same game instance. Download the matching release from [GitHub Releases](https://github.com/trnguyen199/RaftCraft/releases) or CurseForge once the project page is available.

## Build from source

1. Install a Java 21 JDK.
2. Clone this repository.
3. Build all configured loader variants:

   ```sh
   ./gradlew build
   ```

   On Windows, use:

   ```bat
   gradlew.bat build
   ```

The Fabric, Forge, and NeoForge JARs are generated under their respective `*/build/libs/` directories.

## License

RaftCraft is distributed under the [MIT License](LICENSE).

## Community

Join the [RaftCraft Discord](https://discord.gg/YOUR_INVITE_CODE) to discuss the mod, share feedback, or get help. Replace `YOUR_INVITE_CODE` with the project's permanent invite before publishing this README.
