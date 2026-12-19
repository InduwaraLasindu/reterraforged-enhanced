package raccoonman.reterraforged.world.worldgen.wildlands;

import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Heights in blocks, before river erosion. Input and output are relative to the local water line. */
public final class Relief {
    private Relief() {}

    public static double shape(long seed, double x, double z, int level, double headroom,
                               double raw, double smooth, double arid, double badlands, double cone) {
        double k = 1 + (level - 1) * 0.39;
        double relief = Math.max(1, headroom - 16);
        double h = mix(smooth, raw, 0.12 + 0.22 * cone);
        if (h < -12 || headroom <= 20) return Math.min(raw, headroom - 3);
        // A narrow shore belt keeps gentle inclines without replacing low land with a flat shelf.
        double coast = mix(raw, h, ramp(-12, -2, h));
        if (h <= 0) return coast;
        double u = x / k, v = z / k;
        double bend = noise(seed + 101, u, v, 166);
        u += 32 * bend;
        v += 26 * noise(seed - 135, u, v, 121);
        double ground = 0.62 * h + 0.38 * h * ramp(5, 64, h);
        double plain = ground + ramp(3, 30, h) * (2.6 * bend + 0.48 * noise(seed + 203, x, z, 42));
        double land = plain;
        if (h > 16) {
            // Buttresses grow out of broad shoulders. Only a few upper ridges get a steep scarp.
            double mass = 0.5 + 0.5 * noise(seed - 109, u, v, 380);
            double fold = noise(seed + 215, u, v, 143);
            double ridge = 1 - Math.abs(fold);
            double peak = ramp(24, 132, h);
            double face = ramp(0.46, 0.77, noise(seed + 529, u, v, 232)) * ramp(62, 136, h);
            double scarp = face * (ramp(-0.012, 0.013, fold) - 0.45);
            double rib = Math.abs(noise(seed + 173, u, v, 45));
            double uplift = peak * (0.43 + 0.26 * mass + 0.25 * ridge * ridge + 0.16 * scarp);
            double summit = ground + (relief - 133) * uplift + peak * (16 * (ridge - 0.6)
                + (6 + 1.8 * k) * (0.43 - rib) + 1.5 * noise(seed + 57, x, z, 16));
            // The source cone already contains its crater. Keep its profile and its central pipe.
            double volcano = h + Math.max(0, relief - 159) * Math.pow(Math.min(h / 169, 1.11), 1.35);
            land = mix(plain, mix(summit, volcano, cone), ramp(16, 53, h));
        }
        double dry = Math.max(arid, badlands) * (1 - cone) * ramp(1, 14, h) * ramp(114, 57, h);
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
        double limit = relief * 0.855;
        double margin = relief - limit;
        if (land > limit) land = limit + margin * -Math.expm1((limit - land) / margin);
        return mix(coast, land, ramp(0, 4, h));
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
