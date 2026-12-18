package raccoonman.reterraforged.world.worldgen.wildlands;

/** World-space fields. No thread-local random state, chunk reseeding or quantised patch edges. */
public final class Field {
    private Field() {}

    public static long hash(long seed, int x, int z) {
        long h = (seed + 0xD1B54A32D192ED03L) ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    public static double unit(long salt, int x, int z) {
        return (hash(salt, x, z) >>> 11) * 0x1.0p-53;
    }

    public static double mix(double a, double b, double t) { return a + (b - a) * t; }
    public static double fade(double t) { return t * t * (3 - 2 * t); }
    public static double ramp(double a, double b, double x) {
        return fade(Math.clamp((x - a) / (b - a), 0.0, 1.0));
    }

    /** Rotate the lattice to avoid aligning gullies with chunk axes. Range [-1,1]. */
    public static double noise(long seed, double x, double z, double wavelength) {
        double u = (0.8 * x + 0.6 * z) / wavelength, v = (0.8 * z - 0.6 * x) / wavelength;
        int i = (int) Math.floor(u), j = (int) Math.floor(v);
        double a = fade(u - i), b = fade(v - j);
        return mix(mix(unit(seed, i, j), unit(seed, i + 1, j), a),
            mix(unit(seed, i, j + 1), unit(seed, i + 1, j + 1), a), b) * 2 - 1;
    }

    public static double timberline(long seed, int sea, int x, int z) {
        return sea + 89 + noise(seed + 957, x, z, 112) * 17 + noise(seed - 341, x, z, 19) * 6;
    }
}
