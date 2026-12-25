# Panopticon Skies

**Minecraft 1.21.1 · NeoForge · Alpha 0.1.0**

A custom world generation mod that creates a **floating island archipelago** inspired by *Sword Art Online* — with an Orwellian industrial-magic aesthetic.

## Concept

- **Main island** (radius ~400): a central hill of "Divine Plains" (light grass, calm), surrounded by "Borderlands" (hills, cliffs, rare trees) — remnants of a pristine world in an industrial age.
- **Cliffs**: ridged-multifractal mountains on the periphery, with sharp peaks hanging down from the underside.
- **Void around**: no infinite plate — only the island, then air. Further out, other islands with custom biomes (planned).
- **Blocks**: Create mod stones (asurine, ochrum, crimsite, veridium, limestone, scoria) mixed into cliffs; layered underside (deepslate → basalt/blackstone at the tip); rare ores (diamond, emerald, gold) only at the very bottom.
- **Trees**: Isekai API placement — wind-bent oaks (common) and old branching oaks (rare), only on grass/dirt.
- **No vanilla structures/carvers** on the island — clean canvas for manual builds.

## Requirements

- Minecraft **1.21.1**
- NeoForge **21.1.268+**
- [Create](https://modrinth.com/mod/create) 6.0.x (for Create stones/ores)
- [Isekai API](https://modrinth.com/mod/isekai-api) 3.1.x (for tree placement)

## Installation

1. Install NeoForge 21.1.268 for Minecraft 1.21.1.
2. Put `panopticon_skies-0.1.0-alpha.jar` into `mods/`.
3. Put Create and Isekai API into `mods/`.
4. Launch the game, create a new world, select **World Type → Panopticon Skies**.

## Building from source

```bash
./gradlew build
# JAR: build/libs/panopticon_skies-0.1.0-alpha.jar
```

Status (alpha)

    ☑

    Custom ChunkGenerator (IslandChunkGenerator) with manual block placement
    ☑

    Two biomes (divine_plains, borderlands) via IslandBiomeSource
    ☑

    Central hill, plateau, ridged cliffs, irregular coastline
    ☑

    Layered cliffs and peaks (deepslate/basalt/blackstone at bottom, rare ores)
    ☑

    Edge shelf (2-block rim) independent of cliff thickness
    ☑

    Trees via Isekai API (wind-bent oak, old branching oak)
    ☑

    Carvers disabled (no caves cutting the island)
    □

    Other islands in concentric rings (planned)
    □

    Stalactite-like peaks under the whole island (in progress)
    □

    Dungeons / structures (planned, separate servers)

License

All Rights Reserved (for now).
