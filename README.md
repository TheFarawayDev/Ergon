# Ergon

A tech mod by **TheFarawayDev** for Minecraft 1.18.2 (the version FTB StoneBlock 3 runs on), 1.19.2, 1.20.1 and 1.21.1.
The name is Greek (ἔργον, "work"). It is the root of the word *energy*.

Machines turn power into resources. What they make is decided by **cores**.

## Download

Get the jar for your Minecraft version from [Releases](https://github.com/TheFarawayDev/Ergon/releases).

| Pack | Jar |
| --- | --- |
| FTB StoneBlock 3 | `ergon-forge-1.18.2` |
| Cuboid Outpost (Luxury Edition) | `ergon-forge-1.20.1`, with cores for Notsogudium, Kudbebedda, Notarfbadium, Wikidium, Thatldu and the pack's other materials |

## Getting started

1. Clay and redstone make **Pelos Plates**. Plates make casings, a **Pelos Dynamo** (burns furnace fuel) and a **Pelos Fabricator**.
2. Craft **Blank Cores**. Surround one with 8 of a basic material (cobblestone, sand, logs...) for your first real core.
3. Put it in the Fabricator, with the Dynamo within 6 blocks. No cables are needed, and any mod's cables work too.
4. Fabricators sometimes grow a **crystal** of their core's tier. You need crystals for the next tier's plates.

Tiers: Pelos (clay), Chalkos (copper), Sideros (iron), Chrysos (gold), Adamas (diamond).

## Machines

| Machine | What it does |
| --- | --- |
| Fabricator (5 tiers) | Runs 1 to 16 cores of one kind. Can pack its results into blocks and push them into chests |
| Dynamo (5 tiers) | Burns furnace fuel for power (standard Forge Energy) |
| Synthesis Chamber | Merges two cores into a new kind, or improves their stats. Better catalysts reach higher tiers |
| Core Condenser | Presses a heap of one resource into its core: 2048 for the most common, down to 8 for a nether star |
| Core Reactor | Holds cores and draws power from them without using them up. Every tier gives 4 times as much |
| Compactor | Turns nuggets, ingots and blocks of any mod into each other |
| Collector | Gathers from Fabricators within 4 blocks |
| Eidos Scanner | Teaches a Protean Core to make almost any item or fluid you already have |

## Core stats

Every core has six stats from 1 to 10, a grade from E to S, and sometimes a trait.

| Stat | At 10 |
| --- | --- |
| Speed | Twice as fast |
| Output | Three times as much |
| Efficiency | Half the power, and catalysts last over three times as long |
| Luck | 22.5% of runs count double, and four times the crystals |
| Potency | Three times the power in a Core Reactor |
| Stability | Better odds in synthesis |

Raise them in the Synthesis Chamber or with modules.

## For modpack makers

Settings are in `config/ergon-common.toml`. Cores are data: add `data/<namespace>/ergon/patterns/<name>.json` in a datapack or KubeJS.

```json
{
  "name": "Lead Core",
  "tier": 3,
  "primary": "#5E6685",
  "accent": "#3B4160",
  "style": "barred",
  "produces": { "tag": "forge:ingots/lead" },
  "parents": ["ergon:iron", "ergon:clay"],
  "chance": 0.3,
  "condense": 512
}
```

- `produces`: `item`, `tag` (both with `count`), `fluid` or `fluid_tag` (with `amount` in mB). A list tries each in turn. If nothing matches, the core is left out.
- `foundation`: `{"item": ...}` or `{"tag": ...}`; crafts it from a Blank Core and 8 of that.
- `style`: `plain`, `barred`, `speckled` or `ringed`. `ticks`: run time. `condense`: 0 turns condensing off.
- Tag `ergon:scan_denied` (items and fluids) blocks things from the Eidos Scanner. Tag `ergon:fully_compacted` lists blocks that Auto-compact leaves alone.

## Releasing

Raise `mod_version` in `gradle.properties`, add a section with that version to `CHANGELOG.md`, and push to `main`. GitHub builds all four jars and publishes the release by itself. Pushes that don't change the version are only built.

## Building

`gradlew build` puts one jar per Minecraft version in `dist/`. It needs Java 21 and 17. On Windows, if the folder path is very long, set `ERGON_BUILD_ROOT` to a short folder first.
Textures, models, recipes and text come from `tools/generate.py`, so change them there. `gradlew :1.18.2:runDevtest` plays through the mod by itself and reports what works. Add `-PextraMods=<folder>` to load other mods' jars alongside it.
