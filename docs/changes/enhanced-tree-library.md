# Enhanced Tree Library

Minecraft 1.21.1, 1.21.11, 26.3 and 26.4 on Fabric and NeoForge. Extends the vegetation work in [the roadmap](../roadmap/README.md).

## Use the library

Turn on **Enhanced Tree Library** in the preset editor under **Miscellaneous**. A server preset can set `"enhancedTreeLibrary": true` in its `miscellaneous` object. The default is off, including for old presets that omit the field. The change applies to new chunks in the Enhanced Overworld. The separate **Custom Biome Features** setting still controls the preset's existing biome modifiers.

## What changes

The preset used its small original template pools and the trees supplied by the active biome packs. The library substitutes a new shape at the selected placement for eligible tree features. It keeps the original biome and feature order, placement modifiers, density sliders, and selector branches. A seed-based field varies how many candidates are accepted in each area. Forest and taiga can open into clearings, then transition through scattered trees to stands at the original density. Sparse biomes use a gentler reduction. Native and template candidates sample the same field so a fallback cannot fill a clearing. The implementation reads the actual material providers in the selected tree and checks its whole footprint, including ground support, fluids, height and the currently writable area, before placing its first block. The placer tries the authored position first, then lowers the complete tree one or two blocks when needed for root contact. It checks all lowest logs against solid, dry soil before writing. The only blocks allowed into the terrain are authored wood blocks on the first two layers of a lowered tree. If the first specimen does not fit, eligible non-maple trees try a second intact specimen. If neither fits, the original feature places its tree with matching all-sided wood. Other materials and the feature's decorators are preserved. Ordinary saplings continue to use their own growth path.

The built-in library places the add-on's Natural exports, including the original alternate foliage, vines and moss in each specimen. Where an authored log end can be seen through the crown or alongside a branch, the same species' all-sided wood hides the cut face. Stripped accents use matching stripped wood when available. Interior logs and all block positions remain as authored. Maples retain their Clean geometry and selection; the shared density field still applies to their placement. Each of the 11 supported shapes has 185 live variants. Small and shrub routes retain their size ranges. Forest oaks and large spruce routes favor the add-on's fuller size bands. Native bees are handled by the original decorator pass. Successful replacement changes tree shape and can change subsequent random outcomes of the same native feature. Old chunks keep their existing blocks.

## Coverage

The integration covers the original Enhanced oak, birch, acacia, dark oak, willow, pine, spruce and redwood templates that contain only the expected logs and leaves. It also covers vanilla-format tree features from the active biome graph when their trunk and leaf providers resolve to a catalogued constant palette and their ground rules and decorators are supported. Standard dirt conversion in 1.21.x and the native rule-based soil providers in 26.x are applied by the original tree callback. This includes inline ground rules used by datapacks such as Terralith. This applies to those feature types regardless of which biome pack supplied the biome.

Special roots, custom feature codecs, weighted foliage, vines and cocoa in existing templates, special decorators, standalone saplings, fallen trees, fungi and unavailable or unverified palettes continue through their source features. Full named-mod compatibility and all-species coverage require individual runtime checks. The change adds no optional mod dependency.

## Assets and verification

Original geometry from [RTF Tree Generation Enhanced](https://github.com/InduwaraLasindu/RTF-Tree-Generation-Enhanced/tree/6f8a819). `python tools/import_tree_library.py /path/to/RTF-Tree-Generation-Enhanced --catalog catalog.json` rebuilds the shipped geometry and exact palette table using the [published explorer catalogue](https://induwaralasindu.github.io/RTF-Tree-Generation-Enhanced/catalog.json). The catalogue used for this build has SHA-256 `0d200c86900f59f9d87242693a53d16b7ce4f87766b32b92f5ba1cc65071d050`. The generated data stores relative positions, log axes and leaf distances, so ports can use the same asset without an NBT conversion.

For a fixed-seed server check, compare the default preset with `PRESET='set:miscellaneous().enhancedTreeLibrary=true'` on Fabric and NeoForge using `tools/servertest.sh`. Compare biome and surface fingerprints, tree counts, canopy size, special-tree behavior and cross-loader parity. Run each optional biome mod with a loader and version it actually supports.

The **Enhanced trees** build jobs compare the same seed with the toggle off and on, once with the original RTF biome replacements and once with them disabled. They check for differences in tree blocks and exact agreement in sampled base and surface terrain.
