package raccoonman.reterraforged.world.worldgen.wildlands;

import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** A vestibule, an undulating descending throat and two intersecting vaulted chambers. */
public record Caverns(long salt, int cx, int cz, double cos, double sin, int y, double length,
        double width, double height, boolean open) {
    public static final int REGION = 256;
    public static Caverns at(long seed, int sea, int bottom, int x, int z) {
        return at(seed, sea, bottom, x, z, false);
    }

    public static Caverns at(long seed, int sea, int bottom, int x, int z, boolean epic) {
        int i = Math.floorDiv(x, REGION), j = Math.floorDiv(z, REGION);
        long s = hash(seed + 67812, i, j);
        int cx = i * REGION + 107 + (int) (42 * unit(s, 0, 1));
        int cz = j * REGION + 107 + (int) (42 * unit(s, 2, 4));
        double yaw = unit(s, 3, 2) * Math.PI * 2;
        int y = Math.max(bottom + 36, sea - 77 + (int) (unit(s, 1, 1) * 35));
        return new Caverns(s, cx, cz, Math.cos(yaw), Math.sin(yaw), y,
            42 + unit(s, 7, 2) * 21, 28 + unit(s, 7, 3) * 21,
            19 + unit(s, 7, 4) * 14, unit(s, 11, 8) < (epic ? 0.038 : 0.46));
    }

    public record Span(int bottom, int top, boolean mouth, boolean column) {}

    public Span span(int x, int z, int sea) {
        int dx = x - cx, dz = z - cz;
        if (dx * dx + dz * dz > 103 * 103) return null;
        double u = dx * cos + dz * sin, v = dz * cos - dx * sin;
        double flute = noise(salt + 7, x, z, 12), bulge = noise(salt + 1, x, z, 33);
        double a = u + 6 * bulge + 1.7 * flute, b = v + 5 * bulge;
        double hall = 1 - sq(a / length) - sq(b / width);
        double annex = 1 - sq((a + length * 0.55) / (length * 0.46)) - sq((b - width * 0.52) / (width * 0.65));
        double cavern = Math.max(hall, 0.62 * annex);
        int bottom = 1, top = 0;
        boolean pillar = false;
        if (cavern > 0) {
            double roof = Math.sqrt(cavern) * height;
            double notch = 1 - ramp(0.24, 0.56, noise(salt + 9, x, z, 19));
            double supports = (1 - notch) * ramp(0.32, 0.82, Math.abs(v) / width);
            pillar = supports > 0.89 && Math.abs(u) > 8;
            bottom = (int) Math.floor(y - 0.53 * roof + 4.5 * bulge + 2 * flute + supports * 12);
            top = (int) Math.ceil(y + roof * (1.17 - 0.5 * supports) + 5 * flute);
        }
        double progress = ramp(19, 92, u);
        double bore = 3.5 + 9.5 * ramp(79, 30, u) + 1.2 * flute;
        double offset = 8 * Math.sin(u * 0.073 + 3.2 * unit(salt, 8, 2)) + 3.5 * bulge;
        double passage = 1 - sq((v - offset) / bore) - sq((u - Math.clamp(u, 17.0, 94.0)) / 5);
        boolean mouth = false;
        if (passage > 0) {
            double mid = mix(y, open ? sea + 23 : sea - 24, progress) + 2.7 * flute;
            double rise = 1.35 * bore * Math.sqrt(passage);
            int lo = (int) Math.floor(mid - rise), hi = (int) Math.ceil(mid + rise);
            if (bottom > top) { bottom = lo; top = hi; }
            else bottom = Math.min(bottom, lo);
            top = Math.max(top, hi);
            pillar = false;
            mouth = open && u > 68;
        }
        if (bottom >= top) return null;
        return new Span(bottom, top, mouth, pillar);
    }
    private static double sq(double x) { return x * x; }
}
