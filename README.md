# EnergyConverters
Simple mod which provides a few blocks which can convert energy between power systems through an energy bridge.

This branch is the Minecraft 26.3 (NeoForge 26.3) port: NeoForge's energy (Tech Reborn's EU) and, when BuildCraft is
installed, BuildCraft's MJ. The 1.12.2 sources are kept in [legacy/](legacy/README.md).

## Building

    ./gradlew build

with JDK 25. `./gradlew test -PtestMods=<folder>` also loads the mod jars in that folder (Tech Reborn, BuildCraft) in the tests.

Compiled 1.12 binaries can be found on [Curseforge](https://minecraft.curseforge.com/projects/energy-converters).
