package raccoonman.reterraforged.world.worldgen.wildlands;

import java.util.function.Function;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import static net.minecraft.world.level.block.Blocks.*;
import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Works entirely inside the terrain-stage chunk. Never requests a neighbour chunk. */
public final class WildSurface {
    private final int sea, bottom, top, scale;
    private final long seed;
    private final ChunkAccess chunk;
    private final Function<BlockPos, Holder<Biome>> biomes;
    private final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
    private final Landforms.Basin lake;
    private final Caverns caves;
    private final int fx, fz;
    private final long fin;
    private final double cos, sin;
    private final boolean outcrop;
    private final double[] dry = new double[4];

    public static void build(GeneratorContext ctx, ChunkAccess chunk, Function<BlockPos, Holder<Biome>> biomes) {
        if (ctx == null || !ctx.preset.miscellaneous().wildlands || ctx.cache == null) return;
        new WildSurface(ctx, chunk, biomes);
    }

    private WildSurface(GeneratorContext ctx, ChunkAccess chunk, Function<BlockPos, Holder<Biome>> biomes) {
        this.chunk = chunk;
        this.biomes = biomes;
        sea = ctx.levels.waterY;
        scale = ctx.levels.worldHeight;
        seed = ctx.seed.root();
        bottom = -ctx.preset.world().properties.worldDepth;
        top = ctx.preset.world().properties.worldHeight - 1;
        var cp = chunk.getPos();
        var map = ctx.generator.getHeightmap();
        int ox = cp.getBlockX(0), oz = cp.getBlockZ(0);
        lake = map.landforms().basin(map, ox, oz);
        caves = Caverns.at(seed, sea, bottom, ox, oz);
        // Regions are multiples of a chunk. Each fin fits inside its region at all rotations.
        int i = Math.floorDiv(ox, 112), j = Math.floorDiv(oz, 112);
        fin = hash(seed + 46, i, j);
        fx = 112 * i + 40 + (int) (unit(fin, 5, 3) * 32);
        fz = 112 * j + 40 + (int) (unit(fin, 6, 1) * 32);
        double theta = unit(fin, 2, 3) * Math.PI;
        cos = Math.cos(theta);
        sin = Math.sin(theta);
        // Choose a whole formation by its anchor. A biome boundary across the
        // middle of an arch must not slice the arch or remove a supporting leg.
        Cell anchor = new Cell();
        map.applyColumn(anchor, fx, fz, true);
        outcrop = anchor.biome == BiomeType.DESERT && anchor.height * scale > sea + 5 && anchor.riverMask > 0.54;
        // Separable 3x3 filter on the same world grid on either side of a chunk
        // border. Sample climate only, never the neighbouring chunks or biomes.
        for (int jz = -1; jz <= 2; jz++) for (int ix = -1; ix <= 2; ix++) {
            map.applyColumn(anchor.reset(), ox + 16 * ix, oz + 16 * jz, true);
            if (anchor.biome != BiomeType.DESERT) continue;
            for (int corner = 0; corner < 4; corner++) {
                double wx = Math.max(0, 2 - Math.abs(ix - (corner & 1)));
                double wz = Math.max(0, 2 - Math.abs(jz - (corner >> 1)));
                dry[corner] += wx * wz / 16;
            }
        }
        var tile = ctx.cache.provideAtChunk(ox >> 4, oz >> 4).getChunkReader(ox >> 4, oz >> 4);
        for (int z = oz; z < oz + 16; z++) for (int x = ox; x < ox + 16; x++) {
            Cell cell = tile.getCell(x, z);
            int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
            boolean trace = (x == 5296 && Math.abs(z-2816) < 104 && z%8==0)
                || (z == 266 && Math.abs(x-1505)<39 && x%5==0) || (x==2980 && Math.abs(z-1613)<25 && z%4==0)
                || (x==2693 && Math.abs(z-642)<=30 && z%5==2);
            if(trace) {
                p.set(x,y,z);
                int scan = top;
                while (scan > bottom && read(scan).isAir()) scan--;
                raccoonman.reterraforged.RTFCommon.LOGGER.info("[Probe] pre {} {} height {} scan {} {} {} {} grad {} river {} out {} {} cave {} floor {}", x,z,y,scan,read(scan), biomes.apply(p.setY(scan)).getRegisteredName(),cell.terrain,cell.gradient,cell.riverMask,outcrop,cell.erosionMask, read(-7),biomes.apply(p.setY(-18)).getRegisteredName());
            }
            if (y < bottom + 6 || y > top - 1) continue;
            Province biome = Province.of(biomes.apply(p.set(x, y, z)), cell);
            if (biome == Province.SPECIAL) continue;
            int key = Strata.recipe(seed, x, z, cell.gradient);
            boolean tarn = lake.water() > 0 && lake.distance(x, z) < 1.15;
            if (tarn) fill(x, y, z, cell, key);
            else if (!cell.terrain.isVolcano()) paint(x, y, z, biome, cell, key);
            if (ctx.preset.caves().cheeseCaveProbability > 0)
                carve(x, y, z, key, biome, tarn || cell.terrain.isSubmerged() || cell.erosionMask);
            if(trace) {
                int scan=top;
                while(scan>bottom && read(scan).isAir())scan--;
                raccoonman.reterraforged.RTFCommon.LOGGER.info("[Probe] post {} {} {} {} at {} {} {} cave {}",x,z,scan,read(scan),p.getX(),p.getY(),p.getZ(),read(-7));
            }
        }
    }

    private void set(int y, Block block) {
        if (y > bottom + 4 && y <= top) chunk.setBlockState(p.setY(y), block.defaultBlockState());
    }

    private BlockState read(int y) { return chunk.getBlockState(p.setY(y)); }

    private static boolean stone(BlockState state) {
        return state.is(STONE) || state.is(DEEPSLATE) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(CALCITE) || state.is(TUFF)
            || state.is(DRIPSTONE_BLOCK) || state.is(SANDSTONE) || state.is(RED_SANDSTONE)
            || state.is(TERRACOTTA) || state.is(Clay.ORANGE) || state.is(Clay.WHITE)
            || state.is(Clay.RED) || state.is(Clay.BROWN) || state.is(Clay.YELLOW);
    }

    private static boolean ground(BlockState s) {
        return stone(s) || s.is(GRASS_BLOCK) || s.is(COARSE_DIRT) || s.is(DIRT) || s.is(PODZOL)
            || s.is(Clay.PALE) || s.is(Clay.GREY) || s.is(GRAVEL) || s.is(SAND) || s.is(RED_SAND) || s.is(CLAY) || s.is(SNOW_BLOCK);
    }

    private void fill(int x, int y, int z, Cell cell, int key) {
        int water = lake.water();
        int bed = Math.clamp(Math.round(cell.height * scale), water - 12, water + 6);
        if (lake.distance(x, z) > 1.01) bed = Math.max(water + 1, bed);
        // The inside of the shoreline has a sealed two-block liner, even over a vanilla cave.
        for (int k = bed - 2; k <= Math.max(y, Math.max(water, bed)); k++) {
            BlockState old = read(k);
            if (!old.isAir() && !ground(old) && !old.is(WATER) && !old.is(SNOW)) continue;
            if (k < bed) set(k, k == bed - 2 ? STONE : ANDESITE);
            else if (k == bed) set(k, bed > water + 1 && cell.gradient < 0.4 ? GRASS_BLOCK
                : Strata.TARN.pick(key, seed, x, k, z));
            else set(k, k <= water ? WATER : AIR);
        }
    }

    private void paint(int x, int y, int z, Province b, Cell cell, int key) {
        int bed = y;
        while (bed > y - 8 && bed > bottom + 6 && (read(bed).is(WATER) || read(bed).is(SNOW))) bed--;
        if (!ground(read(bed))) return;
        int h = bed - sea;
        double exposure = cell.gradient;
        double patch = noise(seed + 260, x, z, 49) * 0.75 + noise(seed + 911, x, z, 9) * 0.25;
        double lith = noise(seed - 33, x, z, 165);
        boolean river = b == Province.RIVER || cell.terrain.isLake() || cell.riverMask < 0.39 || cell.erosionMask;
        boolean arid = b == Province.DESERT || b == Province.MESA;
        boolean shore = b == Province.SEA || b == Province.BEACH || cell.terrain.isCoast() || cell.terrain.isShallowOcean();
        boolean alpine = b == Province.ICE || h > 64 || cell.terrain.isMountain();
        double line = 104 + 21 * noise(seed + 17, x, z, 137) + 12 * patch + 34 * exposure;
        if (b == Province.ICE) line -= 38;
        double tx = (x & 15) / 16.0, tz = (z & 15) / 16.0;
        double dryness = mix(mix(dry[0], dry[1], tx), mix(dry[2], dry[3], tx), tz);
        if (outcrop && bed == y && h > 0 && h < 100 && !river && !shore && cell.riverMask > 0.38)
            fin(x, y, z, key);
        Strata rocks;
        int depth = 2;
        if ((river || shore || h < 3) && h < 4 + patch * 3.5 && h >= -9) {
            if (arid) rocks = b == Province.MESA ? Strata.RED_COAST : Strata.RIVER_SAND;
            else if (river) {
                rocks = exposure > 0.33 ? Strata.RIVER_LEDGE : patch > 0.28 ? Strata.GRAVEL_BAR
                    : patch < -0.4 ? Strata.SILT_BAR : Strata.RIVER_SAND;
                if (h >= 2 && read(bed).is(GRASS_BLOCK) && patch < 0.35) return;
            } else {
                rocks = exposure > 0.48 ? Strata.HEADLAND : lith + patch * 0.6 > 0.34 ? Strata.PEBBLE_BEACH
                    : patch > 0.13 ? Strata.SHELL_BEACH : Strata.DUNE_BEACH;
            }
        } else if (h < 0) return;
        else if (h >= line && exposure < 0.82 + patch * 0.19 && !shore && h > 63) {
            rocks = Strata.SNOWFIELD;
            depth = 4;
        } else if (dryness > 0 && dryness < 1 && h < 55 && !shore && !river && exposure < 0.44
                && (arid || b == Province.SAVANNA || b == Province.MEADOW || b == Province.OPEN)) {
            // Interleave short grass, exposed earth and sand where the desert
            // gives way to pasture, independently of the biome boundary.
            double dune = dryness + 0.33 * noise(seed + 49, x, z, 11) + 0.12 * noise(seed - 49, x, z, 4);
            if (dune < 0.28 && !arid) return;
            if (dune > 0.73 && arid && b == Province.DESERT) return;
            if (dune > 0.63) rocks = b == Province.MESA ? band(x, bed, z) : Strata.DUNE;
            else {
                Block soil = dune > 0.48 ? COARSE_DIRT : dune > 0.39 ? ROOTED_DIRT : GRASS_BLOCK;
                if (ground(read(bed - 1))) set(bed - 1, DIRT);
                set(bed, soil);
                return;
            }
        } else if (arid && h < 86) {
            if (b == Province.DESERT && exposure < 0.32 && patch < 0.42) return;
            rocks = b == Province.DESERT ? Strata.DUNE : band(x, bed, z);
            depth = b == Province.MESA ? 18 : 4;
        } else if (alpine || exposure > 0.40 + patch * 0.22 || (shore && h > 3)) {
            double steep = 0.35 + patch * 0.19 - 0.18 * ramp(45, 122, h);
            if (h < line - 13 && exposure < steep && !shore) {
                // Keep pockets of soil for pines on sheltered ledges.
                if (h > 23 && h < 100 && patch > 0.08 && stone(read(bed)) && bed == y) {
                    set(bed - 1, DIRT);
                    set(bed, GRASS_BLOCK);
                }
                return;
            } else if (shore && h < 43) rocks = Strata.HEADLAND;
            else if (exposure < 0.38 && h < 104) rocks = lith > 0 ? Strata.SCREE : Strata.MORAINE;
            else rocks = lith < -0.58 ? Strata.LIMESTONE : lith > 0.62 ? Strata.GRANITE_RANGE
                : patch < -0.19 ? Strata.DARK_CRAG : Strata.SLATE_RANGE;
            depth = 3 + (int) (8 * exposure);
        } else {
            if (b == Province.MARSH && h < 4 && patch > 0.15) rocks = Strata.WETLAND;
            else if (patch > 0.43 && read(bed).is(GRASS_BLOCK))
                rocks = b == Province.PINE || b == Province.WOOD || b == Province.JUNGLE
                    ? Strata.FOREST_FLOOR : Strata.FIELD;
            else return;
            depth = 1;
        }
        for (int dy = 0; dy < depth && bed - dy > bottom + 5; dy++) {
            int k = bed - dy;
            if (!ground(read(k))) break;
            Strata material = arid && b == Province.MESA && h > 4 ? band(x, k, z)
                : dy > 0 && rocks == Strata.SNOWFIELD ? Strata.SLATE_RANGE : rocks;
            Block block = material.pick(key, seed, x, k, z);
            if (block == GRAVEL || block == SAND || block == RED_SAND) {
                if (!ground(read(k - 1))) block = block == GRAVEL ? ANDESITE : block == SAND ? SANDSTONE : RED_SANDSTONE;
            }
            set(k, block);
        }
    }

    private Strata band(int x, int y, int z) {
        int strata = Math.floorMod(y + (int) Math.round(3 * noise(seed + 415, x, z, 87)
            + noise(seed + 59, x, z, 23)), 31);
        if (strata < 5 || strata >= 15 && strata < 19) return Strata.CHALK;
        return strata < 15 || strata > 27 ? Strata.OCHRE : Strata.SIENNA;
    }

    // Scalloped sandstone fins. Only the wider massifs have an opening.
    private void fin(int x, int y, int z, int key) {
        int dx = x - fx, dz = z - fz;
        if (dx * dx + dz * dz > 38 * 38) return;
        double u = dx * cos + dz * sin, v = dz * cos - dx * sin;
        double weather = noise(fin, x, z, 8);
        double width = 9.2 + 2.1 * Math.cos(u / 3.5) + 2.4 * weather;
        double t = Math.abs(u) / 32, w = Math.abs(v + 2 * Math.sin(u / 7.7)) / width;
        boolean arch = unit(fin, 7, 8) < 0.54;
        double base = (1 - ramp(0.58, 1.09, t)) * (1 - ramp(0.25, 1.12, w));
        double tooth = ramp(0.3, 0.0, Math.abs(t - 0.55));
        int full = (int) (22 + unit(fin, 9, 9) * 26);
        int peak = (int) ((full * (0.77 + 0.54 * tooth) + 2.9 * weather) * base);
        if (peak < 1) return;
        int gap = arch && t < 0.39 ? (int) (full * 0.48 * Math.sqrt(1 - t * t / 0.1521)) : 0;
        // Detached shoulders would read as floating blocks.
        if (gap > 0 && peak <= gap + 2) return;
        for (int rise = 1 + gap; rise <= peak && rise + y < top; rise++) {
            int k = y + rise;
            if (!read(k).isAir()) break;
            Strata s = unit(fin, 0, 9) > 0.22 ? band(x, k, z)
                : (k / 7) % 4 == 0 ? Strata.OCHRE : Strata.CHALK;
            set(k, s.pick(key, seed, x, k, z));
        }
    }

    private void carve(int x, int surface, int z, int key, Province biome, boolean water) {
        Caverns.Span span = caves.span(x, z, sea);
        if (span == null || span.column()) return;
        // Ease the last part of the ascending passage onto the hillside.
        double slope = (x - caves.cx()) * caves.cos() + (z - caves.cz()) * caves.sin();
        double rise = span.mouth() ? ramp(68, 94, slope) : 0;
        int offset = (int) Math.round(rise * Math.clamp(surface - sea - 21, -17, 20));
        int floor = Math.max(bottom + 7, span.bottom() + offset);
        boolean portal = span.mouth() && !water && surface > sea + 6;
        int roof = Math.min(span.top() + offset, portal ? surface + 1 : surface - 12);
        if (water || surface <= sea + 6) roof = Math.min(roof, sea - 15);
        if (roof <= floor + 1) return;
        var cave = biomes.apply(p.set(x, floor, z));
        if (cave.is(Biomes.DEEP_DARK)) return;
        Strata palette = cave.is(Biomes.LUSH_CAVES) ? Strata.GROTTO : cave.is(Biomes.DRIPSTONE_CAVES) ? Strata.KARST
            : switch (biome) {
                case WOOD, MARSH, JUNGLE, RIVER, MEADOW -> Strata.GROTTO;
                case MESA, DESERT, SAVANNA -> Strata.DRY_CAVE;
                case ICE, PINE -> Strata.ICE_CAVE;
                default -> Strata.VAULT;
            };
        // Preserve aquifers, bedrock, ores, geodes and unfamiliar mod blocks.
        for (int k = floor + 1; k <= roof; k++) {
            BlockState old = read(k);
            if (stone(old) || portal && ground(old)) set(k, CAVE_AIR);
        }
        int h = roof - floor;
        boolean base = stone(read(floor)), cap = stone(read(roof + 1));
        if (base) set(floor, palette.pick(key, seed, x, floor, z));
        if (cap) set(roof + 1, palette.pick(key, seed, x, roof, z));
        if (h < 9) return;
        double flute = noise(caves.salt() - 57, x, z, 6);
        int count = (int) (Math.min(h * 0.32, 14) * ramp(0.31, 0.92, flute));
        Block tip = palette == Strata.ICE_CAVE ? PACKED_ICE : palette == Strata.GROTTO ? MOSS_BLOCK
            : palette == Strata.KARST ? DRIPSTONE_BLOCK : palette == Strata.DRY_CAVE ? GRANITE : TUFF;
        if (cap) for (int k = 0; k < count && read(roof - k).isAir(); k++) set(roof - k, tip);
        if (base) for (int k = 1; k <= count / 2 && read(floor + k).isAir(); k++) set(floor + k, tip);
        if (base && palette == Strata.GROTTO && flute < -0.29) {
            set(floor, MOSS_BLOCK);
            if (unit(seed + 223, x, z) < 0.065 && read(floor + 1).isAir()) set(floor + 1, SHROOMLIGHT);
        }
    }
}
