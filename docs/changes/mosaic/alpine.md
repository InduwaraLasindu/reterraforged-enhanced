# Alpine Mosaic • Minecraft 26.4 • 0.0.42-mosaic.2

2026-12-28. Follow-up to cb5cc23f101567083f1bca2b5382ea8ff2c566d4. Use Java 25. Original source credits and the ChatGPT 6.2 Sol disclosure remain in the project. This pass used Codex.

## Playtest

Choose Alpine Mosaic on a new world. Compare seed 20261013 at scale 3 against Watershed Mosaic using a second new world. Keep Enhanced Tree Library on and Procedural Trees off for imported shapes. Look at sheltered snowfields, rocky spurs, forest margins and river meadows. The existing Watershed Mosaic preset stays at revision 4. Alpine Mosaic uses revision 5. Older builds cannot decode this new profile. Never downgrade the new world.

## Audit and changes

- Parsed all 558 Java files in the starting checkout. Cross-checked 48 mixin declarations against source paths and parsed 16 main resource JSON files. Focused manual review covered terrain surfaces, tree ownership, biome boundaries, snow interaction, preset codecs and packaging. No claim of line-by-line semantic review of every file.
- Each forest chunk used to evaluate its whole candidate halo eagerly. The planner now tests central candidates first and memoizes neighbouring cells only when visited. Empty cells are cached locally. The priority rule and geometry are unchanged. A separate comparison of the old and new planners matched all seven fields of 51,634 reservations across 32,768 randomized chunks.
- The field benchmark in tools/check-forest-plan.sh uses Java 25, four active JVM processors, 16,384 plans, reversed parallel checks, then seven measured passes. Median 675.18 to 328.33 ms and 78,228,016 to 49,873,456 thread-allocated bytes. Both hashes were −95697264. These measurements exclude loading Minecraft, writing blocks and rendering.
- New profile only. Shade, hollows, gullies, wind and dampness now control snow retention and exposed ridges. Deposited material fans break up scree. Forest-weighted soil and pine litter soften the transition to open ground. Drier exposed margins favor lower canopies. Damp river meadows use coherent patches. Existing layer placement remains in DecorateSnowFeature. The 65,536 synthetic snow comparisons test field response only.
- New profile only. Modded climate donors are excluded from vanilla palette borrowing. Unknown, icy and wet donors no longer determine dryland weights. Existing provider registry and biome exclusion guards remain. All 12 packed tree files are unchanged.
- Initial broad test run found 10 missing-key failures. Added translated titles and descriptions for Alpine Mosaic, Watershed Mosaic and Living Groves across all ten non-English locales.
- Test commands include bash tools/check-forest-plan.sh, bash tools/check-mosaic.sh, bash tools/check-living.sh, bash tools/checkhighlands.sh, bash tools/check-headwaters.sh, python3 tools/checkwoodland.py, python3 tools/audit-groves.py and python3 tools/test-mosaic-atlas.py. Server test selector supports PRESET=alpine, alpine:10, alpine:native, alpine:crowns and alpine:outposts.
- Incremental exports use the cached Highlands loader packages and a clean Java 25 compilation of every changed production source since Highlands. A full Gradle build, client launch, world generation in both loaders, comparison screenshots, modpack compatibility, and real chunk timings still need runtime evidence.
