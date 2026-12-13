# Compatibility batch 01

The first 20 projects in the requested mod list are recorded in
[the test catalog](../../tools/compatibility/batch-01.json). The test workflow uses exact Minecraft and loader matches,
published Modrinth version IDs, SHA-512 verification, and separate jobs for single mods and selected combinations.
The job saves the resolved dependencies, terrain samples, and log evidence. The biome checks require a sample from
each expected namespace. Structure checks require real locate results for the configured targets. Every job reopens
its generated world. Most content and optimization mods start with a world-generation smoke test.

RTF previously used each TerraBlender region's native weight. The Climate page now offers a preset-wide weight and
the preset JSON supports overrides for individual region IDs. Default settings retain native weights.
`rtf biomemods dump` writes available IDs to `rtf-region-ids.txt` with the test commands enabled.

A preset can also import a shared biome tag into a target biome tag when it exports its world datapack. This lets
modpack authors connect an existing biome group to a structure, vegetation, or spawn rule that reads a biome tag.
For example, add this to the preset's `climate` object and export it:

```json
"biomeTagImports": {
  "minecraft:has_structure/village_plains": ["c:is_plains"]
}
```

The generated tag uses optional sources and inherits the target tag's existing members. Pack authors should keep
imports acyclic. Providers that read these tags pick up compatible biomes through the normal Minecraft registry.
New imports and changed region weights affect newly generated chunks. Existing presets default to no imports.
Use a fresh test world for changed eligibility or biome weights.

Coverage is per game, loader, exact mod set and test type. An available file or passing startup check establishes
only the behavior tested for that job. The fixture matrix spans maintained Minecraft releases. Initial workflow
branches cover 26.4 and 1.21.11, with the 1.21.1 compatibility test branch covering older candidates.

## Compatibility verification follow-up

The failed [26.4 job](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/49078737622/job/150969470574)
ran Ecologics on NeoForge 26.4.0.2-beta. Ecologics requires 26.4.0.16-beta or newer. Pack fixtures now use
26.4.0.16-beta while the existing build and minimum-loader checks exercise their original version.
The offline server test recognizes the specific Minecraft services discovery errors seen when the CI runner received a
403 response. The full logs stay available for review.

Before this change a startup message and any nonempty sample file could pass the reopen check. The server now reads
the terrain again after reopening the generated save. The runner verifies clean shutdown, both full sample grids,
the seed, biome IDs and heights. Clean shutdown checks the game process exit code and the save request, which
works on loaders that omit the old shutdown banner. The new Python tests cover a changed seed or sample, truncated evidence and an
incomplete shutdown.

The catalog adds Biolith, Chunky, Serene Seasons and Streams Reflowing where Modrinth lists an exact game and loader
match. The Biolith and Lithostitched combination also checks for natural Biomes O’ Plenty biomes. The new standalone
profiles check generation and reopen. Season effects, actual Chunky pre-generation and river movement need
dedicated behavior checks.

Preset encoding and decoding now reject cycles formed by the configured biome-tag imports. Existing presets without
imports and acyclic imports keep their existing format and behavior. Repeated or direct self-references keep the
exporter's existing handling. Tags defined by other packs still resolve through Minecraft's registry.

Ecologics 2.8.0 on NeoForge reported missing attributes during startup for its coconut crab, penguin and squirrel
in a control server without Enhanced. The compatibility profile now spawns all three mobs and checks for health data.
It keeps the original warnings in the logs and requires a successful check for each affected mob.
