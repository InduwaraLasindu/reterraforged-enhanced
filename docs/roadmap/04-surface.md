# Surface materials, vegetation and visual detail

Use `PresetSurfaceRuleData`, `RTFSurfaceRules`, `StrataRule`, template placement and the existing custom biome feature switches. Map-only and cosmetic changes can ship independently of block placement changes.

[Roadmap index](README.md)

### SUR-01 Slope-dependent rock textures

- **Wave** 2.
- **Goal** Make steep faces show coherent bands of stone, scree and soil.
- **Implementation** Compose gradient thresholds with strata depth and biome tag palettes in the shared surface rule builder. Give modpack surface rules a predictable priority.
- **Verify** Compare vertical cliff cross-sections and check that the protected chalk fixture retains its chalk.

### SUR-02 Geology region palettes

- **Wave** 2.
- **Goal** Make granite, andesite and other rock types vary across broad regions.
- **Implementation** Derive palette selection from stable seeded geology regions, keep ore-compatible entries by default and feed choices to StrataRule.
- **Verify** Check seeded rock diversity, palette area distribution and vanilla ore counts on fixed underground samples.

### SUR-03 Sediment layers near water

- **Wave** 2.
- **Goal** Expose thin clay, sand or gravel deposits where rivers slow down.
- **Implementation** Read floodplain height and channel velocity masks in surface rules and choose a thin material band through an ore-safe tag.
- **Verify** Measure deposits relative to the channel and ensure they fade after leaving the floodplain.

### SUR-04 Rockfall and talus fans

- **Wave** 3.
- **Goal** Give cliff bases believable scree deposits.
- **Implementation** Project nearby cliff exposure onto lower slope cells and place low-profile deposits with a cap on height and replacement rules.
- **Verify** Check coverage beneath cliffs and ensure the feature never fills the preset's riverbed.

### SUR-05 Exposed glacier polish

- **Wave** 3.
- **Goal** Create smooth rock bands and sparse boulders in glaciated terrain.
- **Implementation** Use a cold valley profile and local slope to select polished stone materials and scatter a bounded number of boulders.
- **Verify** Count material coverage and avoid replacing surfaces of protected biome mods.

### SUR-06 Snow drift shapes

- **Wave** 2.
- **Goal** Make snow naturally pile on leeward sides.
- **Implementation** Use slope aspect and exposure to bias existing snow layer placement without exceeding the configured maximum.
- **Verify** Measure directional depth on a slope fixture and compare all four neighboring tile edges.

### SUR-07 Seasonal ground tint

- **Wave** 3.
- **Goal** Make forests and grass display resource-pack-friendly seasonal shades.
- **Implementation** Apply a client biome color multiplier by season and climate tag with a user toggle; expose a compatibility order for other color modifiers.
- **Verify** Compare three seasons with and without a resource pack and confirm saved-world block data stays identical.

### SUR-08 Arid surface crusts

- **Wave** 2.
- **Goal** Add salt or dry-earth visual variation to exposed flats.
- **Implementation** Use aridity and low slope to replace a small fraction of eligible surface blocks through a configurable palette and fade by moisture.
- **Verify** Verify coverage on flats and check that crusts do not extend into dunes or wetland edges.

### SUR-09 Leaf litter gradients

- **Wave** 2.
- **Goal** Make ground cover concentrate under favored trees and forest edges.
- **Implementation** Drive placement probability with moisture and canopy profile. Register litter through per-version tags and keep a fallback for older game lines.
- **Verify** Measure litter density inside and outside the canopy across all target profiles.

### SUR-10 Flower succession bands

- **Wave** 2.
- **Goal** Create patches of flowers that follow elevation and biome transitions.
- **Implementation** Add species pools with climate and height limits to vegetation features and scale by existing Plant Density.
- **Verify** Confirm multiple species across sampled meadows and that zero plant density yields zero added flowers.

### SUR-11 Mixed-age tree templates

- **Wave** 2.
- **Goal** Make forests contain distinct saplings, young trees and old trees.
- **Implementation** Tag templates by age and footprint; choose weighted mature and young pools from BIO-16 without adding per-tree registry scans.
- **Verify** Check age distribution and spacing while preserving the current sapling behavior for player-grown trees.

### SUR-12 Deadwood and snags

- **Wave** 2.
- **Goal** Add fallen logs and standing dead trees at sensible densities.
- **Implementation** Place orientation-aware templates through terrain and canopy filters. Reuse existing vanilla fallens when available and version-specific tags for them.
- **Verify** Verify clearance on trails and rivers and compare decoration coverage before and after enabling.

### SUR-13 Wind-shaped treeline trees

- **Wave** 3.
- **Goal** Give exposed highland trees a windward lean and sparse crowns.
- **Implementation** Use orientation-specific small templates chosen by aspect and climate. Add a compact footprint check against the terrain cell.
- **Verify** Compare templates by prevailing direction and confirm steep faces do not receive floating trees.

### SUR-14 Riparian vegetation strips

- **Wave** 2.
- **Goal** Add coherent willow, reeds and shrubs along banks.
- **Implementation** Choose feature pools by channel width, floodplain distance and slope. Keep custom feature priority explicit for modded rivers.
- **Verify** Inspect bank coverage on three river sizes and verify the configured spacing leaves navigable shore access.

### SUR-15 Coastal strand vegetation

- **Wave** 2.
- **Goal** Make beaches lead into low shrubs, marram or coastal grasses.
- **Implementation** Place resilient plant pools by wind exposure and distance inland; use biome tag fallbacks on old Minecraft lines.
- **Verify** Measure density on beach, dune and inland transects, while keeping steep stone beaches clear.

### SUR-16 Caldera and lava-edge palettes

- **Wave** 3.
- **Goal** Give active-looking crater rims ash, cinders and cracked ground.
- **Implementation** In volcano regions, choose localized surface palettes from distance to the crater and temperature. Keep lava levels governed by world settings.
- **Verify** Verify that only caldera-tagged cells use the palette and structure-safe flat land remains usable.

### SUR-17 Cascading root clusters

- **Wave** 3.
- **Goal** Add visible roots under selected trees near cutbanks.
- **Implementation** Extend template metadata with shallow anchor geometry and place short root fragments only across permitted support blocks.
- **Verify** Test root clearance against rivers, caves and existing plantings and ensure anchors have solid attachment.

### SUR-18 Boulder fields with size bands

- **Wave** 2.
- **Goal** Scatter natural rock clusters without flat grids.
- **Implementation** Use a seeded clustered position sampler, size-tier templates and stone palettes based on nearby strata. Cap attempts per chunk.
- **Verify** Compare size histogram and spacing on different slopes and verify no out-of-chunk placement failures.

### SUR-19 Geology and vegetation datapack presets

- **Wave** 3.
- **Goal** Let pack authors share palettes and feature pools independently.
- **Implementation** Add versioned registry entries for palette and template groups, reference them from preset settings and document tag fallbacks.
- **Verify** Import a pack that overrides only a palette, export it on both loaders and compare selected rules.

### SUR-20 Dappled Forest habitat integration

- **Wave** 2.
- **Goal** Preserve poplar, shrubs and native ground features on 26.3 and later.
- **Implementation** Add biome tags and feature preservation rules for Dappled Forest on 26.3+. Provide an optional woodland profile for older game branches.
- **Verify** Measure the biome's representation and check native poplar, shrubs and abandoned camps on both newer loaders.

### SUR-21 Surface and vegetation diagnostics

- **Wave** 1.
- **Goal** Explain why a block or plant was chosen.
- **Implementation** Add a targeted inspect command returning surface rule, geology, slope, tag matches and placement suppressors. Run it on demand.
- **Verify** Verify the report against chalk, snow, template-tree and erosion fixtures.
