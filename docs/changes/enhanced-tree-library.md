# Enhanced Tree Library

Minecraft 1.21.1, 1.21.11, 26.3 and 26.4 on Fabric and NeoForge. Extends the vegetation work in [the roadmap](../roadmap/README.md).

## Use the library

Turn on **Enhanced Tree Library** in the preset editor under **Miscellaneous**. A server preset can set `"enhancedTreeLibrary": true` in its `miscellaneous` object. The default is off, including for old presets that omit the field. The change applies to new chunks in the Enhanced Overworld. The separate **Custom Biome Features** setting still controls the preset's existing biome modifiers.

## What changes

The preset used its small original template pools and the trees supplied by the active biome packs. The library substitutes a new shape at the selected placement for eligible tree features. It keeps the original biome and feature order, placement modifiers, density sliders, and selector branches. A seed-based field varies how many candidates are accepted in each area. Forest and taiga can open into clearings, then transition through scattered trees to stands at the original density. Sparse biomes use a gentler reduction. Native and template candidates sample the same field so a fallback cannot fill a clearing. The implementation reads the actual material providers in the selected tree and checks its whole footprint, including ground support, fluids, height and the currently writable area, before placing its first block. The placer tries the authored position first, then lowers the complete tree one or two blocks when needed for root contact. It checks all lowest logs against solid, dry soil before writing. The only blocks allowed into the terrain are authored wood blocks on the first two layers of a lowered tree. If no intact specimen fits, the original feature places its tree with matching all-sided wood. Other materials and the feature's decorators are preserved. Ordinary saplings continue to use their own growth path.

## Species and landscape

The same switch also enables a once-per-chunk pass after normal decoration. Vanilla plains and sunflower plains have occasional oak and birch groves, including chunks with no native tree attempt. The seed sets irregular boundaries across chunks. Local changes in ground height and distance from the interior bias the choice toward shrubs on banks and at the fringe. Giants need a flat site and room for their entire crown. The tree, grass and plant sliders scale the additional attempts.

Forest, taiga, jungle, cherry grove and plains sites can receive small groups of stones, wildflowers, grass or ferns. Short fallen trunks require continuous support. Broken snags and stumps are less frequent. Woodland debris takes its material from nearby recognised trunks. Bamboo and palms are excluded from branched debris. Ground details stay inside the chunk and skip water, occupied sites and surface structure chunks.

The 81 catalogued log IDs use the existing 11 families with exceptions for individual growth habits. Regions Unexplored bamboo forms clusters of vertical canes. Vanilla bamboo keeps its own code. Palm and coconut crowns have leaf fronds, Joshua trees have upright forks, Socotra trees have umbrella crowns, and baobabs have thick trunks. Cypress and sugi grow narrow crowns. White mangrove has flared contacts on eligible dry sites. Trees with custom root placers remain native. The new shapes for flowering trees and short woods also take precedence over generic imported families. Specialised forms that cannot fit return to the source feature.

## Tree sizes and selection

Each supported log ID has 240 deterministic growth forms. The heights below describe general trees. Bamboo uses 3–20 blocks, palms 4–27, Joshua trees 4–16 and low woods 2–13. A wood-specific seed controls branching, lean, root flare, crown spread and foliage. The 40 shapes in each row are selected before any rotation, reflection or leaf colour change.

| Stage | Total blocks high | Ordinary sites | Tall sites (16+) |
| --- | --- | --- | --- |
| Bush | 2–4 | 8% | 1% |
| Young | 5–8 | 14% | 3% |
| Small | 9–13 | 30% | 9% |
| Medium | 14–18 | 32% | 27% |
| Mature | 19–26 | 14% | 42% |
| Old growth | 27–40 | 2% | 18% |

The table gives initial choices within the new pool. Features requesting four blocks or less choose bushes or young trees. Larger trees that cannot fit get a second attempt with a young or small form. Actual frequencies vary with terrain and available space. Branches connect face to face. A flood from the logs keeps only leaves within six steps of supporting wood. Willow and wisteria use hanging foliage from their source palette.

General tree sites try this pool first 85% of the time, or 35% for maples. The remaining sites and failed attempts use the original add-on pool. The built-in library places the add-on's Natural exports, including the original alternate foliage, vines and moss in each specimen. Where an authored log end can be seen through the crown or alongside a branch, the same species' all-sided wood hides the cut face. Exposed stripped ends also use the species’ bark to avoid pale squares. Species without a matching wood block keep their original log. Interior logs and all block positions remain as authored. Each original non-maple selection compares four draws from the matching family and height band, favoring intact crowns with more foliage and fewer branches visible from above. Original maples retain their Clean geometry. The shared density field also applies to their placement. Each of the 11 original families has 185 imported variants. Forest oaks and large spruce routes favor the add-on's fuller size bands. Native bees are handled by the original decorator pass. Successful replacement changes tree shape and can change subsequent random outcomes of the same native feature. Old chunks keep their existing blocks.

## Coverage

The integration covers the original Enhanced oak, birch, acacia, dark oak, willow, pine, spruce and redwood templates that contain only the expected logs and leaves. It also covers vanilla-format tree features from the active biome graph when their trunk and leaf providers resolve to a catalogued constant palette and their ground rules and decorators are supported. Standard dirt conversion in 1.21.x and the native rule-based soil providers in 26.x are applied by the original tree callback. This includes inline ground rules used by datapacks such as Terralith. This applies to those feature types regardless of which biome pack supplied the biome.

Special roots, custom feature codecs, weighted foliage, vines and cocoa in existing templates, special decorators, standalone saplings, fallen trees, fungi and unavailable or unverified palettes continue through their source features. Full named-mod compatibility and all-species coverage require individual runtime checks. The change adds no optional mod dependency.

## Assets and verification

Original geometry from [RTF Tree Generation Enhanced](https://github.com/InduwaraLasindu/RTF-Tree-Generation-Enhanced/tree/6f8a819). `python tools/import_tree_library.py /path/to/RTF-Tree-Generation-Enhanced --catalog catalog.json` rebuilds the shipped geometry and exact palette table using the [published explorer catalogue](https://induwaralasindu.github.io/RTF-Tree-Generation-Enhanced/catalog.json). The catalogue used for this build has SHA-256 `0d200c86900f59f9d87242693a53d16b7ce4f87766b32b92f5ba1cc65071d050`. The generated data stores relative positions, log axes and leaf distances, so ports can use the same asset without an NBT conversion.

For a fixed-seed server check, compare the default preset with `PRESET='set:miscellaneous().enhancedTreeLibrary=true'` on Fabric and NeoForge using `tools/servertest.sh`. Compare biome and surface fingerprints, tree counts, canopy size, special-tree behavior and cross-loader parity. Run each optional biome mod with a loader and version it actually supports.

The **Enhanced trees** build jobs compare the same seed with the toggle off and on, once with the original RTF biome replacements and once with them disabled. They check for differences in tree blocks and exact agreement in sampled base and surface terrain.

Run `python tools/checkwoodland.py` with JDK 21 or later to check unsupported foliage, detached wood, bamboo orientation and spacing, distinct shapes and grove distribution.
