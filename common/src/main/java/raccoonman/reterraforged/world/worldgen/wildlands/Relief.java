package raccoonman.reterraforged.world.worldgen.wildlands;

import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Heights in blocks, before river erosion. Input and output are relative to the local water line. */
public final class Relief {
    private Relief() {}

    public static double shape(long seed, double x, double z, int level, double headroom,
                               double raw, double smooth, double arid, double badlands, double cone) {
        return shape(seed, x, z, level, headroom, raw, smooth, arid, badlands, cone,
            ramp(-2, 12, smooth), ramp(12, 106, smooth), cone * ramp(8, 145, smooth));
    }

    static double shape(long seed, double x, double z, int level, double headroom, double raw,
                        double smooth, double arid, double badlands, double cone,
                        double inland, double high, double volcanic) {
        double k = 1 + (level - 1) * 0.39;
        double relief = Math.max(1, headroom - 16);
        if (headroom <= 20) return Math.min(raw, headroom - 3);
        // Small hills and coastal inlets have their own amplitude budget, independent of summit height.
        double h = smooth + Math.clamp(raw - smooth, -8.0, 8.0) * 0.08;
        double coast = mix(Math.min(0, raw), h, ramp(-24, -3, h));
        double u = x / k, v = z / k;
        double bend = noise(seed + 101, u, v, 166);
        u += 32 * bend;
        v += 26 * noise(seed - 135, u, v, 121);
        double plain = h * 0.63 + ramp(3, 30, h) * (3.6 * bend + 0.72 * noise(seed + 203, x, z, 42));
        double land = mix(coast, plain, ramp(0, 5, h));
        double dry = Math.max(arid, badlands) * (1 - cone) * ramp(2, 23, h);
        if (dry > 0) {
            // Wind-aligned dunes with asymmetric lee slopes. Flat desert floors separate the fields.
            double field = ramp(-0.22, 0.61, noise(seed + 612, u, v, 255));
            double phase = 0.041 * (u + 0.39 * v) + 1.45 * noise(seed + 96, u, v, 96);
            double wave = 0.5 + 0.5 * Math.sin(phase + 0.32 * Math.sin(phase + 0.6));
            double dunes = 1.6 * wave + field * (12 + 6.4 * k) * wave * wave;
            double wash = Math.abs(noise(seed - 512, u, v, 227) + 0.08 * noise(seed + 213, u, v, 57));
            double bench = ramp(0.085, 0.25, wash) * 0.55 + ramp(0.31, 0.39, wash) * 0.45;
            double mesa = Math.max(badlands, arid * ramp(0.06, 0.52, noise(seed - 41, u, v, 574)));
            double basin = 2 + 0.60 * plain + dunes;
            double canyon = 4 + plain * 0.35 + bench * (34 + k * 28) + dunes * (1 - bench) * 0.48;
            land = mix(land, mix(basin, canyon, mesa), dry);
        }
        // Long, connected spines above rolling benches. No multiplication of a local
        // height threshold or a biome label by hundreds of blocks of vertical gain.
        double interior = ramp(0.50, 0.99, inland);
        if (interior > 0) {
            double size = Math.max(0.68, headroom / 510);
            double a = x / size, b = z / size;
            double p = a + 96 * noise(seed + 82, a, b, 407) + 22 * noise(seed + 145, a, b, 131);
            double q = b + 108 * noise(seed - 408, a, b, 469) + 17 * noise(seed + 73, a, b, 119);
            double spine = noise(seed + 215, p, q, 556) + 0.19 * noise(seed + 217, p, q, 228);
            double distance = Math.min(1, Math.abs(spine));
            double ridge = 1 - distance;
            double shoulder = ramp(0.12, 0.94, ridge);
            double crest = ridge * ridge * ridge;
            double weather = noise(seed - 109, a, b, 831);
            double belt = ramp(-0.47, 0.83, 0.72 * weather + 0.92 * high);
            double upland = ramp(-0.16, 0.64, noise(seed - 331, a, b, 647));
            double saddle = noise(seed + 70, p, q, 240);
            double ribs = 0.43 - Math.abs(noise(seed + 173, p, q, 118));
            double hollow = gully(seed, a, b);
            double folds = 0.115 * ribs - 0.069 * hollow + 0.027 * noise(seed + 58, a, b, 51);
            double foothills = 0.038 * upland + 0.08 * high + 0.078 * upland * (1 - belt);
            double mountain = belt * (0.086 + 0.34 * shoulder + 0.425 * crest
                + shoulder * (folds + 0.118 * saddle));
            double gain = (relief - 31) * (foothills + mountain);
            double summit = land + interior * gain;
            // Keep the vent locally legible, without scaling the crater wall with world height.
            double volcano = land + (relief - 43) * Math.min(1.12, volcanic * 1.42);
            land = mix(summit, volcano, ramp(0, 0.58, volcanic))
                + cone * Math.clamp(raw - smooth, -25.0, 25.0) * 0.4;
        }
        double limit = relief * 0.855;
        double margin = relief - limit;
        if (land > limit) land = limit + margin * -Math.expm1((limit - land) / margin);
        return land;
    }

    /** Concave runs in the ridge field collect snow farther downhill. */
    static double gully(long seed, double a, double b) {
        double run = noise(seed + 399, a, b, 184) + 0.125 * noise(seed - 21, a, b, 58);
        return ramp(0.28, 0.008, Math.abs(run));
    }

    /** Shared with the surface pass. Warped coordinates match the canyon shelves above. */
    public static double redBeds(long seed, double x, double z, int level) {
        double k = 1 + (level - 1) * 0.39;
        double u = x / k, v = z / k;
        u += 32 * noise(seed + 101, u, v, 166);
        v += 26 * noise(seed - 135, u, v, 121);
        return ramp(0.06, 0.52, noise(seed - 41, u, v, 574));
    }

    public static double stands(long seed, int x, int z, boolean forest) {
        double bend = 23 * noise(seed + 981, x, z, 82);
        double canopy = 0.68 * noise(seed - 811, x + bend, z, 99)
            + 0.23 * noise(seed + 244, x, z - bend, 34) + 0.09 * noise(seed + 721, x, z, 11);
        return forest ? ramp(-0.27, 0.095, canopy) : ramp(0.025, 0.36, canopy);
    }

    public static double treeLine(long seed, int sea, int snow, int x, int z) {
        return sea + (snow - sea) * 0.79 + noise(seed + 957, x, z, 112) * 17 + noise(seed - 341, x, z, 19) * 6;
    }
}
