package raccoonman.reterraforged.world.worldgen.feature.template;

import java.util.List;
import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import raccoonman.reterraforged.world.worldgen.wildlands.Relief;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.RuleBasedStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.SimpleStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.BeehiveDecorator;
import raccoonman.reterraforged.data.worldgen.preset.PresetTemplatePaths;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.feature.template.TreeGeometry.Family;
import raccoonman.reterraforged.world.worldgen.feature.template.template.FeatureTemplate;

public final class EnhancedTrees {
    private static final ThreadLocal<WorldGenRegion> DECORATION = new ThreadLocal<>();
    private static final long GEOMETRY_SALT = 0x7CBA00A5D573682BL;

    private EnhancedTrees() {
    }

    public static WorldGenRegion enter(WorldGenLevel level) {
        WorldGenRegion previous = DECORATION.get();
        if (level != previous && level instanceof WorldGenRegion region && level.getLevel().dimension() == Level.OVERWORLD
                && (Object) level.getLevel().getChunkSource().randomState() instanceof RTFRandomState state) {
            Preset preset = state.preset();
            if (preset != null && preset.miscellaneous().enhancedTreeLibrary) {
                DECORATION.set(region);
            }
        }
        return previous;
    }

    public static void exit(WorldGenRegion previous) {
        if (previous == null) {
            DECORATION.remove();
        } else {
            DECORATION.set(previous);
        }
    }

    public static boolean active(WorldGenLevel level) {
        return level == DECORATION.get();
    }

    public static Placement placeNative(WorldGenLevel level, BlockPos origin, int nativeHeight, TreeFeature config,
            BiConsumer<BlockPos, BlockState> logs, BiConsumer<BlockPos, BlockState> foliage) {
        if (config.rootPlacer().isPresent()
                || !(config.trunkProvider().value() instanceof SimpleStateProvider trunk)
                || !(config.foliageProvider().value() instanceof SimpleStateProvider canopy)
                || !config.decorators().stream().allMatch(BeehiveDecorator.class::isInstance)) {
            return Placement.ORIGINAL;
        }

        RandomSource geometryRandom = random(level, origin);
        BlockState log = trunk.state();
        BlockState leaves = canopy.state();
        BlockStateProvider ground = config.belowTrunkProvider().value();
        boolean nativeSoil = ground instanceof RuleBasedStateProvider
            || (ground instanceof SimpleStateProvider constant && constant.state().is(Blocks.DIRT));
        if (!nativeSoil || !TreeGeometry.supports(log, leaves)) {
            return Placement.ORIGINAL;
        }

        Family family = TreeGeometry.family(log, leaves);
        if (family == Family.CONIFER && log.is(Blocks.SPRUCE_LOG) && nativeHeight >= 17) {
            family = Family.REDWOOD;
        }
        ForestDecoration forest = ForestDecoration.active(level);
        if (family == null) {
            if (forest == null || !forest.settings.headwaters.trails() || !TreeGeometry.nativePair(log,leaves))
                return Placement.ORIGINAL;
            family = Family.ROUND;
        }
        java.util.function.Consumer<BlockPos> soilSetter = below -> {
            BlockState soil = ground.getOptionalState(level, geometryRandom, below);
            if (soil != null) {
                logs.accept(below, soil);
            }
        };
        if (forest != null) {
            return forest.replace(origin, family, nativeHeight + 2, log, leaves, true, soilSetter, logs, foliage);
        }
        double retention = retention(level, origin);
        if (!ForestDensity.keepsTree(level.getSeed(), origin.getX(), origin.getZ(), retention)) {
            return Placement.CLEARING;
        }

        boolean maple = TreeGeometry.maple(log);
        int height = maple ? nativeHeight + 2 : standHeight(family, nativeHeight + 2, retention);
        return TreeGeometry.placeVariants(family, height, maple, geometryRandom, (WorldGenRegion) level, origin,
            null, null, log, leaves, true, soilSetter, logs, foliage) ? Placement.REPLACED : Placement.BARK_FALLBACK;
    }

    static Placement placeTemplate(WorldGenLevel level, BlockPos origin, Identifier id, FeatureTemplate template,
            Mirror mirror, Rotation rotation, BiConsumer<BlockPos, BlockState> writer) {
        Family family;
        BlockState log;
        BlockState leaves;
        if (in(id, PresetTemplatePaths.OAK_SMALL, PresetTemplatePaths.OAK_FOREST, PresetTemplatePaths.OAK_LARGE)) {
            family = Family.ROUND;
            log = Blocks.OAK_LOG.defaultBlockState();
            leaves = Blocks.OAK_LEAVES.defaultBlockState();
        } else if (in(id, PresetTemplatePaths.BIRCH_SMALL, PresetTemplatePaths.BIRCH_FOREST, PresetTemplatePaths.BIRCH_LARGE)) {
            family = Family.SLENDER;
            log = Blocks.BIRCH_LOG.defaultBlockState();
            leaves = Blocks.BIRCH_LEAVES.defaultBlockState();
        } else if (in(id, PresetTemplatePaths.ACACIA_SMALL, PresetTemplatePaths.ACACIA_LARGE)) {
            family = Family.SAVANNA;
            log = Blocks.ACACIA_LOG.defaultBlockState();
            leaves = Blocks.ACACIA_LEAVES.defaultBlockState();
        } else if (in(id, PresetTemplatePaths.DARK_OAK_SMALL, PresetTemplatePaths.DARK_OAK_LARGE)) {
            family = Family.WIDE;
            log = Blocks.DARK_OAK_LOG.defaultBlockState();
            leaves = Blocks.DARK_OAK_LEAVES.defaultBlockState();
        } else if (in(id, PresetTemplatePaths.WILLOW_SMALL, PresetTemplatePaths.WILLOW_LARGE)) {
            family = Family.WILLOW;
            log = Blocks.OAK_LOG.defaultBlockState();
            leaves = Blocks.OAK_LEAVES.defaultBlockState();
        } else if (in(id, PresetTemplatePaths.PINE, PresetTemplatePaths.SPRUCE_SMALL, PresetTemplatePaths.SPRUCE_LARGE,
                PresetTemplatePaths.REDWOOD_LARGE, PresetTemplatePaths.REDWOOD_HUGE)) {
            family = in(id, PresetTemplatePaths.REDWOOD_LARGE, PresetTemplatePaths.REDWOOD_HUGE) ? Family.REDWOOD : Family.CONIFER;
            log = Blocks.SPRUCE_LOG.defaultBlockState();
            leaves = Blocks.SPRUCE_LEAVES.defaultBlockState();
        } else {
            return Placement.ORIGINAL;
        }
        if (!TreeGeometry.supports(log, leaves) || !template.hasTreePalette(log.getBlock(), leaves.getBlock())) {
            return Placement.ORIGINAL;
        }
        ForestDecoration forest = ForestDecoration.active(level);
        if (forest != null) {
            return forest.replace(origin, family, template.getDimensions(mirror, rotation).getSizeY(),
                log, leaves, false, below -> {}, writer, writer);
        }
        double retention = retention(level, origin);
        if (!ForestDensity.keepsTree(level.getSeed(), origin.getX(), origin.getZ(), retention)) {
            return Placement.CLEARING;
        }

        int height = template.getDimensions(mirror, rotation).getSizeY();
        // Keep the original small and shrub routes. The explicit forest/large routes can
        // draw the add-on's taller intact specimens within the documented size bands.
        if (PresetTemplatePaths.SPRUCE_LARGE.contains(id)) {
            height = Math.max(height, 13);
        } else if (PresetTemplatePaths.OAK_FOREST.contains(id)) {
            height = Math.max(height, 11);
        }
        return TreeGeometry.placeVariants(family, standHeight(family, height, retention), false, random(level, origin),
            (WorldGenRegion) level, origin, mirror, rotation, log, leaves, false, below -> {}, writer, writer)
            ? Placement.REPLACED : Placement.BARK_FALLBACK;
    }

    private static double retention(WorldGenLevel level, BlockPos origin) {
        var biome = level.getBiome(origin);
        boolean forest = biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA) || biome.is(BiomeTags.IS_JUNGLE);
        double cover = ForestDensity.retention(level.getSeed(), origin.getX(), origin.getZ(), forest);
        if ((Object) level.getLevel().getChunkSource().randomState() instanceof RTFRandomState state
                && state.preset() != null && state.preset().miscellaneous().wildlands) {
            int sea = state.preset().world().properties.seaLevel - 1;
            var settings = state.preset().miscellaneous();
            if (settings.epic()) {
                cover = Relief.stands(level.getSeed(), origin.getX(), origin.getZ(), forest);
            }
            double limit = settings.epic() ? Relief.treeLine(level.getSeed(), sea, settings.snowLine.height,
                origin.getX(), origin.getZ()) : raccoonman.reterraforged.world.worldgen.wildlands.Field.timberline(level.getSeed(), sea, origin.getX(), origin.getZ());
            cover *= raccoonman.reterraforged.world.worldgen.wildlands.Field.ramp(limit + 6, limit - 27, origin.getY());
        }
        return cover;
    }

    private static int standHeight(Family family, int height, double retention) {
        if ((family == Family.CONIFER || family == Family.REDWOOD) && height >= 12 && height <= 35) {
            return height + (retention >= 0.87 ? 2 : retention <= 0.40 ? -2 : 0);
        }
        return height;
    }

    /** Used by the original tree placer after an eligible shape failed to fit. */
    public static BlockState barkFallback(BlockState state) {
        return TreeGeometry.barkFallback(state);
    }

    public enum Placement {
        ORIGINAL, CLEARING, REPLACED, BARK_FALLBACK
    }

    @SafeVarargs
    private static boolean in(Identifier id, List<Identifier>... pools) {
        for (List<Identifier> pool : pools) {
            if (pool.contains(id)) {
                return true;
            }
        }
        return false;
    }

    private static RandomSource random(WorldGenLevel level, BlockPos origin) {
        return RandomSource.create(level.getSeed() ^ origin.asLong() ^ GEOMETRY_SALT);
    }
}
