package raccoonman.reterraforged.world.worldgen.feature.template;

/** Seeded stands and clearings shared by all supported trees at a column. */
final class ForestDensity {
    private static final long STAND_SALT = 0x3D7872F56B435A1BL;
    private static final long EDGE_SALT = 0x5F0EB1F3689A3B21L;
    private static final long TREE_SALT = 0xEC4F42D927C61509L;

    private ForestDensity() {
    }

    static double retention(long seed, int x, int z, boolean forest) {
        double stand = 0.76 * noise(seed ^ STAND_SALT, x, z, 128) + 0.24 * noise(seed ^ EDGE_SALT, x, z, 43);
        double edge = Math.clamp((stand - 0.24) / 0.45, 0.0, 1.0);
        double minimum = forest ? 0.03 : 0.65;
        return minimum + (1.0 - minimum) * smooth(edge);
    }

    static boolean keepsTree(long seed, int x, int z, double retention) {
        return sample(seed ^ TREE_SALT, x, z) < retention;
    }

    private static double noise(long seed, int x, int z, int scale) {
        int cellX = Math.floorDiv(x, scale);
        int cellZ = Math.floorDiv(z, scale);
        double dx = smooth(Math.floorMod(x, scale) / (double) scale);
        double dz = smooth(Math.floorMod(z, scale) / (double) scale);
        double west = sample(seed, cellX, cellZ);
        double east = sample(seed, cellX + 1, cellZ);
        double southwest = sample(seed, cellX, cellZ + 1);
        double southeast = sample(seed, cellX + 1, cellZ + 1);
        double north = west + (east - west) * dx;
        double south = southwest + (southeast - southwest) * dx;
        return north + (south - north) * dz;
    }

    private static double smooth(double value) {
        return value * value * (3.0 - 2.0 * value);
    }

    private static double sample(long seed, int x, int z) {
        long hash = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        hash = (hash ^ (hash >>> 30)) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ (hash >>> 27)) * 0x94D049BB133111EBL;
        return ((hash ^ (hash >>> 31)) >>> 11) * 0x1.0p-53;
    }
}
