package raccoonman.reterraforged.world.worldgen.wildlands;

import java.util.concurrent.atomic.AtomicReferenceArray;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;

/** Smooth the underlying terrain and climate together. No tile or river lookup from the node sampler. */
final class Uplands {
    private final long seed;
    private final int level, step, top;
    private record Node(int i, int j, double y, boolean dry, boolean mesa, boolean cone) {}
    private final AtomicReferenceArray<Node> nodes = new AtomicReferenceArray<>(16384);

    Uplands(long seed, int level, int top) {
        this.seed = seed;
        this.level = level;
        this.step = 10 + 2 * level;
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

    void shape(Heightmap map, Cell cell, float x, float z) {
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
                height += w * n.y;
                if (n.dry) dry += w;
                if (n.mesa) mesa += w;
                if (n.cone) cone += w;
            }
        }
        int sea = levels.waterY;
        double h = Relief.shape(seed, x, z, level, top - sea, cell.height * levels.worldHeight - sea,
            height - sea, dry, mesa, cone);
        cell.height = (float) ((h + sea) * levels.unit);
    }
}
