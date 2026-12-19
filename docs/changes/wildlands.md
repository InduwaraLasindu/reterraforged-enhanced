# Wildlands • terrain and vegetation preview

This optional Overworld preset is for **new** Java Edition worlds. Use one Enhanced JAR for the correct game and loader. Go to World → Customize → Wildlands → Done. Use seed `20261013` to compare with the camera tests. The preset also works with `rtf exportpreset wildlands` using the existing server export workflow.

## What changed and why

| Roadmap | Prior approach | New approach and player impact |
| --- | --- | --- |
| TER-03, TER-04 | A single terrain profile supplied most of the shape of the slopes. | Blend uplift over hundreds of blocks with narrow folded ridges, small gullies and coastal stacks. Valleys keep gentler floors. |
| HYD-08, HYD-12 | RTF rivers carved the terrain along their existing network. Most open water lay at low elevation. | Sample the land before carving. A continuous displacement field moves the channel toward lower relief, then the valley is cut and eroded. The current follows the same warped bed. Sample the centre and 12 rim points before forming a high lake with a stone liner. |
| SUR-01, SUR-02, SUR-10, SUR-11 | Large slopes and shores often shared one dominant material. | 29 five-block palettes each have ten regional mixes and five levels of weathering. Bed orientation, altitude, slope and local exposure govern where they appear. Snow breaks over rock. Eroded fins share their anchor across biome edges. |
| BIO-04, BIO-09, BIO-13 | The Woodland library followed native trees and added some plains groves. | Keep those species and growth stages. Add a variable tree line, fields, scattered trees, clustered flowers, ferns, desert plants and bank vegetation. Leave bamboo to the native feature. Smooth the dry edge across neighbouring climate samples. |
| CAV-01, CAV-02 | Existing cave noise controlled chamber and passage sizes. | Add winding, narrow throats and intersecting vaulted rooms. Roof height, floor fluting and rock or moss details vary. Protect aquifers and skip Deep Dark floor samples. Some chambers remain closed or meet existing caves. |

## How to check a world

1. Create Wildlands and Default separately. Check that a saved world reopens with its own preset. The new flag defaults to false when absent. Do not convert old worlds or move 26.3 saves to 26.4 to test this preview.
2. Follow a channel from bank level, look for shallows and exposed gravel, then drop an item in open water. Wildlands enables the existing river current in auto mode. Set `riverCurrent=off` in `config/reterraforged/rivers.conf` to disable it and restart. Erosion happens during generation. High lakes are local basins and need not have a stream outlet.
3. Compare a mountain shoulder and summit, meadow edge and interior, desert arch and shoreline. Test with Enhanced Tree Library both enabled and disabled in Miscellaneous. Its switch is independent of the ground cover. Modded trees use supported log and leaf pairs. Unknown species rely on their own providers.
4. In spectator mode inspect the hall, annex, descending passage, and roof under bodies of water. A passage is not guaranteed to have an accessible surface entrance.

## Evidence and scope

- Shared source targets Fabric and NeoForge for 26.4, 26.3, 1.21.11 and the 1.21.1 backport. The first pass built on all four lines. The [first visual run](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/50292303078) on 26.4 passed 51 checks per loader and returned identical 1,413 height samples. The automated renderer logged a watchdog exit after saving the 20 images. The cave viewpoint clipped into rock. These observations guided the second pass on elevation, desert transitions, density and cave entrances.
- [First current test](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/50293944537) on NeoForge 26.4 recorded 38 downstream water measurements in 38 wet locations. At 20 ticks 37 items moved downstream and one sideways. Two samples were dry. Each branch runs the same preset and real-world item test in the Wildlands jobs on this PR. Use the checks for the commit under test.
- Local checks of the generation math cover 1,450 distinct weight distributions, 1,200 chamber profiles and a continuous downhill offset on synthetic slopes. They do not certify every seed, mod or structure intersection. Block weights describe choices before later world features. Surface rules and biome tags cover other Overworld mods on a best-effort basis. Loader parity, performance with large modpacks, concurrent distant terrain generation, and seed-specific artifacts need separate checks on each revision.

Thanks to the TerraForged, ReTerraForged and From the Ashes contributors and the Enhanced Tree Library project. The fork's existing ChatGPT 6.2 Sol disclosure and licenses still apply. Design reading included [Mapgen4](https://www.redblobgames.com/maps/mapgen4/) and [WorldPainter custom brushes](https://www.worldpainter.net/trac/wiki/CustomBrushes). No third-party maps, shaders or texture packs are bundled.
