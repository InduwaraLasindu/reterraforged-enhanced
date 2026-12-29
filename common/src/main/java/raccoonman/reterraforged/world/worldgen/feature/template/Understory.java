package raccoonman.reterraforged.world.worldgen.feature.template;

import raccoonman.reterraforged.world.worldgen.wildlands.TrailBiomes;
import net.minecraft.core.BlockPos;
import raccoonman.reterraforged.world.worldgen.wildlands.Succession;
import raccoonman.reterraforged.world.worldgen.wildlands.Relief;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.wildlands.Province;
import static net.minecraft.world.level.block.Blocks.*;
import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Ecotones and small details after native decoration. Each layer has an independent draw. */
final class Understory {
    private Understory() {}
    private static final Direction[] SIDES = {Direction.WEST, Direction.NORTH, Direction.EAST, Direction.SOUTH};

    static void dress(WorldGenRegion world, ChunkAccess chunk, GeneratorContext ctx, ForestDecoration plan) {
        if (ctx == null || ctx.cache == null) return;
        var settings = ctx.preset.miscellaneous();
        boolean living = settings.watershed() && settings.headwaters.living();
        if (living && (!settings.forestFloor || !settings.enhancedTreeLibrary)) return;
        int sea = ctx.levels.waterY;
        long seed = world.getSeed();
        var cp = chunk.getPos();
        int cx = cp.getBlockX(0) >> 4, cz = cp.getBlockZ(0) >> 4;
        var tile = ctx.cache.provideAtChunk(cx, cz).getChunkReader(cx, cz);
        var route=plan==null?null:plan.route;
        int scenes=0;
        for (int i = 0; i < 256; i++) {
            int lx = i & 15, lz = i >> 4;
            int x = cp.getBlockX(lx), z = cp.getBlockZ(lz);
            if (route!=null && route.path(x,z)) continue;
            double plant = unit(seed + 932, x, z), wood = unit(seed + 1147, x, z);
            boolean candidate = plan == null && !settings.watershed() && settings.enhancedTreeLibrary && wood < 0.031 * settings.treeDensity;
            if (!candidate && plant > 0.43 * Math.max(settings.grassDensity, settings.plantDensity)) continue;
            var cell = tile.getCell(lx, lz);
            if (cell.gradient >= 0.79 && !settings.headwaters.trails()) continue;
            int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, lx, lz) + 1;
            BlockPos pos = new BlockPos(x, y, z);
            if (y < sea || world.isOutsideBuildHeight(pos)) continue;
            var old = world.getBlockState(pos);
            if (!old.isAir() && !old.is(SHORT_GRASS) && !old.is(FERN)) continue;
            var base = world.getBlockState(pos.below());
            var holder = world.getBiome(pos);
            if (living && (holder.is(ForestDecoration.EXCLUDED)
                    || !TrailBiomes.owned(holder))) continue;
            var habitat = TrailBiomes.site(holder);
            Province b = Province.of(holder, cell);
            if (route!=null && scenes<2 && settings.plantDensity>0 && old.isAir() && !cell.terrain.isVolcano()
                    && wood<(route.reserved(x,z)?.026:.009)*settings.plantDensity
                    && TrailScenes.place(world,pos,base,b,habitat,route,cell.regionMoisture,cell.gradient,sea,seed)) {
                scenes++;
                continue;
            }
            if (settings.headwaters.trails() && old.isAir() && settings.plantDensity>0
                    && TrailAssets.dress(world,pos,base,habitat,seed,plant/settings.plantDensity,
                        cell.gradient,cell.regionMoisture,cell.regionTemperature,sea,
                        b!=Province.SEA && b!=Province.BEACH && (b==Province.MARSH || b==Province.RIVER
                            || cell.terrain.isLake() || y>sea+2))) continue;
            if (b == Province.SPECIAL || b == Province.SEA) continue;
            boolean forest = b == Province.WOOD || b == Province.PINE || b == Province.JUNGLE;
            boolean soil = base.is(GRASS_BLOCK) || base.is(PODZOL) || base.is(MOSS_BLOCK) || base.is(ROOTED_DIRT);
            boolean sand = base.is(SAND) || base.is(RED_SAND);
            boolean rocky = base.is(GRAVEL) || base.is(ANDESITE) || base.is(STONE) || base.is(TUFF);
            boolean bank = y <= sea + 4 || b == Province.MARSH || b == Province.RIVER;
            if (rocky && plant < 0.013 && old.isAir() && cell.gradient > 0.13
                    && (plan == null || settings.forestObjects)
                    && (!settings.epic() || b != Province.MESA && b != Province.DESERT)
                    && (!living || noise(seed+642,x,z,15) > 0.24)) {
                world.setBlock(pos, (unit(seed + 1, x, z) < 0.4 ? COBBLESTONE : ANDESITE).defaultBlockState(), 2);
                continue;
            }
            if (!soil && !sand && !base.is(MUD) && !base.is(COARSE_DIRT)) continue;
            double swath = 0.57 * noise(seed + 14, x, z, 43) + 0.28 * noise(seed + 29, x, z, 13)
                + 0.15 * noise(seed - 31, x, z, 4);
            double vigor = ramp(-0.65, 0.46, swath) * ramp(0.82, 0.29, cell.gradient);
            double daylight = 1;
            if (living && forest && plan != null) {
                var stand = Succession.stand(seed,x,z,plan.engine.heat(x,z),
                    plan.plantMoisture(x,z,cell.regionMoisture,cell.riverMask),
                    cell.gradient,ramp(0.72,1.0,(y-sea)/(double)Math.max(1,settings.snowLine.height-sea)),
                    ramp(0,0.28,cell.biomeRegionEdge),(int)(16*ramp(0.02,0.87,cell.riverMask)));
                daylight = stand.light();
                vigor = Math.clamp(vigor*(0.52+0.72*stand.moisture())*(0.51+0.62*daylight),0,1);
                if (old.isAir() && base.is(PODZOL) && plant < settings.plantDensity*Succession.fungi(seed,x,z,stand)) {
                    Block fungus = noise(seed+318,x,z,19)>0.4 ? RED_MUSHROOM : BROWN_MUSHROOM;
                    if (fungus.defaultBlockState().canSurvive(world,pos)) {
                        world.setBlock(pos,fungus.defaultBlockState(),2);
                        continue;
                    }
                }
            } else if (settings.watershed()) {
                double light = forest && plan != null ? 1 - plan.engine.heat(x,z) : 1;
                double rain = Math.clamp(cell.regionMoisture + 0.19*ramp(0.80,0.25,cell.riverMask),0,1);
                vigor *= (0.43 + 0.78*rain)*(0.69 + 0.31*light);
                if (forest) vigor += 0.16*raccoonman.reterraforged.world.worldgen.wildlands.Weathering.disturbance(seed,x,z);
                vigor = Math.clamp(vigor,0,1);
            }
            if (living && settings.headwaters.alpine() && !sand && !forest && b != Province.ICE
                    && b != Province.MESA && b != Province.DESERT) {
                double lowBank = ramp(0.78,0.19,cell.riverMask)*ramp(0.35,0.08,cell.gradient);
                double meadow = ramp(-0.25,0.58,noise(seed+899,x+z*0.43,z,22));
                vigor = Math.clamp(vigor*(0.78+0.39*meadow)+0.34*lowBank*meadow,0,1);
            }
            double treeLine = settings.epic() ? Relief.treeLine(seed, sea, settings.snowLine.height, x, z)
                : timberline(seed, sea, x, z);
            if (candidate && soil && b != Province.MARSH && b != Province.DESERT && b != Province.MESA
                    && b != Province.BEACH && b != Province.JUNGLE && y < treeLine && !holder.is(Biomes.BAMBOO_JUNGLE)) {
                double grove = ForestDensity.grove(seed, x, z);
                double shelter = forest ? ForestDensity.retention(seed, x, z, true) * 0.63 + grove * 0.37 : grove;
                if (settings.epic()) {
                    double stand = Relief.stands(seed, x, z, forest);
                    if (stand == 0) candidate = false;
                    shelter = stand * (forest ? 0.8 + 0.2 * grove : 0.4 + 0.6 * grove);
                }
                double threshold = switch (b) {
                    case OPEN -> 0.006 + 0.34 * shelter;
                    case RIVER, MEADOW, SAVANNA -> 0.028 + 0.64 * shelter;
                    case ICE -> 0.19 * shelter;
                    default -> 0.37 * shelter;
                };
                if (candidate && wood < 0.031 * threshold * settings.treeDensity * ramp(treeLine, treeLine - 33, y)
                        * ramp(0.53, 0.16, cell.gradient)) {
                    long local = hash(seed - 266, x, z);
                    int stage = ForestDensity.groveStage(shelter, (int) (9 * cell.gradient), (int) (unit(local, 3, 2) * 100));
                    if (y > treeLine - 22 || bank || forest && shelter < 0.5) stage = Math.min(2, stage);
                    boolean alpine = y > sea + 52 || b == Province.ICE || b == Province.PINE;
                    boolean cherry = holder.is(Biomes.CHERRY_GROVE) || b == Province.MEADOW && !alpine
                        && noise(seed + 805, x, z, 109) > 0.18 && unit(local, 5, 4) < 0.41;
                    boolean birch = holder.is(Biomes.BIRCH_FOREST) || holder.is(Biomes.OLD_GROWTH_BIRCH_FOREST)
                        || unit(local, 1, 8) < 0.25;
                    boolean acacia = b == Province.SAVANNA;
                    boolean spruce = alpine && unit(local, 7, 8) < 0.90;
                    // Never populate a modded forest with vanilla canopy trees. Its native features
                    // retain the log/leaf pairing chosen by the biome's own worldgen.
                    if (TrailBiomes.owned(holder)
                            && TreeGeometry.plantStand(world, pos, stage,
                                (cherry ? CHERRY_LOG : acacia ? ACACIA_LOG : spruce ? SPRUCE_LOG : birch ? BIRCH_LOG : OAK_LOG).defaultBlockState(),
                                (cherry ? CHERRY_LEAVES : acacia ? ACACIA_LEAVES : spruce ? SPRUCE_LEAVES : birch ? BIRCH_LEAVES : OAK_LEAVES).defaultBlockState(),
                                RandomSource.create(local))) continue;
                }
            }
            if (!old.isAir() || plan != null && !settings.forestFloor) continue;
            double colour = noise(seed + 112, x, z, 18) + 0.19 * noise(seed + 328, x, z, 5);
            Block block;
            if ((bank || sand || cell.gradient < 0.18 && cell.riverMask < 0.82) && plant < (settings.headwaters.trails() ? .035 : .22) && touchesWater(world, pos)) {
                block = SUGAR_CANE;
            } else if (sand || b == Province.MESA || b == Province.DESERT) {
                if (settings.headwaters.trails() && sand && (bank || plant>.003)) continue;
                if (plant > (0.002 + 0.021 * vigor) * settings.plantDensity || b == Province.BEACH) continue;
                block = sand && colour > 0.24 && !bank ? CACTUS : DEAD_BUSH;
            } else if (!soil && !base.is(MUD) || b == Province.ICE && y > treeLine - 23) continue;
            else {
                boolean bloom = plant < settings.plantDensity * vigor * (b == Province.MEADOW ? 0.245
                    : bank ? 0.12 : forest ? 0.04 : 0.075) && swath > -0.14;
                if (settings.watershed()) {
                    double colony = noise(seed+945,x,z,26) + 0.25*noise(seed+946,x,z,7);
                    bloom &= daylight > 0.37 && colony > (b == Province.MEADOW ? -0.17 : 0.14);
                    colour = noise(seed+815,x,z,67) + 0.08*colour;
                }
                if (bloom) block = b == Province.MARSH ? BLUE_ORCHID : b == Province.PINE ? LILY_OF_THE_VALLEY
                    : colour < -0.47 ? CORNFLOWER : colour < -0.16 ? AZURE_BLUET : colour < 0.16 ? OXEYE_DAISY
                    : colour < 0.42 ? DANDELION : colour < 0.63 ? ALLIUM : POPPY;
                else if (plant < settings.grassDensity * (0.065 + 0.39 * vigor))
                    block = forest && colour > -0.22 || b == Province.MARSH ? FERN : SHORT_GRASS;
                else continue;
            }
            if ((block == SUGAR_CANE && settings.plantDensity == 0) || !block.defaultBlockState().canSurvive(world, pos)) continue;
            world.setBlock(pos, block.defaultBlockState(), 2);
            if (block == CACTUS || block == SUGAR_CANE) {
                int height = 1 + (int) (unit(seed + 12, x, z) * 3);
                for (int dy = 1; dy < height; dy++) {
                    BlockPos tip = pos.above(dy);
                    if (world.isOutsideBuildHeight(tip) || !world.getBlockState(tip).isAir()
                            || !block.defaultBlockState().canSurvive(world, tip)) break;
                    world.setBlock(tip, block.defaultBlockState(), 2);
                }
            }
        }
    }

    private static boolean touchesWater(WorldGenRegion level, BlockPos pos) {
        for (Direction side : SIDES) if (level.getBlockState(pos.below().relative(side)).is(WATER)) return true;
        return false;
    }
}
