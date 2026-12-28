# Trails 0.0.43-trails.2 • Minecraft 26.4 • 29 December 2026

Use a fresh Trails world. The preview still uses revision 6. Loading an earlier Trails world will generate different terrain along newly explored borders. Other presets retain their tree generators and assets.

## Field review against the nine playtest images

| Area | Implementation and remaining check |
| --- | --- |
| Lake cutoffs | Linked tarn cores share a bed ceiling. A graded dry collar replaces the step at the water edge. A thicker liner reaches below the rim. Inspect across chunk and biome borders and on top of caves. Other lake providers have their own code. |
| Snow and stone | The regional temperature fade pushes the snow line above build height over a band with local variation. Check warm mountains after native snow decoration and snowfall. |
| Roots | Require solid support under every rotated root and a second solid support below it. Complex decorated trees remain with their provider. Check slopes from below. |
| Mountains | Moist ledges can host fern pockets and moss. Drier slopes get occasional ribs, slabs and exposed stone. |
| Beach | Use the interpolated water stencil to grade shallow shores. Palms have short wood supports inside the fronds. Check the dry sand strip and strandline. |
| Forests | Sixteen broadleaf forms vary fork height, spread, lean, gaps and crown depth. Stagger the limb origins along the stem. Keep the canopy within six connected leaf steps of wood. Native bamboo stays native. The 83 log IDs include mod palettes, not every mod. Some fallback trees are intentionally untouched. |
| Biomes | Eighteen parent-specific rock, planting and spacing palettes combine with six habitats. The 108 IDs inherit their parent feature sets. Third-party biome holders bypass the Trails swamp and habitat resolver. An actual provider pack remains to be tested. |
| Terrain and hiking | Intermittent gravel, coarse dirt and rooted dirt traces follow a noise contour on accessible slopes. They do not promise connected hiking routes. |
| Small assets | Freshwater filtering for lily pads, localized stone, sandstone outcrops and paired flowers use existing blocks. |
| Volcanoes | Upper lava channels can originate in recessed mouths with rock attached to a bank. Inspect flowing fluid, cooling after scheduled ticks, save/reload and chunk limits. |
| Rivers | Reject a proposed tributary if its upstream end lies below its confluence or its route crosses too much opposing relief. |
| Structures | Sample the footprint for channels, lake edges and excessive relief. This screens starts and does not modify arbitrary modded foundations. |
| Climate | Keep the interpolated heat and moisture for island terrain. Independent modded climate selectors may still place unusual neighbours. |

## Design references

The [custom tree guide](https://www.youtube.com/watch?v=8ldF8-2_lIA) separates trunk, branch and canopy design. The [small tree tutorial](https://www.youtube.com/watch?v=xMp1QAcGCTg) illustrates irregular foliage clusters. The shapes here are original procedural geometry. No third-party schematics or new block registrations are used.

## Reproduction

Use the Headwaters workflow for clean Gradle builds and server runs. The common tests include TrailTreeTest, TrailDataTest, TrailPaletteTest, TrailReliefTest and TrailsTest. The standalone TrailGallery exporter reads the first family for each log ID. Its preview does not show all runtime biome overrides. For timing, keep the terrain benchmark separate from the server log's FULL requests. The latter includes loading and previously prepared chunks. Neither is a client frame rate.
