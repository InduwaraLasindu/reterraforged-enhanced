package raccoonman.reterraforged.world.worldgen.feature.template;

import java.util.List;
import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.WorldGenRegion;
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

    public static boolean placeNative(WorldGenLevel level, BlockPos origin, int nativeHeight, TreeFeature config,
            BiConsumer<BlockPos, BlockState> logs, BiConsumer<BlockPos, BlockState> foliage) {
        if (config.rootPlacer().isPresent()
                || !(config.trunkProvider().value() instanceof SimpleStateProvider trunk)
                || !(config.foliageProvider().value() instanceof SimpleStateProvider canopy)
                || !config.decorators().stream().allMatch(BeehiveDecorator.class::isInstance)) {
            return false;
        }

        RandomSource geometryRandom = random(level, origin);
        BlockState log = trunk.state();
        BlockState leaves = canopy.state();
        BlockStateProvider ground = config.belowTrunkProvider().value();
        boolean nativeSoil = ground instanceof RuleBasedStateProvider
            || (ground instanceof SimpleStateProvider constant && constant.state().is(Blocks.DIRT));
        if (!nativeSoil || !TreeGeometry.supports(log, leaves)) {
            return false;
        }

        Family family = TreeGeometry.family(log, leaves);
        if (family == Family.CONIFER && log.is(Blocks.SPRUCE_LOG) && nativeHeight >= 17) {
            family = Family.REDWOOD;
        }
        TreeGeometry shape = family == null ? null : family.choose(nativeHeight + 2, TreeGeometry.maple(log), geometryRandom);
        if (shape == null) {
            return false;
        }
        Mirror mirror = Mirror.values()[geometryRandom.nextInt(Mirror.values().length)];
        Rotation rotation = Rotation.values()[geometryRandom.nextInt(Rotation.values().length)];
        return shape.place((WorldGenRegion) level, origin, mirror, rotation, log, leaves, true, below -> {
            BlockState soil = ground.getOptionalState(level, geometryRandom, below);
            if (soil != null) {
                logs.accept(below, soil);
            }
        }, logs, foliage);
    }

    static boolean placeTemplate(WorldGenLevel level, BlockPos origin, Identifier id, FeatureTemplate template,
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
            return false;
        }
        if (!TreeGeometry.supports(log, leaves) || !template.hasTreePalette(log.getBlock(), leaves.getBlock())) {
            return false;
        }
        int height = template.getDimensions(mirror, rotation).getSizeY();
        // Keep the original small and shrub routes. The explicit forest/large routes can
        // draw the add-on's taller intact specimens within the documented size bands.
        if (PresetTemplatePaths.SPRUCE_LARGE.contains(id)) {
            height = Math.max(height, 13);
        } else if (PresetTemplatePaths.OAK_FOREST.contains(id)) {
            height = Math.max(height, 11);
        }
        TreeGeometry shape = family.choose(height, false, random(level, origin));
        return shape != null && shape.place((WorldGenRegion) level, origin, mirror, rotation, log, leaves, false,
            below -> {}, writer, writer);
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
