# Forest ecosystem and procedural DNA — implementation handover

Status: approved design direction; NOT implemented or tested by this document. Future development agents should read this before modifying vegetation. Preserve existing working builds and inspect current source, tree pack documentation, configuration and compatibility hooks before coding.

## Inspiration and attribution
Damian's Minecraft world generator devlog: https://youtu.be/NsYTAAARed4 . Based on the user's supplied video summary, not independently inspected source code. 2:19–3:36: inherited procedural genomes for roots, trunk, branches/crown and leaves, randomized trait ranges and mixed materials. 4:29–5:17: noise-driven density heat map, terrain exclusion and footprint-based suppression. 5:19–5:54: smaller trees at water/biome edges, taller interior trees and grassy clearings. 5:54–6:43: reuse DNA for organic objects and ground decoration. Credit Damian for inspiration; independently implement algorithms, do not assume his code or assets are licensed for reuse.

## Non-negotiable project requirements
- Keep existing handcrafted tree pack shapes exactly as supplied; do not stretch, deform or replace them silently. Select appropriate existing size variants. Retain custom-tree enable/disable option and vanilla/mod fallback.
- Support small shrubs through giant old-growth trees, target existing library goal of 200+ variations per wood type; verify actual inventory rather than claiming completion.
- Support vanilla and installed biome mods through registry-driven adapters, including BOP, BYG/BWG, Regions Unexplored and Nature's Spirit where available. Avoid duplicate vanilla/mod tree placement when replacement is enabled.
- Preserve performance, deterministic seeds, existing worlds and supported version builds. Prioritize fixing existing worldgen failures before rollout.

## Architecture
Terrain/climate sampling -> habitat and density fields -> deterministic candidate generation -> species and size selection -> footprint conflict resolution -> ground/support validation -> placement -> organic objects -> ground cover.
Use shared version-independent logic where feasible; isolate loader/version-specific registry and placement adapters.

### Genome schema (proposed)
Data-driven, versioned definitions with family ID, optional parent, habitat constraints, weighted material palettes, root depth/spread, trunk height/radius/curvature/taper, branch count/length/angle/splitting, crown shape, leaf density, size class, footprint and placement limits. Validate ranges, missing blocks and inheritance cycles; resolve inheritance once and cache immutable definitions. Seed trait sampling by world seed, dimension, stable candidate coordinates and family ID. Bound recursion and total blocks. Use correct log axes and leaf persistence/distance semantics. Fences, slabs, walls, trapdoors and other special materials only in intentional rare variants, with rendering budgets and valid block states. Never add random decorative blocks indiscriminately.
Provide separate handcrafted and procedural providers. Default to preserving current handcrafted designs; procedural generation is opt-in until validated. No forced migration.

### Forest heat map and spacing
Compute a normalized density field from biome suitability, broad-scale noise, patch noise, moisture, elevation, slope and clearing masks. Exclude open water, river channels, unsuitable steep slopes and above-treeline areas; allow appropriate riparian/mangrove species through explicit habitat rules. Avoid hard biome seams. Use coherent low-frequency clearings and smaller-scale patches.
Generate stable candidates in world coordinates, independent of chunk generation order. Each candidate receives deterministic priority, size and footprint (root/trunk/canopy radii, with species-specific overlap tolerance). Resolve conflicts using a bounded neighboring candidate halo and deterministic priority; do not implement a mutable global heat map whose result depends on thread or chunk order. Footprint suppression should reproduce the intended local density reduction after placement without nondeterminism. Validate cross-chunk ownership, avoid unsafe neighbor chunk loads and defer placement through supported worldgen mechanisms. Test parallel and reversed chunk generation.
Keep navigable ground-level gaps, dense patches, open meadows and occasional old-growth groves. Do not equate realism with maximum density.

### Environmental size selection
Blend distance to biome edge, water edge and clearing edge into a size preference. Smaller trees near boundaries; larger mature trees deeper inside suitable forests. Extend with altitude, wind exposure, soil and moisture as optional independently designed inputs. Select size-matched templates without altering geometry. Respect species exceptions, e.g. riparian trees and exposed alpine shrubs. Scale patch/biome distances with terrain presets without blindly scaling individual trees or exceeding world height.

### Placement
Validate support, slope, water, structures, height limits and obstruction. Ground templates using their anchor metadata; allow 1–2 block burial only when appropriate to avoid floating roots. Preserve tree geometry and avoid exposed log ends where foliage should cover them. Avoid carving structures or overwriting unrelated features. Bound retries and use safe fallback or skip.

### Organic objects and forest floor
Reuse genome infrastructure for bushes, boulders, fallen logs, mushrooms and optional biome-specific objects. Each has habitat, footprint, rarity, material palette and support rules. Place fallen logs aligned to terrain, mossy rocks in suitable moist areas, mushrooms in shaded habitats, and shrubs near clearings. Generate grass, flowers, moss, dirt, rooted dirt, podzol and leaf litter in coherent patches, respecting biome palettes and mod availability. Do not overwrite waterways, structures or existing important features. Nether objects are a later optional extension, not required for Overworld rollout.

## Implementation sequence
1. Audit existing code, tree assets, worldgen failures and version matrix; establish baseline logs, screenshots and timings.
2. Implement deterministic density/clearing field and candidate spacing using existing templates. Add config and debug visualization.
3. Implement environmental size selection, support checks and biome blending.
4. Add versioned genome parser, inheritance, seeded sampler and procedural provider behind opt-in flag.
5. Add organic objects and ground cover with independent toggles and bounded budgets.
6. Integrate biome adapters in batches, test each combination separately where necessary, then port to all supported branches.
7. Review visual results with user before enabling new defaults.

## Configuration (names provisional)
customTreesEnabled (retain existing equivalent), forestEcosystemEnabled, proceduralTreesEnabled, organicObjectsEnabled, forestFloorEnabled, densityMultiplier, clearingFrequency, sizeVariation, specialTreeRarity, generationBudget. Validate bounds, document defaults, preserve old preset behavior. No silent changes to existing worlds; document that newly generated chunks may differ.

## Acceptance tests
- Same seed/config/version yields identical vegetation hashes under different chunk orders, thread counts and repeated runs.
- No floating trees, invalid block states, out-of-height writes, runaway recursion, cascading chunk loads, deadlocks or unexpected duplicate features.
- Verify disabled toggles restore expected prior behavior; missing optional mods fall back safely.
- Test forest, jungle, taiga, redwoods, plains, desert/badlands, mountain treeline, riverbanks, lakes and biome transitions; test all supported terrain scale presets including extreme height where supported.
- Run unit tests for inheritance, ranges, seeds, footprints, habitat and placement; integration tests for chunk seams, structures, modded species and save/reload.
- Test supported 1.21.1, 1.21.11 and 26.x targets as actually present in repository; do not claim unsupported versions work. Test Distant Horizons and Voxy/Voxygen separately, with and without SeedGen where supported. Never require incompatible renderers together.
- Compare baseline and new generation throughput, p95 chunk time, memory, block counts and rendering impact on identical seeds/hardware. Set explicit budgets after measuring baseline; report regressions, do not invent passing numbers.
- Capture 20 actual 4K screenshots after implementation, including aerial and ground views, clearings, water edges, old-growth and modded forests; record seed, coordinates, config, build SHA and logs. No generated mockups as test evidence.

## Handover rule
Future AI agents: treat this as a pending implementation specification, not a completed feature. Read existing AGENTS/README and tree-pack handover, reconcile with current code, update progress and test evidence in this document or linked implementation report. Do not overwrite existing work or claim success without builds and actual tests. Algorithm details, config names and rollout defaults above are proposed independent design choices, not claims about Damian's implementation.
