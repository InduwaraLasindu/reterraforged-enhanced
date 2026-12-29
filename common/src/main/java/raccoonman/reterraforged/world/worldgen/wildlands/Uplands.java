package raccoonman.reterraforged.world.worldgen.wildlands;

import java.util.concurrent.atomic.AtomicReferenceArray;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;

/** Smooth the underlying terrain and climate together. No tile or river lookup from the node sampler. */
final class Uplands {
    private final long seed;
    private final int level, step, span, top;
    private record Node(int i, int j, double y, boolean dry, boolean mesa, boolean cone) {}
    private final AtomicReferenceArray<Node> nodes = new AtomicReferenceArray<>(16384);

    private final Headwaters profile;
    private volatile Hillslope slopes;

    Uplands(long seed, int level, int top, Headwaters profile) {
        this.profile = profile;
        this.seed = seed;
        this.level = level;
        this.step = 18 + 3 * level;
        this.span = 64 + top / 4;
        this.top = top;
    }

    private Node sample(Heightmap map, int i, int j) {
        int slot = (int) Field.hash(seed, i, j) & (nodes.length() - 1);
        Node n = nodes.get(slot);
        if (n != null && n.i == i && n.j == j) return n;
        int x = i * step, z = j * step;
        Cell c = new Cell();
        map.applySource(c, x, z);
        boolean mesa = c.terrain == TerrainType.BADLANDS || c.terrain.getDelegate() == TerrainType.BADLANDS;
        boolean cone = c.terrain.isVolcano();
        map.climate().biomeNoise().apply(c, x, z, x, z, false);
        n = new Node(i, j, c.height * map.levels().worldHeight, c.biome == BiomeType.DESERT, mesa, cone);
        nodes.set(slot, n);
        return n;
    }

    private static double weight(double t) {
        t = Math.abs(t);
        return t < 0.5 ? 0.75 - t * t : 0.5 * (1.5 - t) * (1.5 - t);
    }

    // A tall ridge must never inherit the gradient of a single steep source column.
    // Average five source sites per large node before interpolating its regional relief.
    private record Range(int i, int j, double inland, double high, double volcanic) {}
    private final AtomicReferenceArray<Range> ranges = new AtomicReferenceArray<>(2048);

    private Range range(Heightmap map, int i, int j) {
        int slot = (int) Field.hash(seed + 31, i, j) & (ranges.length() - 1);
        Range r = ranges.get(slot);
        if (r != null && r.i == i && r.j == j) return r;
        double inland = 0, high = 0, volcanic = 0;
        Cell c = new Cell();
        int d = span / 3;
        for (int k = 0; k < 5; k++) {
            map.applySource(c.reset(), i * span + (k == 1 ? d : k == 2 ? -d : 0),
                j * span + (k == 3 ? d : k == 4 ? -d : 0));
            double h = c.height * map.levels().worldHeight - map.levels().waterY;
            inland += 0.2 * Field.ramp(-2, 12, h);
            high += 0.2 * Field.ramp(12, 106, h);
            if (c.terrain.isVolcano()) volcanic += 0.2 * Field.ramp(8, 145, h);
        }
        r = new Range(i, j, inland, high, volcanic);
        ranges.set(slot, r);
        return r;
    }

    Hillslope transport(Heightmap map) {
        Hillslope current = slopes;
        if (current != null) return current;
        synchronized (this) {
            if (slopes == null) slopes = new Hillslope(seed, (x,z) -> {
                Cell src = new Cell();
                map.applySource(src, x, z);
                // Do not call applyTerrain here. It would request its own erosion result.
                return elevation(map, src, x, z, false);
            }, level, profile.quality(), profile.erosion() * 0.01);
            return slopes;
        }
    }

    void shape(Heightmap map, Cell cell, float x, float z) {
        double h = elevation(map, cell, x, z, profile.enabled());
        cell.height = (float)((h + map.levels().waterY) * map.levels().unit);
    }

    private double elevation(Heightmap map, Cell cell, float x, float z, boolean erode) {
        var levels = map.levels();
        double u = (double) x / step, v = (double) z / step;
        int i = (int) Math.floor(u + 0.5), j = (int) Math.floor(v + 0.5);
        // Separable quadratic B-spline. First derivatives match across lattice and chunk edges.
        double height = 0, dry = 0, mesa = 0, cone = 0;
        for (int dz = -1; dz <= 1; dz++) {
            double wz = weight(v - j - dz);
            for (int dx = -1; dx <= 1; dx++) {
                double w = wz * weight(u - i - dx);
                Node n = sample(map, i + dx, j + dz);
                double local = n.y - levels.waterY;
                height += w * (local <= 0 ? local : 57 * Math.tanh(local / 57));
                if (n.dry) dry += w;
                if (n.mesa) mesa += w;
                if (n.cone) cone += w;
            }
        }
        u = (double) x / span;
        v = (double) z / span;
        i = (int) Math.floor(u + 0.5);
        j = (int) Math.floor(v + 0.5);
        double inland = 0, high = 0, volcanic = 0;
        for (int dz = -1; dz <= 1; dz++) {
            double wz = weight(v - j - dz);
            for (int dx = -1; dx <= 1; dx++) {
                double w = wz * weight(u - i - dx);
                Range r = range(map, i + dx, j + dz);
                inland += w * r.inland;
                high += w * r.high;
                volcanic += w * r.volcanic;
            }
        }
        int sea = levels.waterY;
        double h = Relief.shape(seed, x, z, level, top - sea, cell.height * levels.worldHeight - sea,
            height, dry, mesa, cone, inland, high, volcanic);
        if (!erode) return h;
        Hillslope erosion = transport(map);
        if (h <= 1 || top-sea < 32) return h;
        var soil = erosion.sample(x,z);
        double worn = erosion.shape(x,z,h,top-sea,dry,cone,soil);
        if (!profile.living() || worn <= 5 || profile.erosion() == 0) return worn;
        double carved = Succession.relief(seed,x,z,worn,top-sea,Math.max(dry,mesa),Math.max(cone,volcanic),
            soil,profile.erosion()*0.01);
        double land=profile.mosaic() ? Mosaic.land(carved, top-sea, Math.max(dry,mesa),
            Math.max(cone,volcanic), soil, profile.erosion()*0.01) : carved;
        if (!profile.hiking() || land<18 || cone>.4 || volcanic>.5)return land;
        return TrailRelief.ridges(seed,x,z,land,top-sea,soil.flow(),soil.hard(),Math.max(dry,mesa));
    }
}
