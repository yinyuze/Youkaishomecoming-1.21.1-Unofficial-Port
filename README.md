# Youkai's Homecoming (Unofficial Fabric Port for 1.21.1)

[![License](https://img.shields.io/badge/license-LGPL--2.1--only-blue.svg)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-green.svg)](https://www.minecraft.net/)
[![Fabric Loader](https://img.shields.io/badge/Fabric_Loader-0.19.3%2B-orange.svg)](https://fabricmc.net/)

An **unofficial Fabric port** of [Youkai's Homecoming](https://www.curseforge.com/minecraft/mc-mods/youkais-homecoming) for Minecraft 1.21.1, maintained by **yinyuze**. It is based on the same [unofficial NeoForge port](https://github.com/yinyuze/Youkaishomecoming-1.21.1-Unofficial-Port/tree/main) and includes Japanese cooking and brewing, Touhou characters, and danmaku combat.

- [CurseForge](https://www.curseforge.com/minecraft/mc-mods/youkais-homecoming-unofficial-port) · [Modrinth](https://modrinth.com/mod/youkaishomecoming-unofficial-port)
- Changelog ([English](changelog.md) · [Simplified Chinese](changelog_zh.md) · [Bilingual](changelog_zh%26en.md))

---

## Attribution

Original mod by **lcy0x1** and the [upstream contributors](https://github.com/Minecraft-LightLand/Youkai-Homecoming). This mod is a fan work based on Touhou Project by ZUN / Team Shanghai Alice. See [NOTICE.md](NOTICE.md) for attribution, bundled library credits, and the source tag for the release.

## What's Included

- **Food and cooking** with stockpots, steamers, kettles, moka pots, cuisine boards, drying racks, and fermentation tanks.
- **Touhou characters** including Reimu, Cirno, Rumia, Marisa, and Yukari, with character-specific behavior, trades, equipment, and encounters.
- **Danmaku combat** with nine bullet shapes, two types of laser, nine character spell cards, and two configurable spell cards. Sneak and right-click while holding a custom spell card to edit its settings.
- **Youkaification and accessories** including flesh and blood mechanics, graze and power mechanics, character hats, hairbands, and Cirno's Wings.
- **World generation** including the Hakurei Shrine, youkai nests, Cirno's nest, crops, and wildlife. TerraBlender enables custom biome generation.

## Installation

Choose the **Fabric 1.21.1** file in CurseForge or Modrinth. Install it and the required dependencies on both the client and server for multiplayer.

- Minecraft Java Edition **1.21.1** and **Java 21**
- **Fabric Loader 0.19.3 or newer**
- [**Fabric API**](https://modrinth.com/mod/fabric-api)
- [**Farmer's Delight Refabricated**](https://modrinth.com/mod/farmers-delight-refabricated) **3.2.4 or newer for Minecraft 1.21.1**

The release JAR includes GeckoLib 4.8.2 for Marisa's model and animations.

## Mod Compatibility

- **Accessories and Trinkets** provide optional equipment slots. Hats, hairbands, and camellias use a head accessory slot. Cirno's Wings use a back slot. For multiplayer with Trinkets, install it on both the client and server.
- **Touhou Little Maid: Orihime** enables the Danmaku Battle task and additional character models.
- **JEI and EMI** display recipes for the mod's cooking and brewing equipment.
- **TerraBlender** enables the mod's custom biomes in newly generated Overworld terrain.

The server option `accessoriesSupportEnabled` controls equipment effects from both accessory integrations and defaults to enabled. With both installed, matching items in accessory slots count once. The vanilla armor slot is evaluated independently.

## Migrating a NeoForge World

Back up the original world and open a copy in Fabric first. The port converts older Youkai's Homecoming danmaku item IDs to their Fabric equivalents. Migration testing with a NeoForge 4.2.17 world verified danmaku stack sizes, Rumia's reputation, fermentation tank fluids, and nests.

Empty any Farmer's Delight bamboo baskets before copying the world. Their NeoForge blocks were lost during migration testing. Custom spell card settings, recipe book progress, and data from other mods may require separate migration.

## Building from Source

Use **JDK 21** and the included Gradle wrapper.

```bash
git clone --branch fabric/1.21.1 https://github.com/yinyuze/Youkaishomecoming-1.21.1-Unofficial-Port.git
cd Youkaishomecoming-1.21.1-Unofficial-Port
./gradlew build
```

On Windows, run `gradlew.bat build`. Build artifacts are written to `build/libs/`.

- `./gradlew runClient` starts the development client. Add `-PwithTrinkets` to test Trinkets integration.
- `./gradlew runGameTest` runs the dedicated-server regression tests. Add `-PdanmakuBenchmark` to include the 2,000-projectile benchmark. Results are written to `run/gametest/logs/latest.log`.
- See the [porting notes](PORTING.md) for the implementation and verification history.

## Reporting Issues

Report port-specific bugs on the [GitHub issue tracker](https://github.com/yinyuze/Youkaishomecoming-1.21.1-Unofficial-Port/issues). Include the loader, mod version, and a log or crash report if available. For bugs that also occur in the original 1.20.1 mod, use the [upstream issue tracker](https://github.com/Minecraft-LightLand/Youkai-Homecoming/issues).

## License

This port is licensed under **LGPL-2.1-only**. See [LICENSE](LICENSE) for the full text.
