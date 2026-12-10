# Rivers, lakes, oceans and wetlands

Build on `Rivermap`, `RiverCarver`, the river generators and `world/current`. Use deterministic routing and fixtures with both water blocks and cell metadata.

[Roadmap index](README.md)

### HYD-01 Confluence direction correction

- **Wave** 1.
- **Goal** Fix upstream issue #47 where river currents meet head-on or reverse along a channel.
- **Implementation** Trace stored segment orientation from source to outlet, choose the outgoing edge at junctions and update RiverCurrentServer and the client flow cache together.
- **Verify** Reproduce on 0.0.37 and verify downstream movement on both loaders, before and after reconnecting.

### HYD-02 Flow accumulation and hierarchy

- **Wave** 3.
- **Goal** Make streams, tributaries and main rivers visibly distinct.
- **Implementation** Compute upstream catchment totals on a seeded regional graph, derive channel order and feed values into width and depth curves.
- **Verify** Check that accumulation never decreases downstream at joins and that helper samples agree across region edges.

### HYD-03 Waterfall lips and plunge pools

- **Wave** 2.
- **Goal** Make steep river drops read as intentional waterfalls.
- **Implementation** Mark controlled steps along steep reaches, relax channel grade downstream and carve capped plunge pools while preserving aquifer boundaries.
- **Verify** Inspect multiple falls for a connected drop, submerged pool floor and stable water on both loaders.

### HYD-04 Lake spillway routing

- **Wave** 2.
- **Goal** Give lakes outlets that follow the surrounding terrain.
- **Implementation** Find the lowest eligible shore saddle and route a short outlet that merges into the downstream graph before carving the lake.
- **Verify** Check that outlets descend outside the basin and that closed lakes keep their configured behavior.

### HYD-05 River delta distributaries

- **Wave** 3.
- **Goal** Form branching mouths on low-gradient shores.
- **Implementation** Split high-order streams near the coast into seeded branches on a bounded coastal mask. Conserve branch widths and stop edges at the receiving sea.
- **Verify** Verify connected mouths, no uphill branch and plausible branch counts across delta seeds.

### HYD-06 Oxbow lake cutoff

- **Wave** 3.
- **Goal** Add crescent-shaped remnants beside winding lowland rivers.
- **Implementation** Detect close opposing segments, retain a disconnected old bend and feather its banks into the floodplain carving mask.
- **Verify** Inspect arc shape and prove the main channel remains continuous and the oxbow stays isolated.

### HYD-07 Braided gravel channels

- **Wave** 3.
- **Goal** Give some wide valleys multiple shallow channels around bars.
- **Implementation** Generate two or three seeded side threads inside the existing floodplain and alternate submerged and exposed bars by flow order.
- **Verify** Check thread rejoins, exposed bar coverage and navigability under normal sea-level settings.

### HYD-08 Floodplain zoning

- **Wave** 2.
- **Goal** Let river edges grade into grass, wet soil and drier land.
- **Implementation** Compute lateral distance and elevation above the local channel. Expose channel, floodplain and terrace masks to surface and vegetation placement.
- **Verify** Measure the bands on a river transect and check transitions at valley and biome edges.

### HYD-09 Spring-fed headwaters

- **Wave** 2.
- **Goal** Make small upland streams begin at believable sources.
- **Implementation** Select high wet drainage cells with a minimum catchment and connect them to the first downstream reach. Use deterministic placement at region boundaries.
- **Verify** Inspect headwater continuity and confirm sources avoid dry summit peaks and the sea.

### HYD-10 Estuary biome reach

- **Wave** 3.
- **Goal** Give broad tidal mouths a distinct transition from river to ocean.
- **Implementation** Use channel order, coast exposure and distance from the mouth to score brackish cells before biome lookup. Reuse tags where modded estuary biomes exist.
- **Verify** Check a continuous transition on each bank and verify a fallback if the optional biome tag is empty.

### HYD-11 Lake depth profiles

- **Wave** 2.
- **Goal** Allow shelves, deep basins and distinct small ponds.
- **Implementation** Define a radius-normalized profile with a shallow rim and seeded basin depth. Apply it inside the existing lake carving stage.
- **Verify** Measure cross-sections in three lake sizes and ensure shore blocks rise through the water level smoothly.

### HYD-12 Protected tarns

- **Wave** 3.
- **Goal** Place small high-elevation lakes in glacial basins.
- **Implementation** Find low local curvature inside cold terrain and collect bounded depressions before placing the lake mask. Skip ridgelines and open cliff faces.
- **Verify** Confirm lake surfaces stay flat and runoff connects only through a spillway when enabled.

### HYD-13 Wetland connectivity masks

- **Wave** 2.
- **Goal** Produce wider wetland networks without uncontrolled flooding.
- **Implementation** Link eligible lowland depressions along low-grade drainage paths and cap expansion by region area and height above water.
- **Verify** Measure connected-patch area and keep the maximum retreat from the channel within the configured bound.

### HYD-14 Waterfall set-piece spacing

- **Wave** 2.
- **Goal** Let players tune how often visible falls appear.
- **Implementation** Expose drop spacing and drop size distributions in RiverSettings and retain deterministic selection by reach seed.
- **Verify** Check counts and maximum drops in steep and flat presets, including a disabled value.

### HYD-15 Seasonal stream appearance

- **Wave** 3.
- **Goal** Give optional seasonal packs visual changes along bare riverbanks.
- **Implementation** Provide a client display hook for dampness and vegetation color using an optional season provider, keeping world blocks independent.
- **Verify** Toggle the season in a client fixture and verify matching server fingerprints and a neutral fallback.

### HYD-16 Flow speed controls by channel order

- **Wave** 2.
- **Goal** Make boat currents and small creeks tunable separately.
- **Implementation** Map order and slope through capped speed curves, synchronize only needed settings, and keep compatibility with the existing current mode.
- **Verify** Time drift of boats and items on straight reaches and check zero speed and spectator behavior.

### HYD-17 Current inspection overlay

- **Wave** 1.
- **Goal** Show where the water simulation thinks downstream is.
- **Implementation** Add an opt-in direction, speed and junction overlay driven by sampled server data with a short cache lifetime.
- **Verify** Compare rendered arrows to server vectors at waterfalls, joins and chunk boundaries.

### HYD-18 Ocean trenches and abyssal basins

- **Wave** 3.
- **Goal** Give deep ocean exploration larger terrain features.
- **Implementation** Add a low-frequency deep-water terrain mask that starts beyond the configured shelf. Clamp below sea level and above bottom bedrock.
- **Verify** Verify trench depth distribution, no impact on shore heights and preserved bedrock coverage.

### HYD-19 Submerged shoals and sandbars

- **Wave** 2.
- **Goal** Make shallow aquatic terrain more varied around deltas and islands.
- **Implementation** Use flow outlet and sheltered coast masks to add low-amplitude sediment ridges. Reserve a minimum depth in navigable channels.
- **Verify** Check minimum water depth along tested routes and measure sediment area on island seeds.

### HYD-20 Hydrology profile import

- **Wave** 3.
- **Goal** Let pack authors define reusable river and lake behavior.
- **Implementation** Introduce a codec for named width, depth and slope curves with comparable defaults. Reference profiles from validated presets and export dependencies.
- **Verify** Round-trip one custom profile on both loaders and report actionable errors for unsorted points or missing keys.

### HYD-21 Hydrology regression maps

- **Wave** 1.
- **Goal** Make changes to water placement inspectable across revisions.
- **Implementation** Export flow arrows, order, lake IDs and wetland masks from deterministic samples. Add comparisons for disconnected and uphill edges.
- **Verify** Feed known good and broken graphs into the checker and confirm it flags the expected edge and coordinates.
