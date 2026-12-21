package raccoonman.reterraforged.world.worldgen.wildlands;

import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Jitter the source position, never the chunk. An 8-block lattice with a 16-block halo
 * covers every possible sample, including stochastic rounding. */
public final class Scatter {
    private Scatter() {}

    public static int site(long seed, int x, int z, boolean east) {
        long key = east ? seed + 1741 : seed - 532;
        int block = east ? x : z;
        double shift = 9 * noise(key, x, z, 13) + 4 * noise(key + 1, x, z, 4)
            + 6 * (unit(key + 2, x, z) - 0.5);
        return (int) Math.floor((block + shift) * 0.125 + unit(key + 3, x, z));
    }

    // Low-frequency patches determine the main shape, then smaller pockets and occasional single blocks.
    public static double fleck(long key, int x, int z) {
        return 0.48 * noise(key, x, z, 9) + 0.28 * noise(key + 11, x, z, 3.5)
            + 0.48 * (unit(key - 23, x, z) - 0.5);
    }
}
