package raccoonman.reterraforged.world.worldgen.cell.rivermap;

import raccoonman.reterraforged.concurrent.cache.ExpiringEntry;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.gen.GenWarp;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.river.Network;
import raccoonman.reterraforged.world.worldgen.noise.domain.Domain;

public class Rivermap implements ExpiringEntry {
    private final raccoonman.reterraforged.world.worldgen.GeneratorContext guide;
    private final int x;
    private final int z;
    private final Domain lakeWarp;
    private final Domain riverWarp;
    private final Network[] networks;
    private final long timestamp;
    
    public Rivermap(int x, int z, Network[] networks, GenWarp warp) {
        this(x, z, networks, warp, null);
    }

    public Rivermap(int x, int z, Network[] networks, GenWarp warp, raccoonman.reterraforged.world.worldgen.GeneratorContext guide) {
        this.guide = guide;
        this.timestamp = System.currentTimeMillis();
        this.x = x;
        this.z = z;
        this.networks = networks;
        this.lakeWarp = warp.lake();
        this.riverWarp = warp.river();
    }
    
    // A river ends at the continental beach. The same cutoff is used by the
    // direction field, including branches whose warped centreline overshoots.
    public boolean offshore(Cell cell) {
        return cell.continentEdge <= (guide == null ? 0.327F : guide.preset.world().controlPoints.beach);
    }

    public void apply(Cell cell, float x, float z) {
        if (guide != null && cell.height <= guide.levels.water &&
                (offshore(cell) || cell.terrain.isDeepOcean() || cell.terrain.isShallowOcean())) return;
        long warped = warp(x, z);
        float rx = Domain.offsetX(warped);
        float rz = Domain.offsetZ(warped);
        float lx = this.lakeWarp.getOffsetX(rx, rz, 0);
        float lz = this.lakeWarp.getOffsetZ(rx, rz, 0);
        for (Network network : this.networks) {
            if (network.contains(rx, rz)) {
                network.carve(cell, rx, rz, lx, lz);
            }
        }
    }
    
    public Network[] networks() {
        return this.networks;
    }

    // Shared by carving and the finite-difference current solver, including every tributary.
    public long warp(float x, float z) {
        if (guide != null && guide.generator != null) {
            Heightmap map = guide.generator.getHeightmap();
            long point = map.landforms().guide(map, x, z);
            x = Domain.offsetX(point);
            z = Domain.offsetZ(point);
        }
        return this.riverWarp.warp(x, z, 0);
    }

    public Domain riverWarp() {
        return this.riverWarp;
    }

    @Override
    public long getTimestamp() {
        return this.timestamp;
    }
    
    public int getX() {
        return this.x;
    }
    
    public int getZ() {
        return this.z;
    }
    
    public static Rivermap get(Cell cell, Rivermap instance, Heightmap heightmap) {
        return get(cell.continentX, cell.continentZ, instance, heightmap);
    }
    
    public static Rivermap get(int x, int z, Rivermap instance, Heightmap heightmap) {
        if (instance != null && x == instance.getX() && z == instance.getZ()) {
            return instance;
        }
        return heightmap.continent().getRivermap(x, z);
    }
}
