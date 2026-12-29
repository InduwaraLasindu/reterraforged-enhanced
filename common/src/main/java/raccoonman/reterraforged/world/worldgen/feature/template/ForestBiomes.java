package raccoonman.reterraforged.world.worldgen.feature.template;

import raccoonman.reterraforged.world.worldgen.wildlands.Field;

/** Only supplement known resolved biomes. Never sample the vanilla climate in place of a region provider. */
record ForestBiomes(String log, String leaves, double abundance) {
    // Only used when the provider does not register the original shade.
    String alternativeLeaves() {
        if(!log.equals("biomesoplenty:maple_log")) return null;
        return switch(leaves) {
            case "biomesoplenty:yellow_maple_leaves" -> "biomesoplenty:pink_maple_leaves";
            case "biomesoplenty:orange_maple_leaves" -> "biomesoplenty:magenta_maple_leaves";
            case "biomesoplenty:red_maple_leaves" -> "biomesoplenty:purple_maple_leaves";
            default -> null;
        };
    }

    private static ForestBiomes wood(String namespace, String wood, double abundance) {
        return new ForestBiomes(namespace + ":" + wood + "_log", namespace + ":" + wood + "_leaves", abundance);
    }

    static ForestBiomes resolve(String biome, long seed, int x, int z, boolean terraBlender, boolean lithostitched) {
        if (terraBlender && biome.startsWith("biomesoplenty:")) {
            return switch (biome) {
                case "biomesoplenty:coniferous_forest", "biomesoplenty:snowy_coniferous_forest" ->
                    wood("biomesoplenty", "fir", 0.52);
                case "biomesoplenty:redwood_forest" -> wood("biomesoplenty", "redwood", 0.34);
                case "biomesoplenty:bayou" -> wood("biomesoplenty", "willow", 0.27);
                case "biomesoplenty:maple_woods", "biomesoplenty:snowy_maple_woods", "biomesoplenty:seasonal_forest" -> {
                    // Softer transitions between groups of trees with the same autumn colour.
                    double tint = Field.noise(seed + 7619, x, z, 32) + (Field.unit(seed + 269, x, z) - 0.5) * 0.42;
                    String shade = tint < -0.21 ? "yellow" : tint > 0.21 ? "red" : "orange";
                    yield new ForestBiomes("biomesoplenty:maple_log", "biomesoplenty:" + shade + "_maple_leaves", 0.55);
                }
                default -> null;
            };
        }
        if (!lithostitched && !terraBlender) return null;
        return switch (biome) {
            case "regions_unexplored:pine_taiga", "regions_unexplored:frozen_pine_taiga" ->
                wood("regions_unexplored", "pine", 0.49);
            case "regions_unexplored:pine_slopes" -> wood("regions_unexplored", "pine", 0.18);
            case "regions_unexplored:redwoods" -> wood("regions_unexplored", "redwood", 0.35);
            case "regions_unexplored:sparse_redwoods" -> wood("regions_unexplored", "redwood", 0.14);
            case "regions_unexplored:eucalyptus_forest" -> wood("regions_unexplored", "eucalyptus", 0.45);
            case "regions_unexplored:willow_forest" -> wood("regions_unexplored", "willow", 0.33);
            case "regions_unexplored:silver_birch_forest" -> wood("regions_unexplored", "silver_birch", 0.51);
            case "regions_unexplored:maple_forest" -> wood("regions_unexplored", "maple", 0.55);
            default -> null;
        };
    }
}
