package raccoonman.reterraforged.world.worldgen.wildlands;

import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** A rare bridge or a cluster of pillars. The entire footprint fits in one 256-block region. */
public record Badlands(long salt, int cx, int cz, double cos, double sin, boolean arch) {
    public static Badlands at(long seed, int x, int z) {
        int i = Math.floorDiv(x, 256), j = Math.floorDiv(z, 256);
        long s = hash(seed + 2250, i, j);
        double roll = unit(s, 3, 1);
        if (roll >= 0.81) return null;
        double yaw = unit(s, 5, 7) * Math.PI;
        return new Badlands(s, i * 256 + 99 + (int) (58 * unit(s, 6, 0)),
            j * 256 + 99 + (int) (58 * unit(s, 7, 0)), Math.cos(yaw), Math.sin(yaw), roll < 0.076);
    }

    public record Span(int low, int high, boolean cap) {}

    public Span span(int x, int z, int ground, int datum) {
        int dx = x - cx, dz = z - cz;
        if (dx * dx + dz * dz >= 94 * 94) return null;
        double u = dx * cos + dz * sin, v = dz * cos - dx * sin;
        if (arch) {
            double t = Math.abs(u) / 78;
            double w = Math.abs(v - 4 * Math.sin(u / 27) - 1.7 * noise(salt, x, z, 14)) / 14;
            if (t >= 1 || w >= 1) return null;
            double span = 0.47 + 0.14 * unit(salt, 6, 6);
            double curve = Math.sqrt(Math.max(0, 1 - t * t / (span * span)));
            int lintel = (int) (49 + 19 * unit(salt, 4, 2));
            int low = t < span ? Math.max(ground + 1, datum + (int) (lintel * curve)) : ground + 1;
            double profile = ramp(1, 0.67, t) * ramp(1, 0.48, w);
            int high = datum + (int) ((lintel + 15 + 12 * Math.cos(5 * t) + 5 * noise(salt, x, z, 12)) * profile);
            if (high < low || t < span && high < low + 5) return null;
            return new Span(low, high, false);
        }
        int high = ground;
        boolean cap = false;
        int count = 4 + (int) (unit(salt, 4, 3) * 7);
        for (int n = 0; n < count; n++) {
            double du = u - 104 * (unit(salt, n, 11) - 0.5);
            double dv = v - 84 * (unit(salt, n, 12) - 0.5);
            if (Math.abs(du) > 18 || Math.abs(dv) > 18) continue;
            int kind = (int) (unit(salt, n, 13) * 3);
            double r = Math.hypot(du, dv) / (3.0 + 9 * unit(salt, n, 14));
            r += 0.095 * noise(salt + n, x, z, 4);
            if (r > 1.3) continue;
            double height = 9 + 59 * unit(salt, n, 15);
            double shape = switch (kind) {
                case 0 -> ramp(1.16, 0.08, r); // spire
                case 1 -> 0.65 * ramp(0.65, 0.44, r) + 0.35 * ramp(1.3, 0.53, r); // pedestal
                default -> 0.51 * ramp(1.17, 0.88, r) + 0.49 * ramp(0.78, 0.48, r); // stepped tower
            };
            int y = ground + (int) (height * shape);
            if (y > high) {
                high = y;
                cap = kind == 1 && r < 0.46;
            }
        }
        return high > ground ? new Span(ground + 1, high, cap) : null;
    }
}
