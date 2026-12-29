package raccoonman.reterraforged.world.worldgen.feature.template;

import raccoonman.reterraforged.world.worldgen.wildlands.TrailBiomes;
import raccoonman.reterraforged.world.worldgen.wildlands.GroveFloor;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.platform.ModLoaderUtil;
import raccoonman.reterraforged.world.worldgen.terrablender.TBCompat;
import raccoonman.reterraforged.data.worldgen.preset.settings.MiscellaneousSettings;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.feature.template.EnhancedTrees.Placement;
import raccoonman.reterraforged.world.worldgen.feature.template.TreeGeometry.Family;
import raccoonman.reterraforged.world.worldgen.feature.template.TreePlacementEngine.Habitat;
import raccoonman.reterraforged.world.worldgen.feature.template.TreePlacementEngine.Site;
import raccoonman.reterraforged.world.worldgen.wildlands.Field;
import raccoonman.reterraforged.world.worldgen.wildlands.Relief;

/** Minecraft adapter for one invocation of applyBiomeDecoration. Never shared across workers. */
public final class ForestDecoration {
    static final TagKey<Biome> EXCLUDED = TagKey.create(Registries.BIOME,
        Identifier.parse("reterraforged:exclude_forest_planner"));
    private static final boolean TERRA_BLENDER = TBCompat.isEnabled();
    private static final boolean LITHOSTITCHED = ModLoaderUtil.isLoaded("lithostitched");
    private static final boolean TRACE = Boolean.getBoolean("rtf.selftest");
    private static final AtomicBoolean PLANTED = new AtomicBoolean();
    private static final AtomicBoolean MODDED = new AtomicBoolean();
    private static final ThreadLocal<ForestDecoration> CURRENT = new ThreadLocal<>();
    private static final Direction[] SIDES = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH};
    final WorldGenRegion level;
    final MiscellaneousSettings settings;
    final TreePlacementEngine engine;
    private final ChunkAccess chunk;
    private final int sea;
    private final GeneratorContext context;
    private final Tile.Chunk cells;
    private final List<Site> sites;
    final raccoonman.reterraforged.world.worldgen.wildlands.TrailNetwork.Plan route;
    private final byte[] structures = new byte[9];
    private static final int[] WATER_RINGS = {1, 2, 4, 7, 10, 14};
    private final byte[] distances = new byte[16];
    private final int[] surfaceY = new int[16];
    private int claimed;
    int remaining = 12000;

    public static ForestDecoration begin(WorldGenLevel world, ChunkAccess chunk) {
        ForestDecoration previous = CURRENT.get();
        ForestDecoration next = null;
        if (world instanceof WorldGenRegion region && chunk.getPos().equals(region.getCenter())
                && world.getLevel().dimension() == Level.OVERWORLD
                && (Object) world.getLevel().getChunkSource().randomState() instanceof RTFRandomState state
                && state.preset() != null) {
            var settings = state.preset().miscellaneous();
            if (settings.enhancedTreeLibrary && (settings.forestEcosystem || settings.watershed())) {
                GeneratorContext context = state.generatorContext();
                if (context != null && context.cache != null) next = new ForestDecoration(region, chunk, context);
            }
        }
        end(next);
        return previous;
    }

    public static void end(ForestDecoration previous) {
        if (previous == null) CURRENT.remove();
        else CURRENT.set(previous);
    }

    static ForestDecoration active(WorldGenLevel world) {
        ForestDecoration instance = CURRENT.get();
        return instance != null && instance.level == world ? instance : null;
    }

    private ForestDecoration(WorldGenRegion level, ChunkAccess chunk, GeneratorContext ctx) {
        this.level = level;
        this.chunk = chunk;
        this.context = ctx;
        this.settings = ctx.preset.miscellaneous();
        this.sea = ctx.levels.waterY;
        var cp = chunk.getPos();
        int cx = cp.getBlockX(0) >> 4, cz = cp.getBlockZ(0) >> 4;
        this.cells = ctx.cache.provideAtChunk(cx, cz).getChunkReader(cx, cz);
        this.engine = new TreePlacementEngine(level.getSeed(), settings.treeDensity, settings.forestSpacing,
            settings.forestClearings, settings.forestVariation, settings.oldGrowthRarity, settings.forestEdges,
            settings.epic() ? settings.epicScale : 1);
        var map=ctx.generator.getHeightmap();
        this.route=settings.headwaters.hiking() ? map.landforms().route(map,cx<<4,cz<<4) : null;
        this.sites = engine.plan(cx, cz);
    }

    // Check each touched chunk once and only inside the feature region. No ServerLevel chunk requests.
    boolean safeArea(BlockPos pos, int radius) {
        var cp = chunk.getPos();
        int ox = cp.getBlockX(0) >> 4, oz = cp.getBlockZ(0) >> 4;
        for (int cz = (pos.getZ() - radius) >> 4; cz <= (pos.getZ() + radius) >> 4; cz++) {
            for (int cx = (pos.getX() - radius) >> 4; cx <= (pos.getX() + radius) >> 4; cx++) {
                if (Math.abs(cx - ox) > 1 || Math.abs(cz - oz) > 1) return false;
                int i = (cz - oz + 1) * 3 + cx - ox + 1;
                if (structures[i] == 0) {
                    if (!level.hasChunk(cx, cz)) return false;
                    var target = i == 4 ? chunk : level.getChunk(cx, cz);
                    boolean reserved = StructureUtils.hasOvergroundStructure(level.holderLookup(Registries.STRUCTURE), target);
                    structures[i] = (byte) (reserved ? -1 : 1);
                }
                if (structures[i] < 0) return false;
            }
        }
        return true;
    }

    private BlockPos surface(Site site) {
        int y = 1 + chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, site.x() & 15, site.z() & 15);
        return new BlockPos(site.x(), y, site.z());
    }

    // Sample only visible water within the writable neighborhood, including high alpine lakes.
    int waterDistance(Site site, BlockPos pos) {
        int index = ((site.x() & 15) >> 2) + (site.z() & 12);
        // The planner has exactly one candidate per four-block cell. Recheck only
        // when an earlier feature changed the evaluation height of the same site.
        if (distances[index] == 0 || settings.headwaters.living() && surfaceY[index] != pos.getY()) {
            surfaceY[index] = pos.getY();
            distances[index] = (byte)probeWater(site,pos);
        }
        return distances[index];
    }

    private int probeWater(Site site, BlockPos pos) {
        for (int r : WATER_RINGS) {
            for (Direction side : SIDES) {
                int x = site.x() + side.getStepX() * r, z = site.z() + side.getStepZ() * r;
                if (!level.hasChunk(x >> 4, z >> 4)) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
                if (Math.abs(y - pos.getY()) <= 2 + r / 3
                        && level.getFluidState(new BlockPos(x, y, z)).is(FluidTags.WATER)) {
                    return r;
                }
            }
        }
        return 16;
    }

    double plantMoisture(int x, int z, double regional, double riverMask) {
        if (!settings.headwaters.mosaic() || !settings.watershed()) return regional;
        var map = context.generator.getHeightmap();
        return raccoonman.reterraforged.world.worldgen.wildlands.Mosaic.moisture(
            map.landforms().soil(map,x,z),regional,riverMask,settings.headwaters.rainShadow()*0.01);
    }

    private int stage(Site site, BlockPos pos, double suitability) {
        int x = site.x(), z = site.z();
        if (route!=null && route.reserved(x,z)) return -1;
        var cell = cells.getCell(x & 15, z & 15);
        if (cell == null || cell.isAbsent() || cell.terrain.isVolcano()
                || level.isOutsideBuildHeight(pos) || level.isOutsideBuildHeight(pos.below())
                || !BlockUtils.isSoil(level, pos.below()) || !level.getFluidState(pos).isEmpty()) return -1;
        var biome = level.getBiome(pos);
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH)) return -1;
        double limit = settings.epic() ? Relief.treeLine(level.getSeed(), sea, settings.snowLine.height, x, z)
            : Field.timberline(level.getSeed(), sea, x, z);
        int distance = waterDistance(site, pos);
        if ((cell.terrain.isSubmerged() || biome.is(BiomeTags.IS_RIVER)) && distance >= 16) return -1;
        double bank = Math.min(Field.ramp(0.05, 0.56, cell.riverMask), Field.ramp(1, 9, distance));
        double interior = Field.ramp(0, 0.28, cell.biomeRegionEdge);
        if (settings.forestEdges) {
            for (Direction side : SIDES) {
                if (!level.getBiome(pos.relative(side, 5)).equals(biome)) interior = Math.min(interior, 0.44);
            }
        }
        // A high, sheltered bench can still be a forest. Test exposure separately from elevation.
        boolean woods = biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA)
            || biome.is(Biomes.CHERRY_GROVE) || biome.is(Biomes.GROVE);
        double height = (pos.getY() - sea) / Math.max(1, limit - sea);
        double exposure = Field.ramp(0.70, 1.0, height);
        if (biome.is(BiomeTags.IS_MOUNTAIN) && !woods)
            exposure = Math.max(exposure, 0.55 + 0.45 * Field.ramp(0.10, 0.40, cell.gradient));
        double slope = cell.gradient;
        if (woods && slope > 0.12) {
            int min = pos.getY(), max = min;
            for (Direction d : SIDES) {
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + d.getStepX() * 2, z + d.getStepZ() * 2);
                min = Math.min(min, y);
                max = Math.max(max, y);
            }
            slope = Math.min(slope, 0.10 * (max - min));
        }
        double chance = TreePlacementEngine.waterWeight(distance, suitability);
        chance *= Field.mix(1.0, TreePlacementEngine.mountainWeight(level.getSeed(), x, z), exposure);
        double moisture = plantMoisture(x,z,cell.regionMoisture,cell.riverMask);
        int cap = 5;
        if (settings.watershed() && settings.headwaters.living()) {
            var stand = raccoonman.reterraforged.world.worldgen.wildlands.Succession.stand(
                level.getSeed(),x,z,site.heat(),moisture,slope,exposure,interior,distance);
            moisture = stand.moisture();
            chance *= stand.retention();
            if (settings.headwaters.alpine() && settings.forestEdges && interior < 1) {
                double patch = Field.noise(level.getSeed()+3801,x,z,24);
                double fringe = raccoonman.reterraforged.world.worldgen.wildlands.Mosaic.fringe(
                    interior,moisture,slope,patch);
                chance *= fringe;
                if (fringe < 0.72) cap = 2;
            }
            cap = Math.min(cap,stand.ceiling());
        } else if (settings.watershed()) {
            double disturbance = raccoonman.reterraforged.world.worldgen.wildlands.Weathering.disturbance(level.getSeed(),x,z);
            chance *= 1 - 0.68*disturbance;
            interior *= 1 - 0.90*disturbance;
            moisture = Math.clamp(moisture + 0.20*Field.ramp(12,2,distance) - 0.11*exposure,0,1);
        }
        if(settings.headwaters.grove()) {
            var grove=TrailBiomes.site(biome);
            if(grove!=null) {
                var floor=GroveFloor.of(grove);
                cap=Math.min(cap,floor.ceiling());
                double patch=floor.patch(level.getSeed(),x,z);
                chance*=floor.density()*(1+(grove.cover()==TrailBiomes.Habitat.SCREE ? -.45 : .22)*patch);
            }
        }
        var habitat = new Habitat(slope, moisture, interior, bank,
            limit - pos.getY(), !level.getFluidState(pos.below()).isEmpty());
        int stage = Math.min(cap,engine.stage(site, habitat, chance));
        return exposure > 0.6 ? Math.min(stage, 2) : stage;
    }

    static void planted(String wood, BlockPos pos) {
        if (!TRACE) return;
        var counter = wood.startsWith("minecraft:") ? PLANTED : MODDED;
        if (counter.compareAndSet(false, true)) {
            RTFCommon.LOGGER.info("[RTF forest] planted {} at {} (TerraBlender={}, Lithostitched={})",
                wood, pos, TERRA_BLENDER, LITHOSTITCHED);
        }
    }

    private record Species(Block wood, Block leaves) {}

    private Species guest(Site site, BlockPos pos, Block log) {
        if (settings.watershed() || !engine.guest(site.x(), site.z())) return null;
        var biome = level.getBiome(pos);
        if (log == Blocks.SPRUCE_LOG && (biome.is(Biomes.TAIGA) || biome.is(Biomes.OLD_GROWTH_PINE_TAIGA)
                || biome.is(Biomes.OLD_GROWTH_SPRUCE_TAIGA))) return new Species(Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES);
        if (log == Blocks.OAK_LOG && (biome.is(Biomes.FOREST) || biome.is(Biomes.DARK_FOREST)
                || biome.is(Biomes.FLOWER_FOREST))) return new Species(Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES);
        return null;
    }

    /**
     * Keep a supported source's blocks, soil callback and decorator pass. Only snap a tree to a
     * nearby reservation on matching soil in the same biome. A rejected attempt cannot fill a gap.
     */
    Placement replace(BlockPos origin, Family family, int height, BlockState log, BlockState leaves,
            boolean nativeTree, Consumer<BlockPos> soil, BiConsumer<BlockPos, BlockState> logs,
            BiConsumer<BlockPos, BlockState> foliage) {
        String wood = BuiltInRegistries.BLOCK.getKey(log.getBlock()).toString();
        boolean living = settings.watershed() && settings.headwaters.living();
        boolean sculpted = settings.watershed() && (settings.headwaters.revision()==2 || living && settings.proceduralTrees);
        boolean mapped = living || sculpted;
        boolean provider = mapped && !wood.startsWith("minecraft:");
        if (!sculpted && (settings.watershed() || !settings.proceduralTrees)) {
            switch (TreeForms.Habit.of(wood, family)) {
                case CANES, JOSHUA, UMBRELLA, LOW, STILTS -> { return Placement.ORIGINAL; }
                default -> {}
            }
        }
        int best = -1, distance = 26, band = -1;
        BlockPos anchor = null;
        var biome = level.getBiome(origin);
        if (biome.is(EXCLUDED)) return Placement.ORIGINAL;
        // Only accept a provider's own registered log/leaf pair in a foreign biome.
        // EnhancedTrees already rejects custom root placers, decorators and nonstandard soil.
        if (mapped && !biome.unwrapKey().map(k -> {
            String namespace=k.identifier().getNamespace();
            return TrailBiomes.owned(biome) || wood.startsWith(namespace+":");
        }).orElse(false)) return Placement.ORIGINAL;
        if (settings.watershed() && settings.headwaters.revision()==1 && !TrailBiomes.owned(biome))
            return Placement.ORIGINAL;
        Block ground = level.getBlockState(origin.below()).getBlock();
        for (int i = 0; i < sites.size(); i++) {
            if ((claimed & (1 << i)) != 0) continue;
            Site site = sites.get(i);
            int dx = site.x() - origin.getX(), dz = site.z() - origin.getZ();
            int d = dx * dx + dz * dz;
            if (d >= distance) continue;
            BlockPos pos = surface(site);
            if (Math.abs(pos.getY() - origin.getY()) > 2 || !level.getBiome(pos).equals(biome)
                    || !level.getBlockState(pos.below()).is(ground)) continue;
            int stage = stage(site, pos, 0.88);
            if (stage < 0) continue;
            best = i;
            distance = d;
            anchor = pos;
            band = height <= 4 ? Math.min(1, stage) : stage;
        }
        if (best < 0) return provider ? Placement.ORIGINAL : Placement.CLEARING;
        if (settings.watershed() && !safeArea(anchor,0)) return Placement.ORIGINAL;
        claimed |= 1 << best;
        Species visitor = band >= 2 ? guest(sites.get(best), anchor, log.getBlock()) : null;
        if (visitor != null && (leaves.is(Blocks.SPRUCE_LEAVES) || leaves.is(Blocks.OAK_LEAVES))) {
            log = visitor.wood.defaultBlockState();
            leaves = visitor.leaves.defaultBlockState();
            family = TreeGeometry.family(log, leaves);
            band = Math.min(3, band);
        }
        return TreeGeometry.placePlanned(this, sites.get(best), band, family, anchor, log, leaves, nativeTree,
            soil, logs, foliage) ? Placement.REPLACED : provider || living && !settings.headwaters.trails() ? Placement.ORIGINAL : Placement.CLEARING;
    }

    private void supplement(String id, Site site, BlockPos pos, BiConsumer<BlockPos, BlockState> write) {
        var palette = ForestBiomes.resolve(id, level.getSeed(), site.x(), site.z(), TERRA_BLENDER, LITHOSTITCHED);
        if (palette == null) return;
        int stage = stage(site, pos, palette.abundance());
        if (stage < 0) return;
        var log = BuiltInRegistries.BLOCK.getOptional(Identifier.parse(palette.log()));
        var leaves = BuiltInRegistries.BLOCK.getOptional(Identifier.parse(palette.leaves()));
        if (settings.headwaters.grove() && leaves.isEmpty() && palette.alternativeLeaves()!=null) {
            leaves=BuiltInRegistries.BLOCK.getOptional(Identifier.parse(palette.alternativeLeaves()));
        }
        if (log.isEmpty() || leaves.isEmpty()) return;
        var trunk = log.get().defaultBlockState();
        var crown = leaves.get().defaultBlockState();
        var family = TreeGeometry.family(trunk, crown);
        if (family==null && settings.headwaters.grove() && TreeGeometry.nativePair(trunk,crown)) family=Family.ROUND;
        if (family == null) return;
        if (settings.watershed() && (settings.headwaters.revision()==1 || settings.headwaters.living() && !settings.proceduralTrees)) {
            switch (TreeForms.Habit.of(palette.log(),family)) {
                case CANES, JOSHUA, UMBRELLA, LOW, STILTS -> { return; }
                default -> {}
            }
        }
        // Keep the provider's existing soil. The same preflight and structure checks apply.
        TreeGeometry.placePlanned(this, site, stage, family, pos, trunk, crown, true, below -> {}, write, write);
    }

    /** A source tree gets first refusal. Only known habitats get extra trees in unclaimed slots. */
    void finish() {
        BiConsumer<BlockPos, BlockState> write = (p, block) -> level.setBlock(p, block, 2);
        for (int i = 0; i < sites.size() && remaining > 0; i++) {
            if ((claimed & (1 << i)) != 0) continue;
            var site = sites.get(i);
            var pos = surface(site);
            if (level.isOutsideBuildHeight(pos) || !level.getBlockState(pos).getFluidState().isEmpty()) continue;
            var biome = level.getBiome(pos);
            if (biome.is(EXCLUDED)) continue;
            if (settings.watershed() && settings.headwaters.revision()==1 && !TrailBiomes.owned(biome)) continue;
            if (TERRA_BLENDER || LITHOSTITCHED) {
                var key = biome.unwrapKey().orElse(null);
                if (key != null && !TrailBiomes.owned(biome)) {
                    supplement(key.identifier().toString(), site, pos, write);
                    continue;
                }
            }
            if (route!=null && route.reserved(site.x(),site.z())) continue;
            boolean trails = settings.headwaters.trails();
            if ((biome.is(Biomes.BEACH) || trails && pos.getY() <= sea+4 && pos.getY() >= sea)
                    && level.getBlockState(pos.below()).is(Blocks.SAND)) {
                var cell = cells.getCell(site.x() & 15, site.z() & 15);
                int distance = waterDistance(site, pos);
                if (cell != null && cell.gradient < 0.18 && cell.regionTemperature > (trails ? .57 : .48)
                        && distance >= 2 && distance <= 10 && Field.unit(site.seed(), 3, 8) < (trails ? .38 : .12)) {
                    TreeGeometry.plantPalm(this, site, pos, write);
                }
                continue;
            }
            var habitat = TrailBiomes.site(biome);
            var source = habitat == null ? biome.unwrapKey().orElse(null) : habitat.range().source();
            boolean mountain = (source == Biomes.WINDSWEPT_HILLS) || (source == Biomes.WINDSWEPT_GRAVELLY_HILLS)
                || (source == Biomes.STONY_PEAKS);
            boolean river = (source == Biomes.RIVER) || settings.headwaters.revision()>=2 && (source == Biomes.SWAMP);
            boolean plains = (source == Biomes.PLAINS) || (source == Biomes.SUNFLOWER_PLAINS) || (source == Biomes.MEADOW);
            boolean birch = (source == Biomes.BIRCH_FOREST) || (source == Biomes.OLD_GROWTH_BIRCH_FOREST);
            boolean spruce = (source == Biomes.TAIGA) || (source == Biomes.SNOWY_TAIGA) || (source == Biomes.GROVE)
                || (source == Biomes.OLD_GROWTH_PINE_TAIGA) || (source == Biomes.OLD_GROWTH_SPRUCE_TAIGA);
            boolean dark = (source == Biomes.DARK_FOREST);
            boolean cherry = (source == Biomes.CHERRY_GROVE);
            boolean acacia = (source == Biomes.SAVANNA) || (source == Biomes.SAVANNA_PLATEAU);
            boolean jungle = (source == Biomes.JUNGLE) || (source == Biomes.SPARSE_JUNGLE);
            if (!mountain && !river && !plains && !birch && !spruce && !dark && !cherry && !acacia && !jungle
                    && !(source == Biomes.FOREST) && !(source == Biomes.FLOWER_FOREST) && !(source == Biomes.WINDSWEPT_FOREST)) continue;
            double suitability = plains ? ForestDensity.grove(level.getSeed(), site.x(), site.z())
                : acacia || (source == Biomes.SPARSE_JUNGLE) ? 0.23 : 0.95;
            if (mountain) suitability = 0.19;
            if (habitat != null) suitability=TrailPalette.of(habitat).density(
                habitat,level.getSeed(),site.x(),site.z(),suitability);
            if (river) suitability = 0.48;
            if (suitability == 0 && waterDistance(site, pos) >= 16) continue;
            int stage = stage(site, pos, suitability);
            if (stage < 0) continue;
            if (mountain) spruce = true;
            if (river) stage = Math.min(stage, settings.headwaters.revision()>=2 ? 4 : 2);
            if (plains) birch = Field.unit(site.seed(), 1, 5) < 0.13;
            Block log = birch ? Blocks.BIRCH_LOG : spruce ? Blocks.SPRUCE_LOG : dark ? Blocks.DARK_OAK_LOG
                : cherry ? Blocks.CHERRY_LOG : acacia ? Blocks.ACACIA_LOG : jungle ? Blocks.JUNGLE_LOG : Blocks.OAK_LOG;
            Block leaves = birch ? Blocks.BIRCH_LEAVES : spruce ? Blocks.SPRUCE_LEAVES : dark ? Blocks.DARK_OAK_LEAVES
                : cherry ? Blocks.CHERRY_LEAVES : acacia ? Blocks.ACACIA_LEAVES : jungle ? Blocks.JUNGLE_LEAVES : Blocks.OAK_LEAVES;
            Species visitor = stage >= 2 ? guest(site, pos, log) : null;
            if (visitor != null) {
                log = visitor.wood;
                leaves = visitor.leaves;
                stage = Math.min(stage, 3);
            }
            var trunk = log.defaultBlockState();
            var crown = leaves.defaultBlockState();
            var family = TreeGeometry.family(trunk, crown);
            if (family == null) continue;
            if (spruce && stage >= 4 && !biome.is(Biomes.GROVE)) family = Family.REDWOOD;
            TreeGeometry.placePlanned(this, site, stage, family, pos, trunk, crown, true,
                below -> level.setBlock(below, Blocks.DIRT.defaultBlockState(), 2), write, write);
        }
    }
}
