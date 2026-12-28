package raccoonman.reterraforged.world.worldgen.feature.template;

import raccoonman.reterraforged.world.worldgen.wildlands.TrailBiomes;
import java.util.SplittableRandom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;

// Once per decorated chunk, including open grassland where no native tree feature ran.
public final class Woodland {
    private static final long SALT = 0x739CA10A926EF46BL;
    private static final Direction[] SIDES = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH};

    private Woodland() {}

    public static void decorate(WorldGenLevel world, ChunkAccess chunk) {
        if (!(world instanceof WorldGenRegion level) || level.getLevel().dimension() != Level.OVERWORLD
                || !chunk.getPos().equals(level.getCenter())
                || !((Object) level.getLevel().getChunkSource().randomState() instanceof RTFRandomState state)
                || state.preset() == null) return;
        var settings = state.preset().miscellaneous();
        if ((!settings.enhancedTreeLibrary && !settings.wildlands) || StructureUtils.hasOvergroundStructure(
                level.holderLookup(Registries.STRUCTURE), chunk)) return;

        if (settings.watershed() && settings.headwaters.trails())
            raccoonman.reterraforged.world.worldgen.wildlands.TrailCooling.schedule(level,chunk,state.generatorContext());
        if (settings.watershed() && settings.headwaters.outposts()) Waystation.build(level, chunk, state.generatorContext());
        ForestDecoration forestPlan = ForestDecoration.active(world);
        if (forestPlan != null) forestPlan.finish();
        if (settings.wildlands) Understory.dress(level, chunk, state.generatorContext(), forestPlan);
        if (!settings.enhancedTreeLibrary) return;

        long seed = level.getSeed();
        var cp = chunk.getPos();
        long local = seed ^ SALT ^ new BlockPos(cp.getBlockX(0), 0, cp.getBlockZ(0)).asLong();
        SplittableRandom random = new SplittableRandom(local);
        // Reject almost all field chunks without querying any heightmaps. Up to two
        // large trees are attempted first, leaving the understory to fill gaps later.
        int max = settings.wildlands || forestPlan != null ? 0 : (int) Math.ceil(8 * settings.treeDensity);
        for (int i = 0; i < max; i++) {
            if (i + random.nextDouble() >= 8 * settings.treeDensity) break;
            int x = cp.getBlockX(random.nextInt(16)), z = cp.getBlockZ(random.nextInt(16));
            double cover = ForestDensity.grove(seed, x, z);
            if (cover == 0 || random.nextDouble() > 0.16 + cover * 0.84) continue;
            BlockPos pos = surface(chunk, x, z);
            if (!plain(level, pos) || !free(level, pos) || !level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)) continue;
            int relief = relief(chunk, pos);
            if (relief > 4) continue;
            int stage = ForestDensity.groveStage(cover, relief, random.nextInt(100));
            if (i > 1) stage = Math.min(stage, 2);
            TreeGeometry.plantGrove(level, pos, stage, random.nextInt(5) == 0, RandomSource.create(random.nextLong()));
        }

        if (forestPlan != null && settings.forestFloor) floor(forestPlan, chunk, local);
        // Independent streams keep rocks and deadwood from moving with plant sliders.
        for (int i = 0; i < 3; i++) {
            if (forestPlan != null && (i < 2 ? !settings.forestObjects : !settings.forestFloor)) continue;
            SplittableRandom detail = new SplittableRandom(local ^ (0x9E3779B97F4A7C15L * (i + 1)));
            int x = cp.getBlockX(detail.nextInt(16)), z = cp.getBlockZ(detail.nextInt(16));
            BlockPos pos = surface(chunk, x, z);
            var biome = level.getBiome(pos);
            if (settings.headwaters.living() && (biome.is(ForestDecoration.EXCLUDED)
                    || !TrailBiomes.owned(biome))) continue;
            boolean field = plain(level, pos);
            boolean forest = biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA)
                || biome.is(BiomeTags.IS_JUNGLE) || biome.is(Biomes.CHERRY_GROVE);
            if ((!field && !forest) || !ground(level, chunk, pos)) continue;
            double cover = forestPlan != null ? forestPlan.engine.heat(x, z) : field ? ForestDensity.grove(seed, x, z) : ForestDensity.retention(seed, x, z, true);
            int relief = relief(chunk, pos);
            double disturbance = settings.watershed()
                ? raccoonman.reterraforged.world.worldgen.wildlands.Weathering.disturbance(seed,x,z) : 0;
            if (i == 0 && detail.nextDouble() < (relief >= 2 ? 0.22 : 0.033 + 0.045 * cover)) {
                stones(level, chunk, pos, detail, forest);
            } else if (i == 1 && detail.nextDouble() < settings.treeDensity * (0.012 + 0.19 * cover + (forest ? 0.31*disturbance : 0))) {
                BlockState wood = field ? Blocks.OAK_WOOD.defaultBlockState() : nearbyWood(level, chunk, pos);
                if (wood != null) deadwood(level, chunk, pos, wood, detail);
            } else if (i == 2 && detail.nextDouble() < (forestPlan == null ? 0.1 + cover * 0.72 : 0.68 + 0.18 * cover)) {
                boolean flowers = (field || forestPlan != null && cover < 0.33) && detail.nextInt(3) == 0;
                BlockState plant = (flowers ? (detail.nextBoolean() ? Blocks.OXEYE_DAISY : Blocks.CORNFLOWER)
                    : forest ? Blocks.FERN : Blocks.SHORT_GRASS).defaultBlockState();
                scatter(level, chunk, pos, detail, plant, flowers ? settings.plantDensity : settings.grassDensity);
            }
        }
        if (!settings.headwaters.living() && forestPlan != null && settings.forestObjects && settings.plantDensity > 0) {
            var rng = new SplittableRandom(local ^ 0x46D7F5BAL);
            int x = cp.getBlockX(rng.nextInt(16)), z = cp.getBlockZ(rng.nextInt(16));
            BlockPos p = surface(chunk, x, z);
            if (ground(level, chunk, p) && forestPlan.engine.heat(x, z) > 0.67
                    && level.getBlockState(p.below()).is(Blocks.PODZOL)) {
                var mushroom = rng.nextInt(4) == 0 ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM;
                scatter(level, chunk, p, rng, mushroom.defaultBlockState(), settings.plantDensity * 0.33F);
            }
        }
    }

    // Surface patches share world coordinates across chunks. Restrict replacements to bare natural soil.
    private static void floor(ForestDecoration plan, ChunkAccess chunk, long local) {
        var world = plan.level;
        var cp = chunk.getPos();
        long seed = world.getSeed();
        var rng = new SplittableRandom(local ^ 0xFCE196DL);
        for (int i = 0; i < 42; i++) {
            int x = cp.getBlockX(rng.nextInt(16)), z = cp.getBlockZ(rng.nextInt(16));
            double patch = raccoonman.reterraforged.world.worldgen.wildlands.Field.noise(seed + 517, x, z, 9);
            if (Math.abs(patch) < 0.36 || plan.engine.heat(x, z) < 0.46) continue;
            if (plan.settings.watershed() && raccoonman.reterraforged.world.worldgen.wildlands.Weathering.disturbance(seed,x,z) > 0.68) continue;
            BlockPos p = surface(chunk, x, z);
            if (!ground(world, chunk, p) || !world.getBlockState(p).isAir()) continue;
            var biome = world.getBiome(p);
            if (plan.settings.headwaters.living() && (biome.is(ForestDecoration.EXCLUDED)
                    || !TrailBiomes.owned(biome))) continue;
            boolean taiga = biome.is(BiomeTags.IS_TAIGA);
            if (!taiga && !biome.is(BiomeTags.IS_FOREST) && !biome.is(BiomeTags.IS_JUNGLE)) continue;
            BlockState old = world.getBlockState(p.below());
            if (!old.is(Blocks.GRASS_BLOCK) && !old.is(Blocks.DIRT)) continue;
            var soil = patch < 0 ? Blocks.ROOTED_DIRT : taiga ? Blocks.PODZOL : Blocks.MOSS_BLOCK;
            world.setBlock(p.below(), soil.defaultBlockState(), 2);
        }
    }

    private static BlockPos surface(ChunkAccess chunk, int x, int z) {
        return new BlockPos(x, 1 + chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15), z);
    }

    private static boolean plain(WorldGenRegion level, BlockPos pos) {
        var biome = level.getBiome(pos);
        return biome.is(Biomes.PLAINS) || biome.is(Biomes.SUNFLOWER_PLAINS);
    }

    private static boolean inside(ChunkAccess chunk, BlockPos pos) {
        return chunk.getPos().getBlockX(pos.getX() & 15) == pos.getX()
            && chunk.getPos().getBlockZ(pos.getZ() & 15) == pos.getZ();
    }

    private static int relief(ChunkAccess chunk, BlockPos pos) {
        int rise = 0;
        for (Direction side : SIDES) {
            BlockPos probe = pos.relative(side, 2);
            if (!inside(chunk, probe)) continue;
            int dy = surface(chunk, probe.getX(), probe.getZ()).getY() - pos.getY();
            rise = Math.max(rise, Math.abs(dy));
        }
        return rise;
    }

    private static boolean free(WorldGenRegion level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos) || !level.ensureCanWrite(pos)) return false;
        BlockState old = level.getBlockState(pos);
        return old.isAir() || old.is(Blocks.SHORT_GRASS) || old.is(Blocks.FERN);
    }

    private static boolean ground(WorldGenRegion level, ChunkAccess chunk, BlockPos pos) {
        if (!inside(chunk, pos) || !free(level, pos)) return false;
        BlockState floor = level.getBlockState(pos.below());
        return floor.is(Blocks.GRASS_BLOCK) || floor.is(Blocks.DIRT) || floor.is(Blocks.PODZOL)
            || floor.is(Blocks.COARSE_DIRT) || floor.is(Blocks.MOSS_BLOCK);
    }

    private static void scatter(WorldGenRegion level, ChunkAccess chunk, BlockPos pos, SplittableRandom random,
            BlockState plant, float density) {
        double count = density * random.nextInt(6, 13);
        for (int i = 0; i + random.nextDouble() < count; i++) {
            int x = pos.getX() + random.nextInt(4) - random.nextInt(4);
            int z = pos.getZ() + random.nextInt(4) - random.nextInt(4);
            BlockPos p = surface(chunk, x, z);
            if (ground(level, chunk, p) && level.getBlockState(p).isAir()
                    && Math.abs(p.getY() - pos.getY()) <= 2 && plant.canSurvive(level, p)) {
                level.setBlock(p, plant, 2);
            }
        }
    }

    private static void stones(WorldGenRegion level, ChunkAccess chunk, BlockPos pos, SplittableRandom random, boolean damp) {
        int size = random.nextInt(1, 5);
        for (int i = 0; i < size; i++) {
            BlockPos p = i == 0 ? pos : pos.relative(SIDES[random.nextInt(4)]);
            if (ground(level, chunk, p)) {
                BlockState rock = (damp && random.nextInt(4) == 0 ? Blocks.MOSSY_COBBLESTONE
                    : random.nextBoolean() ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
                level.setBlock(p, rock, 2);
            }
        }
        if (size == 4 && free(level, pos.above())) level.setBlock(pos.above(), Blocks.STONE.defaultBlockState(), 2);
    }

    private static BlockState nearbyWood(WorldGenRegion level, ChunkAccess chunk, BlockPos pos) {
        // Sample real trunks so a modded forest never receives unrelated oak debris.
        for (int radius = 1; radius <= 5; radius++) {
            for (int i = -radius; i < radius; i++) {
                for (Direction side : SIDES) {
                    BlockPos p = pos.relative(side, radius).relative(side.getClockWise(), i);
                    if (!inside(chunk, p)) continue;
                    BlockState block = level.getBlockState(p);
                    if (block.is(BlockTags.LOGS) && block.hasProperty(BlockStateProperties.AXIS)
                            && block.getFluidState().isEmpty() && !block.hasBlockEntity()
                            && TreeGeometry.canShedWood(block)) return TreeGeometry.barkFallback(block);
                }
            }
        }
        return null;
    }

    private static void deadwood(WorldGenRegion level, ChunkAccess chunk, BlockPos pos, BlockState wood, SplittableRandom random) {
        Direction side = SIDES[random.nextInt(4)];
        boolean standing = random.nextInt(4) == 0;
        int length = standing ? random.nextInt(3, 8) : random.nextInt(2, 6);
        Direction axis = standing ? Direction.UP : side;
        for (int i = 0; i < length; i++) {
            BlockPos p = pos.relative(axis, i);
            if (standing ? !free(level, p) : !ground(level, chunk, p)) return;
        }
        BlockState stem = wood.setValue(BlockStateProperties.AXIS, axis.getAxis());
        for (int i = 0; i < length; i++) level.setBlock(pos.relative(axis, i), stem, 2);
        if (standing) {
            BlockPos limb = pos.above(length - 2).relative(side);
            if (inside(chunk, limb) && free(level, limb)) {
                level.setBlock(limb, wood.setValue(BlockStateProperties.AXIS, side.getAxis()), 2);
            }
        } else if (random.nextBoolean()) {
            BlockPos stump = pos.relative(side.getOpposite(), 2);
            if (ground(level, chunk, stump)) level.setBlock(stump, wood.setValue(BlockStateProperties.AXIS, Direction.Axis.Y), 2);
        }
    }
}
