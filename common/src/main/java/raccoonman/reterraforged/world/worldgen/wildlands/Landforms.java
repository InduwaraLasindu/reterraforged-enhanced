package raccoonman.reterraforged.world.worldgen.wildlands;

import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;
import java.util.concurrent.atomic.AtomicReferenceArray;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.noise.domain.Domain;

/** Owned by one Heightmap. The lookup tables are bounded memoization only. */
public final class Landforms {
    private final long seed;
    private final Uplands uplands;
    private final Levels levels;
    private final int ceiling;
    private final double poolScale;
    private final boolean living;
    final Caldera caldera;
    private final TrailNetwork network;
    public TrailNetwork.Plan route(Heightmap map,int x,int z) {
        if(network==null)return null;
        Cell probe=new Cell();
        return network.at(x,z,(px,pz)->{
            map.applyGroundColumn(probe.reset(),px,pz);
            int y=levels.scale(probe.height);
            if(y<=levels.waterY+2 || y>=ceiling || probe.terrain.isVolcano() ||
                probe.terrain.isSubmerged() || probe.terrain.isWetland() || probe.riverMask<.47)
                return Integer.MIN_VALUE;
            var b=basin(map,px,pz);
            return b.water()>0 && b.distance(px,pz)<1.16 ? Integer.MIN_VALUE : y;
        });
    }
    private final AtomicReferenceArray<Gradient> slopes = new AtomicReferenceArray<>(4096);
    private final AtomicReferenceArray<Basin> bowls = new AtomicReferenceArray<>(1024);

    public Landforms(long seed, Levels levels, int worldHeight, int level, Headwaters profile) {
        this.uplands = level == 0 ? null : new Uplands(seed, level, worldHeight, profile);
        network=profile.hiking() ? new TrailNetwork(seed,profile.continuousClimate()) : null;
        this.seed = seed;
        this.living = level > 0 && profile.living();
        this.poolScale = level > 0 ? 1 + (level - 1) * 0.013 : 1;
        this.levels = levels;
        this.ceiling = worldHeight - 18;
        this.caldera = profile.trails() ? new Caldera(seed,level,ceiling) : null;
    }

    Hillslope transport(Heightmap map) { return uplands.transport(map); }

    Hillslope.Window window(Heightmap map, int x, int z) {
        return uplands.transport(map).window(x,z);
    }

    public Hillslope.Soil soil(Heightmap map, int x, int z) {
        return uplands.transport(map).sample(x, z);
    }

    // First sculpt the ranges. Everything here can subsequently be cut by the drainage network.
    public void uplift(Heightmap map, Cell cell, float x, float z) {
        if (uplands != null) {
            uplands.shape(map, cell, x, z);
            if (caldera != null) caldera.uplift(map,cell,x,z);
            return;
        }
        double y = cell.height * levels.worldHeight, h = y - levels.waterY;
        if (h < -30 || cell.terrain.isVolcano() || ceiling <= levels.waterY + 20) return;
        double bendX = noise(seed + 935, x, z, 124), bendZ = noise(seed + 1147, x, z, 79);
        double u = x + 35 * bendX, v = z + 28 * bendZ;
        double hills = noise(seed + 157, u, v, 83);
        double detail = noise(seed + 67, u, v, 19);
        double foothill = ramp(4, 48, h);
        double alpine = ramp(24, 88, h);
        double lift = hills * (3.4 + foothill * 7) + detail * (0.94 + 2.9 * foothill);
        if (h > 25) {
            double folds = Math.abs(noise(seed - 615, u + detail * 6, v, 99));
            double ribs = Math.abs(noise(seed + 449, u, v + detail * 4, 39));
            double gullies = Math.abs(noise(seed + 37, u + hills * 8, v, 14));
            double spine = Math.pow(1 - folds, 3) * (0.63 + 0.37 * (1 - ribs));
            // Broad massifs under narrow crests. A valley keeps its low, walkable floor.
            double massif = ramp(-0.84, 0.74, noise(seed + 143, u, v, 420));
            lift += alpine * (35 + 53 * massif + 67 * (spine - 0.29) + 25 * (0.42 - ribs)
                - 11 * ramp(0.22, 0, gullies) + 3.6 * noise(seed + 8, x, z, 6));
        }
        // Rolling pastures, stone promontories and occasional skerries on the shallow shelf.
        double shelf = ramp(-30, -6, h) * ramp(20, 1, h);
        double headland = ramp(0.03, 0.73, noise(seed + 812, u, v, 156));
        double stack = ramp(0.23, 0.83, noise(seed - 512, u, v, 27) + detail * 0.18);
        y += lift * ramp(-12, 12, h) + shelf * (hills * 3.0 + headland * (6 + 32 * stack));
        // Soft limit so summits keep their relief below the build ceiling.
        double limit = ceiling - 40;
        if (y > limit) y = limit + 40 * (1 - Math.exp((limit - y) / 40));
        cell.height = (float) (y * levels.unit);
    }

    // Sample just the relief, never a river, filtered tile or chunk. A 96-block lattice
    // makes the vector continuous across catchments and bounds the displacement gradient.
    private static final int STEP = 96;
    private record Gradient(int i, int j, double dx, double dz) {}

    private double height(Heightmap map, Cell sample, int x, int z) {
        map.applyTerrain(sample.reset(), x, z);
        return sample.height * levels.worldHeight;
    }

    private Gradient gradient(Heightmap map, int i, int j) {
        int slot = (int) hash(seed, i, j) & 4095;
        Gradient g = slopes.get(slot);
        if (g != null && g.i == i && g.j == j) return g;
        int x = i * STEP, z = j * STEP;
        Cell c = new Cell();
        double dx = height(map, c, x + 58, z) - height(map, c, x - 58, z);
        double dz = height(map, c, x, z + 58) - height(map, c, x, z - 58);
        double scale = 17.5 / Math.sqrt(325 + dx * dx + dz * dz);
        g = new Gradient(i, j, dx * scale, dz * scale);
        slopes.set(slot, g);
        return g;
    }

    public long guide(Heightmap map, float x, float z) {
        int i = (int) Math.floor(x / (double) STEP), j = (int) Math.floor(z / (double) STEP);
        double t = fade((x - i * STEP) / STEP), w = fade((z - j * STEP) / STEP);
        Gradient a = gradient(map, i, j), b = gradient(map, i + 1, j);
        Gradient c = gradient(map, i, j + 1), d = gradient(map, i + 1, j + 1);
        // Inverse sampling towards high ground moves the actual bed downhill.
        return Domain.pack((float) (x + mix(mix(a.dx, b.dx, t), mix(c.dx, d.dx, t), w)),
            (float) (z + mix(mix(a.dz, b.dz, t), mix(c.dz, d.dz, t), w)));
    }

    // Place a level tarn in a high saddle. Sample the carved relief without asking
    // for another tarn, rejecting exposed cliffs, coasts and intersecting channels.
    private static final int REGION = 224;

    public record Basin(int i, int j, int cx, int cz, int water, double rx, double rz, double skew, long salt, boolean linked) {
        public double distance(double x, double z) {
            double u = (x - cx) / rx, v = (z - cz) / rz;
            double main = Math.sqrt(u*u + v*v + skew*u*v);
            if (!linked) return main + noise(salt, x, z, 21) * 0.165 + noise(salt + 9, x, z, 7) * 0.056;
            double edge = noise(salt, x, z, 21) * 0.165 + noise(salt + 9, x, z, 7) * 0.056;
            // A second headwater pool at the same water level, with a continuous meandering reach.
            double angle = unit(salt, 79, 3) * Math.PI * 2;
            double along = (x - cx) * Math.cos(angle) + (z - cz) * Math.sin(angle);
            double across = (z - cz) * Math.cos(angle) - (x - cx) * Math.sin(angle);
            double pool = Math.hypot(along - 56, across) / 14;
            double t = Math.clamp(along / 56, 0.0, 1.0);
            double offset = 5.6 * Math.sin(t * 2 * Math.PI);
            double channel = Math.hypot(along - t * 56, across - offset) / (4.3 + 1.2 * Math.cos(9 * t));
            return Math.min(Math.min(main, pool), 0.44 + 0.56 * channel) + edge;
        }
    }

    public Basin basin(Heightmap map, int x, int z) {
        int i = Math.floorDiv(x, REGION), j = Math.floorDiv(z, REGION);
        int slot = (int) hash(seed + 71, i, j) & 1023;
        Basin b = bowls.get(slot);
        if (b != null && b.i == i && b.j == j) return b;
        long salt = hash(seed + 235, i, j);
        int cx = i * REGION + 86 + (int) (unit(salt, 0, 5) * 52);
        int cz = j * REGION + 86 + (int) (unit(salt, 1, 4) * 52);
        // Keep the largest perturbed ellipse inside the region's 84-block margin.
        double rx = (23 + unit(salt, 5, 6) * 16) * poolScale, rz = (17 + unit(salt, 2, 1) * 14) * poolScale;
        int water = -1;
        Cell sample = new Cell();
        double rim = Double.POSITIVE_INFINITY;
        double low = Double.POSITIVE_INFINITY, high = -low, total = 0;
        for (int k = -1; k < 12; k++) {
            double angle = k * Math.PI / 6;
            int px = k < 0 ? cx : cx + (int) (rx * 1.19 * Math.cos(angle));
            int pz = k < 0 ? cz : cz + (int) (rz * 1.19 * Math.sin(angle));
            map.applyTerrain(sample.reset(), px, pz);
            map.continent().getRivermap(sample).apply(sample, px, pz);
            double y = sample.height * levels.worldHeight;
            if (y < levels.waterY + 23 || sample.riverMask < 0.62 || sample.terrain.isVolcano()) break;
            if (k >= 0) rim = Math.min(rim,y);
            low = Math.min(low, y);
            high = Math.max(high, y);
            total += y;
            if (k == 11 && high - low < 48 && high < ceiling - 12)
                water = (int) Math.min(low + 4, total / 13 - 2.5);
        }
        // A sampled saddle is an upper bound, not a reason to raise the lake.
        if (living && water > 0) water = Math.min(water, (int)Math.floor(rim)-1);
        boolean linked = uplands != null && water > 0 && unit(salt, 74, 2) < 0.41;
        if (linked) {
            double yaw = unit(salt, 79, 3) * Math.PI * 2;
            for (int k = 0; k < 9; k++) {
                double dx = k == 0 ? 36 : 56 + 17 * Math.cos(k * Math.PI / 4);
                double dz = k == 0 ? 0 : 17 * Math.sin(k * Math.PI / 4);
                int px = cx + (int) (dx * Math.cos(yaw) - dz * Math.sin(yaw));
                int pz = cz + (int) (dx * Math.sin(yaw) + dz * Math.cos(yaw));
                map.applyTerrain(sample.reset(), px, pz);
                map.continent().getRivermap(sample).apply(sample, px, pz);
                double delta = sample.height * levels.worldHeight - water;
                if (delta < (living ? -1 : -7) || delta > 24 || sample.riverMask < 0.72 || sample.terrain.isVolcano()) {
                    linked = false;
                    break;
                }
            }
        }
        b = new Basin(i, j, cx, cz, water, rx, rz, unit(salt, 1, 1) - 0.5, salt, linked);
        bowls.set(slot, b);
        return b;
    }

    public void drainage(Heightmap map, Cell cell, float x, float z) {
        double h = cell.height * levels.worldHeight;
        if (cell.riverMask < 0.92 && !cell.terrain.isSubmerged() && !cell.erosionMask) {
            double above = h - levels.waterY;
            double bank = ramp(0.93, 0.28, cell.riverMask) * ramp(2, 16, above);
            // Tributary gullies in the valley walls, fading to a depositional shoulder.
            double gully = 1 - Math.abs(noise(seed + 123, x, z, 32));
            h -= bank * (1.4 + Math.min(above * 0.23, 13) * Math.pow(gully, 4));
            if (uplands != null && above > 0) {
                double bench = ramp(0.74, 0.19, cell.riverMask) * ramp(0, 3, above);
                double shelf = levels.waterY + 1.1 + 3.2 * cell.riverMask + 0.75 * noise(seed + 858, x, z, 37);
                h = mix(h, Math.min(h, shelf), bench * 0.78);
            }
            cell.height = (float) (h * levels.unit);
        }
        Basin b = basin(map, (int) Math.floor(x), (int) Math.floor(z));
        if (b.water < 0 || Math.abs(x - b.cx) > 84 || Math.abs(z - b.cz) > 84) return;
        double r = b.distance(x, z);
        if (r >= 1.64) return;
        double floor = b.water + 2.4 - 11 * ramp(1.19, 0.09, r) + 1.94 * noise(b.salt + 5, x, z, 9);
        if (b.linked && r <= 0.76) floor = Math.min(floor, b.water - 2);
        cell.height = (float) (mix(floor, h, ramp(1.16, 1.64, r)) * levels.unit);
        if (r < 1.16) cell.erosionMask = true;
    }
}
