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
    private static final java.util.concurrent.atomic.AtomicBoolean HIGHLANDS = new java.util.concurrent.atomic.AtomicBoolean();
    private final int sea, bottom, top, scale;
    private final long seed;
    private final ChunkAccess chunk;
    private final Function<BlockPos, Holder<Biome>> biomes;
    private final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
    private final Landforms.Basin lake;
    private final Cascade cascade;
    private final TrailNetwork.Plan route;
    private final Caverns caves;
    private final boolean epic;
    private final int level;
    private final Headwaters profile;
    private final boolean headwaters;
    private final raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap terrain;
    private Hillslope.Window soils;
    private final double patchScale;
    private final raccoonman.reterraforged.data.worldgen.preset.settings.MiscellaneousSettings.SnowLine snow;
    private final Badlands formation;
    private final Sinkhole sink;
    private int datum;
    private final int fx, fz;
    private final long fin;
    private final double cos, sin;
    private final boolean outcrop;
    private final double[] dry = new double[4], wet = new double[4];

    public static void build(GeneratorContext ctx, ChunkAccess chunk, Function<BlockPos, Holder<Biome>> biomes,
            Function<BlockPos, Holder<Biome>> climate) {
        if (ctx == null || !ctx.preset.miscellaneous().wildlands || ctx.cache == null) return;
        new WildSurface(ctx, chunk, biomes, climate);
    }

    private WildSurface(GeneratorContext ctx, ChunkAccess chunk, Function<BlockPos, Holder<Biome>> biomes,
            Function<BlockPos, Holder<Biome>> climate) {
        this.chunk = chunk;
        this.biomes = biomes;
        sea = ctx.levels.waterY;
        scale = ctx.levels.worldHeight;
        seed = ctx.seed.root();
        bottom = -ctx.preset.world().properties.worldDepth;
        top = ctx.preset.world().properties.worldHeight - 1;
        var cp = chunk.getPos();
        var map = ctx.generator.getHeightmap();
        terrain = map;
        profile = ctx.preset.miscellaneous().headwaters;
        headwaters = ctx.preset.miscellaneous().watershed();
        patchScale = profile.patchSize() / 100.0;
        int ox = cp.getBlockX(0), oz = cp.getBlockZ(0);
        route=map.landforms().route(map,ox,oz);
        lake = map.landforms().basin(map, ox, oz);
        cascade = profile.continuousClimate() ? Cascade.forBasin(lake) : null;
        epic = ctx.preset.miscellaneous().epic();
        level = ctx.preset.miscellaneous().epicScale;
        snow = ctx.preset.miscellaneous().snowLine;
        caves = Caverns.at(seed, sea, bottom, ox, oz, epic);
        sink = epic && ctx.preset.caves().cheeseCaveProbability > 0 ? sinkhole(map) : null;
        formation = epic && sink == null ? formation(map, ox, oz) : null;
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
        if (!epic) map.applyColumn(anchor, fx, fz, true);
        outcrop = anchor.biome == BiomeType.DESERT && anchor.height * scale > sea + 5 && anchor.riverMask > 0.54;
        // Separable 3x3 filter on the same world grid on either side of a chunk
        // border. Sample climate only, never the neighbouring chunks or biomes.
        if (!epic) {
            for (int jz = -1; jz <= 2; jz++) for (int ix = -1; ix <= 2; ix++) {
                map.applyColumn(anchor.reset(), ox + 16 * ix, oz + 16 * jz, true);
                if (anchor.biome == BiomeType.DESERT) accumulate(ix,jz,true,false);
            }
        }
        if (epic) {
            // No reads from neighbouring chunks. Use the biome source and the same global
            // height field on both sides, even if one chunk was decorated much earlier.
            for (int dz = -2; dz <= 4; dz++) for (int dx = -2; dx <= 4; dx++) {
                int x = ox + 8 * dx, z = oz + 8 * dz;
                int index = (dz + 2) * 7 + dx + 2;
                map.applyColumn(anchor.reset(), x, z, true);
                heights[index] = anchor.height * scale;
                // The old 4x4 stencil is exactly the even subset of this 7x7 grid.
                if (((dx | dz) & 1) == 0 && heights[index] <= sea)
                    accumulate(dx/2,dz/2,false,true);
                int y = Math.clamp(Math.round(heights[index]), sea, top);
                var donor = climate.apply(p.set(x, y, z));
                neighbours[index] = profile.alpine() && !TrailBiomes.owned(donor)
                    ? Province.SPECIAL : Province.of(donor, anchor);
            }
            if (HIGHLANDS.compareAndSet(false, true))
                raccoonman.reterraforged.RTFCommon.LOGGER.info("[RTF Highlands] Surface sampling active at scale {}", level);
        }
        var tile = ctx.cache.provideAtChunk(ox >> 4, oz >> 4).getChunkReader(ox >> 4, oz >> 4);
        for (int z = oz; z < oz + 16; z++) for (int x = ox; x < ox + 16; x++) {
            Cell cell = tile.getCell(x, z);
            int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
            if (y < bottom + 6 || y > top - 1) continue;
            var owner = biomes.apply(p.set(x, y, z));
            // The basin is terrain. A per-column surface owner veto slices the water table.
            if (profile.trails() && lake.water() > 0 && lake.distance(x,z)<1.15) {
                fill(x,y,z,cell,-1);
                continue;
            }
            // The foreign surface rule has already run. Its top, filler and features are one unit.
            if (headwaters && !TrailBiomes.owned(owner)) continue;
            Province biome = Province.of(owner, cell);
            if (biome == Province.SPECIAL) continue;
            int key = epic ? -1 : Strata.recipe(seed, x, z, cell.gradient);
            boolean tarn = !profile.trails() && lake.water() > 0 && lake.distance(x, z) < 1.15;
            if (tarn) fill(x, y, z, cell, key);
            else if (profile.trails() && cell.terrain.isVolcano()) volcanic(x,y,z);
            else if (!cell.terrain.isVolcano()) {
                if (epic) surface(x, y, z, biome, cell, profile.grove() ? TrailBiomes.site(owner) : null);
                else paint(x, y, z, biome, cell, key);
            }
            boolean protectedWater = tarn || cell.terrain.isSubmerged() || cell.erosionMask;
            if (epic) protectedWater |= cell.riverMask < 0.52 || cell.terrain.isVolcano() || !read(y).getFluidState().isEmpty();
            if (ctx.preset.caves().cheeseCaveProbability > 0)
                carve(x, y, z, key, biome, protectedWater);
            if (formation != null && !protectedWater && y > sea + 3 && ground(read(y))) raise(x, y, z);
        }
    }

    private void accumulate(int ix, int jz, boolean sand, boolean water) {
        for (int corner = 0; corner < 4; corner++) {
            double wx = Math.max(0, 2 - Math.abs(ix - (corner & 1)));
            double wz = Math.max(0, 2 - Math.abs(jz - (corner >> 1)));
            if (sand) dry[corner] += wx * wz / 16;
            if (water) wet[corner] += wx * wz / 16;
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

    private void volcanic(int x,int y,int z) {
        var vent=terrain.landforms().caldera.at(terrain,x,z);
        if(vent==null || y<sea+14 || !ground(read(y)))return;
        double r=vent.distance(x,z);
        if(r>.74)return;
        double run=vent.run(x,z,r);
        double grain=noise(seed+21,x+.26*y,z-.33*y,17);
        boolean flow=TrailCooling.active(vent,x,z,r) && ground(read(y-1)) && ground(read(y-2));
        // Cut the vent mouth into the upper run. Leave room for a cap
        // and the marked magma bed for the subsequent fluid scheduling pass.
        if (r>.19 && r<.26 && run<3.1 && y+4<=top && ground(read(y-3)) && ground(read(y-4))) {
            if (flow) {
                set(y-3,COBBLED_DEEPSLATE);
                set(y-2,MAGMA_BLOCK);
                set(y-1,AIR);
                set(y,AIR);
                return;
            }
        }
        for(int d=0;d<5 && ground(read(y-d));d++) {
            Block stone=grain>.37 ? COBBLED_DEEPSLATE : grain<-.44 ? BASALT : DEEPSLATE;
            if (flow && d==0) stone=MAGMA_BLOCK;
            else if(flow && d==1)stone=COBBLED_DEEPSLATE;
            else if(run<3.8 && d==0 && r>.14)stone=TrailCooling.cooled(r,unit(vent.salt()+92,x,z));
            set(y-d,stone);
        }
    }

    private void fill(int x, int y, int z, Cell cell, int key) {
        int water = lake.water();
        int bed = Math.clamp(Math.round(cell.height * scale), water - 12, water + 6);
        double distance = lake.distance(x, z);
        if (profile.trails()) bed=TrailRelief.bed(water,distance,bed);
        else if (distance > 1.01) bed = Math.max(water + 1, bed);
        if (epic && distance < 0.80) bed = Math.min(water - 2, bed);
        boolean falling = false;
        if (cascade != null && cascade.along(x,z)>=Cascade.LIP) {
            bed = cascade.bed(x,z,bed);
            water -= Cascade.DROP;
            falling = cascade.falls(x,z);
        }
        // The inside of the shoreline has a sealed two-block liner, even over a vanilla cave.
        for (int k = profile.trails() ? Math.min(bed - 2,water - 4) : bed - 2; k <= Math.max(y, Math.max(lake.water(), bed)); k++) {
            BlockState old = read(k);
            if (!old.isAir() && !ground(old) && !old.is(WATER) && !old.is(SNOW)
                    && !(profile.trails() && (old.is(BlockTags.DIRT) || old.is(ICE) || old.is(PACKED_ICE)))) continue;
            if (k < bed) set(k, k <= bed - 2 ? STONE : ANDESITE);
            else if (k == bed) set(k, bed > water + 1 && cell.gradient < 0.4 ? GRASS_BLOCK
                : epic ? shore(x, z, bed - water, noise(seed + 82, x, z, 24), true)
                : Strata.TARN.pick(key, seed, x, k, z));
            else if (falling && k>water && k<=lake.water()) {
                chunk.setBlockState(p.setY(k), WATER.defaultBlockState().setValue(
                    net.minecraft.world.level.block.LiquidBlock.LEVEL, 8));
            }
            else set(k, k <= water ? WATER : AIR);
        }
    }

    /** Anchor broad formations once in world coordinates, independent of the biome of any one column. */
    private Badlands formation(raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap map, int x, int z) {
        Badlands f = Badlands.at(seed, x, z);
        if (f == null || Math.abs(x + 8 - f.cx()) > 104 || Math.abs(z + 8 - f.cz()) > 104) return null;
        Cell sample = new Cell();
        map.applyColumn(sample, f.cx(), f.cz(), true);
        if (sample.biome != BiomeType.DESERT && sample.terrain != raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType.BADLANDS)
            return null;
        datum = Math.round(sample.height * scale);
        if (datum <= sea + 8 || datum > top - 106 || sample.riverMask < 0.74 || sample.terrain.isVolcano()) return null;
        if (f.arch()) {
            // Reject a span across a channel or a large step. Both legs use the same deck height.
            for (int d = -70; d <= 70; d += 14) {
                map.applyColumn(sample.reset(), f.cx() + (int) (d * f.cos()), f.cz() + (int) (d * f.sin()), true);
                double h = sample.height * scale;
                if (h < sea + 5 || Math.abs(h - datum) > 23 || sample.riverMask < 0.58 ||
                        sample.erosionMask || sample.terrain.isVolcano()) return null;
            }
        }
        return f;
    }

    private Sinkhole sinkhole(raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap map) {
        Sinkhole hole = Sinkhole.at(caves);
        if (hole == null || bottom + 10 >= caves.y()) return null;
        if (headwaters && Hillslope.hardness(seed,caves.cx(),caves.cz()) > 0.52) return null;
        Cell sample = new Cell();
        for (int i = -1; i < 16; i++) {
            double a = Math.PI * i / 8;
            double radius = i < 0 ? 0 : hole.radius() * 0.93;
            map.applyColumn(sample.reset(), caves.cx() + (int) (Math.cos(a) * radius),
                caves.cz() + (int) (Math.sin(a) * radius), true);
            double h = sample.height * scale;
            if (h <= sea + 7 || h > sea + 182 || sample.terrain.isSubmerged() || sample.terrain.isVolcano()
                || sample.riverMask < 0.64 || sample.erosionMask) return null;
        }
        return hole;
    }

    private void raise(int x, int y, int z) {
        Badlands.Span span = formation.span(x, z, y, datum);
        if (span == null || span.high() >= top - 1) return;
        for (int k = span.low(); k <= span.high(); k++) {
            if (!read(k).isAir()) break;
            set(k, span.cap() && k > span.high() - 3 ? RED_SANDSTONE : clay(x, k, z));
        }
    }

    private Block clay(int x, int y, int z) {
        return switch (band(x, y, z)) {
            case CHALK -> Clay.PALE;
            case OCHRE -> Clay.ORANGE;
            default -> TERRACOTTA;
        };
    }

    private final Province[] neighbours = new Province[49];
    private final double[] heights = new double[49];

    private double sample(int i, double a, double b) {
        return mix(mix(heights[i], heights[i + 1], a), mix(heights[i + 7], heights[i + 8], a), b);
    }

    private Block shore(int x, int z, int h, double patch, boolean inland) {
        double grain = headwaters ? Weathering.patch(seed+58,x,z,patchScale) : Scatter.fleck(seed + 58, x, z);
        double bar = 0.64 * patch + grain;
        if (h >= 1 && bar < -0.32) return h > 1 ? GRASS_BLOCK : COARSE_DIRT;
        if (inland && h < 0 && bar < -0.32) return CLAY;
        if (bar > 0.56) return h >= 0 && grain > 0.25 ? MOSSY_COBBLESTONE : ANDESITE;
        if (bar > (inland ? -0.13 : 0.21)) return GRAVEL;
        return SAND;
    }

    private Block rock(int x, int y, int z, double steep, double grains) {
        if (headwaters) {
            double hardness = Hillslope.hardness(seed,x,z);
            double layer = Weathering.stratum(seed,x,y,z);
            double band = Math.sin(layer*0.21 + 1.2*hardness);
            double fissure = Weathering.joint(seed,x,y,z);
            if (profile.living() && steep > 0.65)
                grains = mix(grains,noise(seed+271,x+0.32*y,z-0.14*y,27*patchScale),0.4);
            double contrast = 0.54*band + 0.38*grains + 0.35*(hardness-0.5);
            if (profile.trails()) {
                double fracture=noise(seed+890,x+y*.71,z-y*.38,13);
                double lens=noise(seed+623,x+.28*y,z-.37*y,43);
                contrast=.18*band+.54*lens+.34*fracture+.22*grains;
                if (contrast<-.37 && hardness<.52) return TUFF;
                if (fracture>.56 && steep<1.1 && lens<-.1) return MOSSY_COBBLESTONE;
            }
            if (hardness > 0.54 && (contrast < -0.42 || fissure > 0.85 && steep > 1)) return DEEPSLATE;
            if (hardness < 0.34 && fissure > 0.59 && steep < 1.16) return COBBLESTONE;
            return contrast > 0.43 ? ANDESITE : STONE;
        }
        double seam = noise(seed - 192, x + y * 0.29, z - y * 0.17, 61)
            + 0.28 * noise(seed + 61, x - y * 0.34, z, 11) + 0.18 * grains;
        if (seam < -0.38) return DEEPSLATE;
        if (steep < 1.12 && grains + 0.25 * seam > 0.32) return COBBLESTONE;
        return seam > 0.46 ? ANDESITE : STONE;
    }

    private void surface(int x, int y, int z, Province local, Cell cell, TrailBiomes.Site grove) {
        int bed = y;
        while (bed > y - 16 && bed > bottom + 6 && (read(bed).is(WATER) || read(bed).is(SNOW))) bed--;
        if (!ground(read(bed))) return;
        int h = bed - sea;
        if (h < -15) return;
        int ix = (x & 15) / 8, iz = (z & 15) / 8;
        int i = 16 + iz * 7 + ix;
        double a = (x & 7) * 0.125, b = (z & 7) * 0.125;
        double east = sample(i + 1, a, b), west = sample(i - 1, a, b);
        double north = sample(i - 7, a, b), south = sample(i + 7, a, b);
        // Blocks per block, independent of the preset's vertical scale.
        double gradient = Math.hypot(east - west, north - south) / 16.0;
        double slope = gradient * 0.73 + 0.27 * Math.min(2.5, cell.gradient * scale / 163.0);
        double hollow = Math.clamp((east + west + north + south - 4 * sample(i, a, b)) / 9, -1, 1);
        double patch = 0.76 * noise(seed + 591, x, z, 45) + 0.24 * noise(seed + 434, x, z, 12);
        double grains = headwaters ? Weathering.patch(seed+712,x,z,patchScale) : Scatter.fleck(seed + 712, x, z);
        double tx = (x & 15) / 16.0, tz = (z & 15) / 16.0;
        double water = mix(mix(wet[0], wet[1], tx), mix(wet[2], wet[3], tx), tz);
        boolean submerged = !read(y).getFluidState().isEmpty();
        if (submerged && !read(y).is(WATER)) return;
        boolean river = local == Province.RIVER || cell.terrain.isLake() || cell.riverMask < 0.44;
        boolean coast = local == Province.SEA || local == Province.BEACH || cell.terrain.isCoast();
        boolean bank = h >= 0 && h <= 2.1 + patch * 1.9 + grains * 2.1
            && (water + grains * 0.12 > 0.12 || river || coast);
        // Both sides borrow from the same resolved biome field. Special biomes, caves,
        // and water never donate a terrestrial material to an unrelated column.
        int sx = (headwaters ? Weathering.site(seed,x,z,true) : Scatter.site(seed, x, z, true)) - ((x >> 4) * 2) + 2;
        int sz = (headwaters ? Weathering.site(seed,x,z,false) : Scatter.site(seed, x, z, false)) - ((z >> 4) * 2) + 2;
        Province other = neighbours[sz * 7 + sx];
        Province biome = switch (other) {
            case SPECIAL, SEA, BEACH, RIVER -> local;
            default -> other;
        };
        double aridity = 0, forest = 0, pine = 0;
        boolean alpine = headwaters && profile.alpine();
        if (headwaters && profile.mosaic()) {
            // Only terrestrial donors contribute. Preserve water, ice and special owners.
            if (local != Province.ICE && local != Province.MARSH && !coast && !river && !submerged) {
                for (int dz = -1; dz <= 2; dz++) for (int dx = -1; dx <= 2; dx++) {
                    Province donor = neighbours[i + dz*7 + dx];
                    if (alpine && (donor == Province.SPECIAL || donor == Province.SEA
                            || donor == Province.RIVER || donor == Province.BEACH
                            || donor == Province.ICE || donor == Province.MARSH)) donor = local;
                    double weight = Mosaic.weight(dx,a)*Mosaic.weight(dz,b);
                    if (donor == Province.DESERT || donor == Province.MESA) aridity += weight;
                    if (alpine && (donor == Province.WOOD || donor == Province.PINE || donor == Province.JUNGLE)) {
                        forest += weight;
                        if (donor == Province.PINE) pine += weight;
                    }
                }
                if (alpine && (biome == Province.ICE || biome == Province.MARSH)) biome = local;
                double margin = aridity + 4*aridity*(1-aridity)*(0.32*grains + 0.19*patch);
                if (margin > 0.5) biome = local == Province.MESA || other == Province.MESA
                    ? Province.MESA : Province.DESERT;
                else if (biome == Province.DESERT || biome == Province.MESA)
                    biome = local == Province.DESERT || local == Province.MESA ? Province.SAVANNA : local;
            } else biome = local;
        }
        boolean desert = biome == Province.DESERT || biome == Province.MESA;
        boolean mesa = biome == Province.MESA || desert && Relief.redBeds(seed, x, z, level) + grains * 0.14 > 0.5;
        double altitude = h / (double) Math.max(1, snow.height - sea);
        double size = Math.max(0.68, (top + 1 - sea) / 510.0);
        double run = Relief.gully(seed, x / size, z / size);
        double shade = Math.clamp((south - north) / 16, -1, 1);
        double line = snow.height + snow.variation * (patch + 0.63 * grains - 0.52 * shade)
            - (snow.height - sea) * (0.17 * run + 0.105 * hollow);
        double holding = 0.86 + 0.42 * ramp(0.9, 1.6, altitude) + 0.31 * run
            + 0.24 * hollow + 0.32 * grains;
        double exposure = slope + 0.20 * patch + 0.37 * grains + 0.61 * ramp(0.50, 1.04, altitude);
        double damp = 0.5, talus = 0, cover = 0, runoff = 0;
        if (headwaters) {
            if (soils == null) soils = terrain.landforms().window(terrain,x & ~15,z & ~15);
            var soil = soils.sample(x,z);
            double wind = Math.tanh((east-west + 0.24*(south-north))/16);
            damp = Weathering.moisture(soil,cell.regionMoisture,water,hollow,wind,profile.rainShadow()*0.01);
            talus = Weathering.scree(soil,hollow,slope);
            runoff = soil.flow();
            if (profile.living()) {
                // Snow drifts on sheltered slopes and sloughs off convex ribs.
                double shelter = 0.5*shade + 0.32*hollow - 0.18*wind;
                line -= shelter * Math.min(23,0.063*(snow.height-sea));
                holding += 0.17*shelter;
                talus *= 0.76 + 0.32*ramp(0.55,2.3,runoff) + 0.26*run;
            }
            cover = 0.9*damp + 0.36*hollow + 0.45*talus - 0.45*soil.hard() - 0.18*soil.cut();
            line += Weathering.snowBias(damp,wind,snow.height-sea);
            if (!profile.trails() && local == Province.ICE) line -= 0.11*(snow.height-sea);
            if (!profile.trails() && desert) line += 0.22*(snow.height-sea);
            holding = Math.clamp(holding + 0.19*(damp-0.5) - 0.14*wind,0.42,1.28);
            exposure += 0.055 - 0.18*cover;
            if (profile.mosaic()) exposure = Mosaic.contact(exposure,slope,hollow,patch,grains);
            if (alpine && !desert && !coast && !river && !submerged) {
                double shelter = Mosaic.shelter(shade,hollow,wind,damp,run);
                line += Mosaic.snowShift(snow.height-sea,shelter,patch,grains);
                holding = Math.clamp(holding + 0.26*shelter - 0.16*ramp(0.8,1.5,slope),0.34,1.32);
                // Fan deposits fade into the grass at the foot of the slope.
                talus *= Math.clamp(0.89 + 0.42*grains + 0.36*hollow + 0.24*run,0.36,1.5);
                exposure += 0.16*ramp(0.45,1.0,altitude)*Math.max(0,-shelter);
            }
        }
        if (profile.trails()) {
            line += (snow.height-sea)*(.23*(cell.regionTemperature-.37)
                + 1.8*ramp(.48,.68,cell.regionTemperature));
            line=TrailRelief.snow(line,top,cell.regionTemperature,patch,grains);
            if (coast && h>=0 && slope<.39) {
                bank=h<=2.5+1.65*patch+.65*grains;
            }
            if (!river && !submerged && water>.07 && slope<.32 && h>=0 && h<5) {
                // Let the continuous water stencil take over from the binary beach tag.
                double width=1.25+2.7*ramp(.07,.45,water)+1.1*patch+.6*grains;
                coast=water>.12+.05*grains;
                bank=h<=width;
            }
        }
        Block skin, base;
        int depth = 2;
        boolean bands = false, crag = false;
        if (submerged || bank && slope < 0.69 && local != Province.MARSH) {
            skin = desert ? (mesa ? RED_SAND : SAND)
                : slope > 1.05 ? STONE : shore(x, z, h, patch, river || !coast);
            if (headwaters && !desert && (submerged || h <= 1)) {
                double energy = slope + 0.24*patch + 0.10*grains + 0.14*(1 - hollow);
                if (profile.living() && river)
                    energy = Succession.energy(slope,patch,grains,hollow,cell.riverMask,damp,runoff);
                if (coast && !river) {
                    skin = energy > 0.85 ? ANDESITE : energy > 0.49 ? GRAVEL
                        : damp > 0.79 && energy < 0.14 ? MUD : SAND;
                } else if (river) {
                    skin = energy > 0.78 ? STONE : energy > 0.38 ? GRAVEL :
                        energy < 0.07 && damp > 0.6 ? CLAY : SAND;
                }
            }
            base = skin == SAND ? SANDSTONE : skin == RED_SAND ? RED_SANDSTONE
                : skin == GRASS_BLOCK || skin == COARSE_DIRT ? DIRT : STONE;
        } else if (h < 0) return;
        else if (snow.enabled && bed >= line && slope < holding) {
            skin = SNOW_BLOCK;
            base = rock(x, bed, z, slope, grains);
            depth = 3;
        } else if (desert && altitude + grains * 0.12 < 0.78) {
            bands = mesa && exposure > 0.54;
            base = mesa ? RED_SANDSTONE : SANDSTONE;
            skin = exposure > 0.86 ? base : mesa ? RED_SAND : SAND;
            depth = bands ? 14 : 3;
        } else if (headwaters && !desert && h < 4 && damp > 0.65 && slope < 0.24
                && (local == Province.MARSH || water > 0.27 && cell.riverMask < 0.82)) {
            skin = patch + 0.25*grains > 0.12 ? MUD : GRASS_BLOCK;
            base = DIRT;
        } else if (headwaters && !desert && talus > 0.21 && altitude < 1.06) {
            skin = talus > 0.54 || grains > 0.24 ? COBBLESTONE : GRAVEL;
            base = ANDESITE;
            depth = 2 + (int)(3*talus);
        } else if (exposure > 0.69 || altitude > 1.02 + 0.12 * grains) {
            skin = base = rock(x, bed, z, slope, grains);
            crag = true;
            depth = 3 + (int) Math.min(13, 4 * slope);
        } else {
            // Intermediate scree and exposed soil break up long stone/grass stair steps,
            // including cliffs that stay wholly inside a single biome.
            double soil = (headwaters ? Weathering.patch(seed+778,x,z,patchScale) : Scatter.fleck(seed + 778, x, z)) + patch * 0.36;
            if (headwaters) {
                depth = Math.clamp(2 + (int)Math.round(2.4*cover - 1.3*slope),1,5);
                if (biome == Province.WOOD || biome == Province.PINE || biome == Province.JUNGLE)
                    soil += 0.55*(0.5-damp) + 0.12*(0.5-Relief.stands(seed,x,z,true));
            }
            base = DIRT;
            if (aridity > 0.18 && soil + aridity > 0.35) {
                skin = COARSE_DIRT;
            } else if (exposure > 0.53 && soil > -0.27) {
                skin = soil > 0.30 ? GRAVEL : COARSE_DIRT;
                if (skin == GRAVEL) base = ANDESITE;
            } else if (alpine && forest > 0 && aridity < 0.18 && altitude < 1.02) {
                double litter = Mosaic.litter(forest,damp,slope,altitude);
                double coverPatch = litter - 0.38*soil + 0.16*patch;
                if (coverPatch > 0.51 && pine >= 0.35) skin = PODZOL;
                else if (coverPatch > 0.74 && hollow > 0.03 && damp > 0.64) skin = MOSS_BLOCK;
                else if (litter > 0.32 && soil > 0.32) skin = ROOTED_DIRT;
                else skin = soil > 0.55 ? COARSE_DIRT : GRASS_BLOCK;
            } else skin = switch (biome) {
                case PINE -> soil < -0.12 ? PODZOL : soil > 0.47 ? COARSE_DIRT : GRASS_BLOCK;
                case WOOD -> soil > 0.46 ? ROOTED_DIRT : soil < -0.51 ? MOSS_BLOCK : GRASS_BLOCK;
                case JUNGLE, MARSH -> soil < -0.22 ? MOSS_BLOCK : soil > 0.49 ? ROOTED_DIRT : GRASS_BLOCK;
                case SAVANNA -> soil > 0.26 ? COARSE_DIRT : GRASS_BLOCK;
                case ICE -> !profile.trails() && snow.enabled && soil < -0.07 && altitude > 0.48 ? SNOW_BLOCK : GRASS_BLOCK;
                default -> GRASS_BLOCK;
            };
        }
        if (grove!=null && !submerged && !river && !bank && !coast && h>2 && bed<line
                && (skin==GRASS_BLOCK || skin==PODZOL || skin==ROOTED_DIRT || skin==COARSE_DIRT)) {
            skin=GroveFloor.of(grove).ground(grove.cover(),seed,x,z,slope,damp,skin);
        }
        if (profile.trails() && skin==MUD && coast && !river && local!=Province.MARSH) {
            skin=h<=1 ? SAND : GRASS_BLOCK;
            base=h<=1 ? SANDSTONE : DIRT;
        }
        if (route!=null && route.path(x,z) && !submerged && !river && !bank
                && h>2 && bed<line && slope<.76 && !cell.terrain.isWetland()) {
            skin=desert ? (mesa ? RED_SANDSTONE : SANDSTONE)
                : crag || slope>.41 ? ANDESITE : grains>.31 ? GRAVEL : patch<-.18 ? ROOTED_DIRT : COARSE_DIRT;
            if (skin==GRAVEL && !ground(read(bed-1))) skin=COARSE_DIRT;
            depth=1;
            bands=false;
        } else if (route==null && profile.trails() && !river && !coast && !bank && !submerged && h>4 && bed<line
                && (skin==GRASS_BLOCK || skin==PODZOL) && cell.riverMask>.68
                && TrailRelief.footpath(seed,x,z,slope,damp,Math.abs(hollow))) {
            skin=grains>.34 ? GRAVEL : patch<-.1 ? ROOTED_DIRT : COARSE_DIRT;
            base=DIRT;
        }
        if (read(y).is(SNOW) && (crag || profile.trails() && bed<line)) set(y, AIR);
        for (int d = 0; d < depth && ground(read(bed - d)); d++) {
            Block material = bands ? clay(x, bed - d, z) : d == 0 ? skin
                : crag ? rock(x, bed - d, z, slope, grains) : base;
            if ((material == SAND || material == RED_SAND || material == GRAVEL) && !ground(read(bed - d - 1))) material = base;
            set(bed - d, material);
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
        if (headwaters) {
            int t = Math.floorMod((int)Math.floor(Weathering.stratum(seed,x,y,z)),47);
            return t < 4 || t >= 26 && t < 29 ? Strata.CHALK : t < 14 || t >= 38 ? Strata.OCHRE : Strata.SIENNA;
        }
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
        int pit = sink == null || water || surface <= sea + 6 ? surface : sink.floor(caves, x, surface, z);
        if (pit < surface - 1) {
            int floor = Math.max(bottom + 7, pit);
            if (biomes.apply(p.set(x, floor, z)).is(Biomes.DEEP_DARK)) return;
            // Keep the aquifer and any blocks belonging to other features intact.
            for (int k = surface; k > floor; k--) {
                BlockState block = read(k);
                if (!block.getFluidState().isEmpty()) break;
                if (ground(block) || block.is(SNOW) || block.is(COBBLESTONE)) set(k, CAVE_AIR);
            }
        }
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
            if (stone(old) || portal && (ground(old) || epic && (old.is(SNOW) || old.is(COBBLESTONE)))) set(k, CAVE_AIR);
        }
        int h = roof - floor;
        boolean base = stone(read(floor)), cap = stone(read(roof + 1));
        if (headwaters && palette == Strata.VAULT) {
            if (base) set(floor,rock(x,floor,z,0.7,Weathering.patch(seed+712,x,z,patchScale)));
            if (cap) set(roof+1,rock(x,roof+1,z,1.4,Weathering.patch(seed+712,x,z,patchScale)));
        } else if (base) set(floor, palette.pick(key, seed, x, floor, z));
        if (cap && !(headwaters && palette == Strata.VAULT)) set(roof + 1, palette.pick(key, seed, x, roof, z));
        if (h < 9) return;
        double flute = noise(caves.salt() - 57, x, z, 6);
        int count = (int) (Math.min(h * 0.32, 14) * ramp(0.31, 0.92, flute));
        Block tip = palette == Strata.ICE_CAVE ? PACKED_ICE : palette == Strata.GROTTO ? MOSS_BLOCK
            : palette == Strata.KARST ? DRIPSTONE_BLOCK : palette == Strata.DRY_CAVE ? GRANITE : TUFF;
        if (cap) for (int k = 0; k < count && read(roof - k).isAir(); k++) set(roof - k, tip);
        if (base) for (int k = 1; k <= count / 2 && read(floor + k).isAir(); k++) set(floor + k, tip);
        if (base && palette == Strata.GROTTO && flute < -0.29) {
            set(floor, MOSS_BLOCK);
            if (headwaters && cave.is(Biomes.LUSH_CAVES) && cap && read(roof).isAir()
                    && unit(seed + 223,x,z) < 0.047 && read(roof+1).isFaceSturdy(chunk,p.setY(roof+1),net.minecraft.core.Direction.DOWN)) {
                chunk.setBlockState(p.setY(roof),CAVE_VINES.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.BERRIES,true));
            } else if (!headwaters && unit(seed + 223, x, z) < 0.065 && read(floor + 1).isAir()) set(floor + 1, SHROOMLIGHT);
        }
    }
}
