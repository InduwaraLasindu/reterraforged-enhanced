package raccoonman.reterraforged.world.worldgen.feature.template;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.worldgen.feature.template.template.FeatureTemplate;

final class TreeGeometry {
    private static final String RESOURCE_ROOT = "/reterraforged/enhanced_trees/";
    private static final int FORMAT = 0x52544654; // RTFT
    private static final int MAX_HEIGHT = 40;
    private static final int FIRST_LEAF = 3;
    private static final int FIRST_BARK = 9;
    private static final int FIRST_STRIPPED = 12;
    private static final int FIRST_VINE = 15;
    private static final int MOSS = 19;
    private static final int FIRST_ALTERNATE = 20;
    private static final int STATE_COUNT = 26;
    private static final int ROOT_DEPTH = 2;

    private final int[] voxels;
    private final BitSet exposedEnds;
    private final double crownCover;
    private final int height;
    private final int radius;

    private TreeGeometry(int[] voxels, int height, int radius, BitSet exposedEnds) {
        this.voxels = voxels;
        this.exposedEnds = exposedEnds;
        this.crownCover = crownCover(voxels, height);
        this.height = height;
        this.radius = radius;
    }

    static Family family(BlockState log, BlockState leaves) {
        Palette palette = palette(log, leaves);
        return palette == null ? null : palette.family();
    }

    private static Palette palette(BlockState log, BlockState leaves) {
        String key = BuiltInRegistries.BLOCK.getKey(log.getBlock()) + "\t" + BuiltInRegistries.BLOCK.getKey(leaves.getBlock());
        return Palettes.MATERIALS.get(key);
    }

    private static final Palette NATIVE = new Palette(Family.ROUND,"-","-","-");

    static boolean nativePair(BlockState log, BlockState leaves) {
        var trunk = BuiltInRegistries.BLOCK.getKey(log.getBlock());
        var leaf = BuiltInRegistries.BLOCK.getKey(leaves.getBlock());
        if (trunk.getNamespace().equals("minecraft")) {
            return ((log.is(Blocks.PALE_OAK_LOG) && leaves.is(Blocks.PALE_OAK_LEAVES))
                || (log.is(Blocks.MANGROVE_LOG) && leaves.is(Blocks.MANGROVE_LEAVES))) && supports(log,leaves);
        }
        return trunk.getNamespace().equals(leaf.getNamespace())
            && supports(log,leaves);
    }

    static boolean maple(BlockState log) {
        String id = BuiltInRegistries.BLOCK.getKey(log.getBlock()).toString();
        return id.equals("biomesoplenty:maple_log") || id.equals("natures_spirit:maple_log");
    }

    static boolean supports(BlockState log, BlockState leaves) {
        return log.is(BlockTags.LOGS) && log.hasProperty(BlockStateProperties.AXIS)
            && leaves.is(BlockTags.LEAVES) && leaves.hasProperty(BlockStateProperties.DISTANCE)
            && leaves.hasProperty(BlockStateProperties.PERSISTENT);
    }

    boolean place(WorldGenRegion level, BlockPos origin, Mirror mirror, Rotation rotation, BlockState log, BlockState leaves,
            boolean nativeTree, Consumer<BlockPos> finishSoil, BiConsumer<BlockPos, BlockState> logSetter,
            BiConsumer<BlockPos, BlockState> leafSetter) {
        return place(level, origin, mirror, rotation, log, leaves, nativeTree, finishSoil, logSetter, leafSetter, null);
    }

    private boolean place(WorldGenRegion level, BlockPos origin, Mirror mirror, Rotation rotation, BlockState log,
            BlockState leaves, boolean nativeTree, Consumer<BlockPos> finishSoil, BiConsumer<BlockPos, BlockState> logSetter,
            BiConsumer<BlockPos, BlockState> leafSetter, TreeDetails details) {
        boolean beach = details != null && details.beach();
        var plan = ForestDecoration.active(level);
        boolean original = plan != null && plan.settings.watershed();
        int reach = this.radius + 2;
        ChunkPos center = level.getCenter();
        if (((origin.getX() - reach) >> 4) < center.x() - 1 || ((origin.getX() + reach) >> 4) > center.x() + 1
                || ((origin.getZ() - reach) >> 4) < center.z() - 1 || ((origin.getZ() + reach) >> 4) > center.z() + 1
                || level.isOutsideBuildHeight(origin.above(this.height + 2))) {
            return false;
        }

        Palette palette = palette(log, leaves);
        if (palette == null && original && plan.settings.headwaters.trails() && nativePair(log,leaves)) palette=NATIVE;
        if (palette == null) {
            return false;
        }
        BlockState[] states = states(palette, log, leaves, mirror, rotation);
        if (original && plan.settings.headwaters.trails()) {
            addWood(states,FIRST_BARK,allSided(log,palette.wood()),mirror,rotation);
        }
        if (original && !plan.settings.headwaters.trails() && (plan.settings.headwaters.revision()==2 || plan.settings.headwaters.living() && plan.settings.proceduralTrees)) {
            states=java.util.Arrays.copyOf(states,34);
            states[26]=BuiltInRegistries.BLOCK.getOptional(Identifier.parse("minecraft:purple_stained_glass")).orElse(Blocks.GLASS).defaultBlockState();
            states[27]=BuiltInRegistries.BLOCK.getOptional(Identifier.parse("minecraft:purple_wool")).orElse(Blocks.GLASS).defaultBlockState();
            states[28]=BuiltInRegistries.BLOCK.getOptional(Identifier.parse("minecraft:magenta_stained_glass")).orElse(Blocks.GLASS).defaultBlockState();
            states[29]=BuiltInRegistries.BLOCK.getOptional(Identifier.parse("minecraft:pink_stained_glass")).orElse(Blocks.GLASS).defaultBlockState();
            states[30]=BuiltInRegistries.BLOCK.getOptional(Identifier.parse("minecraft:purple_stained_glass_pane")).orElse(Blocks.GLASS).defaultBlockState();
            states[31]=BuiltInRegistries.BLOCK.getOptional(Identifier.parse("minecraft:magenta_stained_glass_pane")).orElse(Blocks.GLASS).defaultBlockState();
            if (states[FIRST_BARK] == null) addWood(states,FIRST_BARK,log,mirror,rotation);
            String key = BuiltInRegistries.BLOCK.getKey(log.getBlock()).toString();
            var fence = BuiltInRegistries.BLOCK.getOptional(Identifier.parse(key.replaceFirst("_log$", "_fence")))
                .map(block -> block.defaultBlockState())
                .filter(block -> block.hasProperty(BlockStateProperties.EAST) && block.hasProperty(BlockStateProperties.WEST)
                    && block.hasProperty(BlockStateProperties.NORTH) && block.hasProperty(BlockStateProperties.SOUTH))
                .orElse(Blocks.OAK_FENCE.defaultBlockState());
            states[32]=fence.setValue(BlockStateProperties.EAST,true).setValue(BlockStateProperties.WEST,true).rotate(rotation);
            states[33]=fence.setValue(BlockStateProperties.NORTH,true).setValue(BlockStateProperties.SOUTH,true).rotate(rotation);
        }
        // A pale stripped end still reads as a cut from above. Use the species' bark
        // for both types of end, preserving the source axis and interior accents.
        BlockState[] bark = new BlockState[3];
        addWood(bark, 0, allSided(log, palette.wood()), mirror, rotation);
        BlockPos[] positions = new BlockPos[this.voxels.length];
        // Keep every authored voxel. Prefer buried roots for mature templates,
        // but keep the original anchor as a fallback on shallow soil.
        boolean embed = original && plan.settings.headwaters.mosaic() && !beach && height >= 5;
        for (int attempt = 0; attempt <= (beach ? 0 : ROOT_DEPTH); attempt++) {
            int depth = embed ? (attempt + 1) % (ROOT_DEPTH + 1) : attempt;
            BlockPos anchor = origin.below(depth);
            if (level.isOutsideBuildHeight(anchor.below()) || !level.ensureCanWrite(anchor.below())
                    || !level.ensureCanWrite(anchor.above(this.height))) {
                continue;
            }
            boolean overlap = original && plan.settings.headwaters.living();
            if (this.preflight(level, anchor, depth, mirror, rotation, states, positions, nativeTree, beach, overlap)) {
                if (original && plan.settings.headwaters.trails() && !grounded(level,positions)) continue;
                for (int index = 0; index < this.voxels.length; index++) {
                    int voxel = this.voxels[index];
                    int code = state(voxel);
                    BlockPos target = positions[index];
                    if (isWood(code)) {
                        if (y(voxel) == 0) {
                            finishSoil.accept(target.below());
                        }
                        BlockState wood = (!original || plan.settings.headwaters.living()) && this.exposedEnds.get(index) ? bark[code % 3] : states[code];
                        if (details != null && depth == 0 && y(voxel) < details.slim()) wood = details.stem(wood);
                        logSetter.accept(target, wood);
                    } else if (isLeaf(code)) {
                        if (target != null) leafSetter.accept(target, states[code]);
                    }
                }
                for (int index = 0; index < this.voxels.length; index++) {
                    int code = state(this.voxels[index]);
                    if ((code >= FIRST_VINE && code < FIRST_ALTERNATE) || code >= STATE_COUNT) {
                        level.setBlock(positions[index], states[code], 2);
                    }
                }
                if (details != null && !original) details.finish(positions, anchor, height);
                return true;
            }
        }
        return false;
    }

    // A one-block shelf above a cave or a suspended sand block cannot carry a trunk.
    // Check every transformed foot before making the first write, including leaning palms.
    private boolean grounded(WorldGenRegion level, BlockPos[] positions) {
        for (int i=0;i<voxels.length;i++) {
            if (y(voxels[i])!=0 || !isWood(state(voxels[i]))) continue;
            BlockPos p=positions[i].below(2);
            if (level.isOutsideBuildHeight(p)) return false;
            BlockState support=level.getBlockState(p);
            if (!support.getFluidState().isEmpty() || support.is(BlockTags.LEAVES)
                    || support.is(BlockTags.LOGS) || !support.isFaceSturdy(level,p,Direction.UP)) return false;
        }
        return true;
    }

    private boolean preflight(WorldGenRegion level, BlockPos anchor, int depth, Mirror mirror, Rotation rotation,
            BlockState[] states, BlockPos[] positions, boolean nativeTree, boolean beach, boolean overlap) {
        BlockPos.MutableBlockPos relative = new BlockPos.MutableBlockPos();
        for (int index = 0; index < this.voxels.length; index++) {
            int voxel = this.voxels[index];
            int code = state(voxel);
            int layer = y(voxel);
            relative.set(x(voxel), layer, z(voxel));
            BlockPos target = FeatureTemplate.transform(relative, mirror, rotation).offset(anchor);
            BlockState current = level.getBlockState(target);
            boolean replaceable = !current.is(BlockTags.LEAVES) && (nativeTree
                ? BlockUtils.canSaplingTreeReplace(level, target) : BlockUtils.canTreeReplace(level, target));
            // Shared leaf volume is allowed only for a matching, non-persistent
            // species. Preserve the shorter path to either trunk. Never eat a log.
            if (overlap && isLeaf(code) && states[code] != null && current.is(states[code].getBlock())
                    && !current.getValue(BlockStateProperties.PERSISTENT) && current.getFluidState().isEmpty()) {
                if (current.getValue(BlockStateProperties.DISTANCE) <= states[code].getValue(BlockStateProperties.DISTANCE)) {
                    positions[index] = null;
                    continue;
                }
                replaceable = true;
            }
            // Only authored wood that descends below the original placement surface can enter natural ground.
            boolean embeddedRoot = isWood(code) && layer < depth && supportsRoot(level, target);
            if (states[code] == null || !current.getFluidState().isEmpty() || (!replaceable && !embeddedRoot)
                    || (layer == 0 && isWood(code) && !supportsRoot(level, target.below())
                        && !(beach && level.getBlockState(target.below()).is(Blocks.SAND)))) {
                return false;
            }
            positions[index] = target;
        }
        return true;
    }

    private static boolean supportsRoot(WorldGenRegion level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && BlockUtils.isSoil(level, pos)
            && state.isFaceSturdy(level, pos, Direction.UP);
    }

    private static boolean isWood(int code) {
        return code < FIRST_LEAF || code >= FIRST_BARK && code < FIRST_VINE;
    }

    private static boolean isLeaf(int code) {
        return (code >= FIRST_LEAF && code < FIRST_BARK) || code >= FIRST_ALTERNATE && code < STATE_COUNT;
    }

    private static BlockState[] states(Palette palette, BlockState log, BlockState leaves, Mirror mirror, Rotation rotation) {
        BlockState[] states = new BlockState[STATE_COUNT];
        addWood(states, 0, log, mirror, rotation);
        addWood(states, FIRST_BARK, wood(palette.wood(), log), mirror, rotation);
        addWood(states, FIRST_STRIPPED, wood(palette.stripped(), log), mirror, rotation);
        addLeaves(states, FIRST_LEAF, leaves);
        BlockState alternate = palette.alternate().equals("-") ? leaves
            : BuiltInRegistries.BLOCK.getOptional(Identifier.parse(palette.alternate()))
                .map(block -> block.defaultBlockState()).orElse(null);
        addLeaves(states, FIRST_ALTERNATE, alternate);
        BlockState vine = Blocks.VINE.defaultBlockState();
        states[FIRST_VINE] = vine.setValue(BlockStateProperties.EAST, true).mirror(mirror).rotate(rotation);
        states[FIRST_VINE + 1] = vine.setValue(BlockStateProperties.WEST, true).mirror(mirror).rotate(rotation);
        states[FIRST_VINE + 2] = vine.setValue(BlockStateProperties.SOUTH, true).mirror(mirror).rotate(rotation);
        states[FIRST_VINE + 3] = vine.setValue(BlockStateProperties.NORTH, true).mirror(mirror).rotate(rotation);
        states[MOSS] = Blocks.MOSS_CARPET.defaultBlockState();
        return states;
    }

    private static void addLeaves(BlockState[] states, int start, BlockState leaves) {
        if (leaves == null || !leaves.is(BlockTags.LEAVES) || !leaves.hasProperty(BlockStateProperties.DISTANCE)
                || !leaves.hasProperty(BlockStateProperties.PERSISTENT)) {
            return;
        }
        if (leaves.hasProperty(BlockStateProperties.WATERLOGGED)) {
            leaves = leaves.setValue(BlockStateProperties.WATERLOGGED, false);
        }
        for (int distance = 1; distance <= 6; distance++) {
            states[start + distance - 1] = leaves.setValue(BlockStateProperties.DISTANCE, distance)
                .setValue(BlockStateProperties.PERSISTENT, false);
        }
    }

    private static BlockState wood(String name, BlockState log) {
        if (name.equals("-")) {
            return log; // The add-on uses the matching log when the source profile provides no accent material.
        }
        return BuiltInRegistries.BLOCK.getOptional(Identifier.parse(name)).map(block -> block.defaultBlockState())
            .filter(state -> state.is(BlockTags.LOGS)).orElse(null);
    }

    static BlockState barkFallback(BlockState state) {
        if (!state.is(BlockTags.LOGS) || !state.hasProperty(BlockStateProperties.AXIS)) {
            return state;
        }
        BlockState bark = allSided(state, "-");
        return bark == state ? state : bark.setValue(BlockStateProperties.AXIS, state.getValue(BlockStateProperties.AXIS));
    }

    private static BlockState allSided(BlockState log, String knownWood) {
        if (log == null) {
            return null;
        }
        BlockState namedWood = knownWood.equals("-") ? null : wood(knownWood, log);
        if (namedWood != null && namedWood.hasProperty(BlockStateProperties.AXIS)) {
            return namedWood;
        }
        Identifier key = BuiltInRegistries.BLOCK.getKey(log.getBlock());
        String path = key.getPath();
        if (!path.endsWith("_log")) {
            return log;
        }
        return BuiltInRegistries.BLOCK.getOptional(key.withPath(path.substring(0, path.length() - 4) + "_wood"))
            .map(block -> block.defaultBlockState())
            .filter(state -> state.is(BlockTags.LOGS) && state.hasProperty(BlockStateProperties.AXIS))
            .orElse(log);
    }

    private static BitSet exposedEnds(int[] voxels, int radius) {
        BitSet occupiedByWood = new BitSet();
        int width = radius * 2 + 3;
        int layer = width * width;
        for (int voxel : voxels) {
            if (isWood(state(voxel))) {
                occupiedByWood.set(woodIndex(voxel, radius, width, layer));
            }
        }
        BitSet exposed = new BitSet();
        Direction.Axis[] axes = Direction.Axis.values();
        for (int index = 0; index < voxels.length; index++) {
            int code = state(voxels[index]);
            if (!isWood(code) || (code >= FIRST_BARK && code < FIRST_STRIPPED)) {
                continue;
            }
            int stride = switch (axes[code % axes.length]) {
                case X -> 1;
                case Y -> layer;
                case Z -> width;
            };
            int pos = woodIndex(voxels[index], radius, width, layer);
            if (!occupiedByWood.get(pos - stride) || !occupiedByWood.get(pos + stride)) {
                exposed.set(index);
            }
        }
        return exposed;
    }

    private static int woodIndex(int voxel, int radius, int width, int layer) {
        return (y(voxel) + 1) * layer + (z(voxel) + radius + 1) * width + x(voxel) + radius + 1;
    }

    // Measure the original canopy once at load time. A column counts as covered
    // only when its highest leaf is above every branch in that column.
    private static double crownCover(int[] voxels, int height) {
        int[] top = new int[32 * 32];
        int columns = 0;
        int leafy = 0;
        int leaves = 0;
        int wood = 0;
        for (int voxel : voxels) {
            int code = state(voxel);
            if (isLeaf(code)) {
                leaves++;
            } else if (isWood(code)) {
                wood++;
            } else {
                continue;
            }
            // Count branch tips in the canopy, excluding the base and flared roots.
            if (y(voxel) < height / 4) {
                continue;
            }
            int column = voxel & 1023;
            int previous = top[column];
            int layer = y(voxel) + 1;
            if (layer > Math.abs(previous)) {
                if (previous == 0) columns++;
                if (previous > 0) leafy--;
                top[column] = isLeaf(code) ? layer : -layer;
                if (top[column] > 0) leafy++;
            }
        }
        return (double) leafy / Math.max(1, columns) + (double) leaves / (leaves + wood);
    }

    // A short random draw keeps variety within each species and height band.
    private static int choose(List<TreeGeometry> candidates, RandomSource random, int excluded) {
        int size = candidates.size();
        int best = -1;
        for (int draw = 0; draw < 4; draw++) {
            int index = random.nextInt(excluded < 0 ? size : size - 1);
            if (excluded >= 0 && index >= excluded) index++;
            if (best < 0 || candidates.get(index).crownCover > candidates.get(best).crownCover) {
                best = index;
            }
        }
        return best;
    }

    private record FormKey(String wood, Family family, int index, boolean inherited) {
    }

    // Only the finite catalogue of supported log IDs can reach this cache.
    private static final Map<FormKey, TreeGeometry> FORMS = new ConcurrentHashMap<>();

    private static TreeGeometry form(String wood, Family family, int stage, RandomSource random) {
        return form(wood, family, stage, random, false);
    }

    private static TreeGeometry form(String wood, Family family, int stage, RandomSource random, boolean inherited) {
        int index = stage * TreeForms.PER_STAGE + random.nextInt(TreeForms.PER_STAGE);
        return FORMS.computeIfAbsent(new FormKey(wood, family, index, inherited), key -> {
            int[] voxels = TreeForms.generate(key.wood(), key.family(), key.index(), key.inherited());
            int height = 0;
            int radius = 0;
            for (int voxel : voxels) {
                height = Math.max(height, y(voxel));
                radius = Math.max(radius, Math.max(Math.abs(x(voxel)), Math.abs(z(voxel))));
            }
            return new TreeGeometry(voxels, height, radius, exposedEnds(voxels, radius));
        });
    }

    private static final int[] TARGET_HEIGHT = {3, 6, 10, 15, 21, 31};
    private static final int[] MAX_STAGE_HEIGHT = {4, 8, 13, 18, 26, 41};

    /** Select an intact shape inside the reservation. No resizing or clipping to fit a site. */
    private record CrownKey(String wood, SculptedCrown.Style style, int band, int variant, boolean trails, boolean grove) {}
    private static final java.util.concurrent.ConcurrentMap<CrownKey,TreeGeometry> CROWNS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Set<String> SEEN = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static TreeGeometry shaped(String wood, SculptedCrown.Style style, int band, int variant, boolean trails, boolean grove) {
        return CROWNS.computeIfAbsent(new CrownKey(wood,style,band,variant,trails,grove), k -> {
            int[] a=grove ? SculptedCrown.grove(style,band,variant,wood) : trails ? SculptedCrown.trail(style,band,variant,wood) : SculptedCrown.grow(style,band,variant,wood);
            int height=0, radius=0;
            for (int v:a) {
                height=Math.max(height,y(v));
                radius=Math.max(radius,Math.max(Math.abs(x(v)),Math.abs(z(v))));
            }
            return new TreeGeometry(a,height,radius,exposedEnds(a,radius));
        });
    }

    static boolean placePlanned(ForestDecoration forest, TreePlacementEngine.Site site, int stage,
            Family family, BlockPos origin, BlockState log, BlockState leaves, boolean nativeTree,
            Consumer<BlockPos> soil, BiConsumer<BlockPos, BlockState> logs, BiConsumer<BlockPos, BlockState> foliage) {
        if (!supports(log, leaves)) return false;
        String wood = BuiltInRegistries.BLOCK.getKey(log.getBlock()).toString();
        boolean maple = maple(log);
        var habit = TreeForms.Habit.of(wood, family);
        boolean specialist = habit != TreeForms.Habit.NORMAL && habit != TreeForms.Habit.FRONDS;
        RandomSource random = RandomSource.create(site.seed() ^ ((long) wood.hashCode() << 32) ^ family.name().hashCode());
        boolean library = forest.settings.watershed();
        Mirror facing = library ? Mirror.NONE : Mirror.values()[random.nextInt(Mirror.values().length)];
        Rotation turning = Rotation.values()[random.nextInt(Rotation.values().length)];
        boolean living = library && forest.settings.headwaters.living();
        if (library && (forest.settings.headwaters.trails() || forest.settings.headwaters.revision()==2 || living && forest.settings.proceduralTrees && !maple)) {
            var style = SculptedCrown.style(wood,family.name());
            if (log.is(Blocks.OAK_LOG)) {
                var biome = forest.level.getBiome(origin);
                if (biome.is(net.minecraft.world.level.biome.Biomes.SWAMP)
                        || biome.is(net.minecraft.world.level.biome.Biomes.RIVER)
                        || forest.waterDistance(site,origin)<=6) style=SculptedCrown.Style.WILLOW;
            }
            for (int i=0;i<3;i++) {
                int band=Math.max(0,stage-(i==2 ? 1:0));
                int index=random.nextInt(SculptedCrown.VARIANTS);
                var tree=shaped(wood,style,band,index,forest.settings.headwaters.trails(),forest.settings.headwaters.grove());
                if (living && tree.radius > TreePlacementEngine.crownLimit(band)) continue;
                if(tree.voxels.length+2>forest.remaining || !forest.safeArea(origin,tree.radius))continue;
                if(tree.place(forest.level,origin,Mirror.NONE,turning,log,leaves,nativeTree,soil,logs,foliage,null)) {
                    forest.remaining-=tree.voxels.length;
                    ForestDecoration.planted(wood,origin);
                    if(SEEN.add(wood+"/"+style))RTFCommon.LOGGER.info("[RTF crown] {} {} tier {} variant {} at {}",wood,style,band,index,origin);
                    return true;
                }
            }
            // A blocked niche cannot turn a clump of canes into an oak or replace provider roots.
            if (forest.settings.headwaters.trails() || specialist || !wood.startsWith("minecraft:")) return false;
        }
        // A single smaller retry also serves an imported family with no exact height match.
        for (int attempt = 0; attempt < 2; attempt++) {
            int band = attempt == 0 ? stage : Math.max(0, stage - 1);
            int maxRadius = TreePlacementEngine.crownLimit(band);
            TreeGeometry chosen = null;
            boolean generated = false;
            if (!library && forest.settings.proceduralTrees && (specialist || random.nextInt(100) < (maple ? 15 : 90))) {
                TreeGeometry shape = form(wood, family, band, random, true);
                if (shape.radius > maxRadius) shape = form(wood, family, band, random, true);
                if (shape.radius <= maxRadius) { chosen = shape; generated = true; }
            }
            if (chosen == null && (living && maple || !specialist || habit == TreeForms.Habit.FLOWERING || habit == TreeForms.Habit.BOTTLE
                    || habit == TreeForms.Habit.SPIRE || habit == TreeForms.Habit.COLUMN)) {
                var options = library && forest.settings.headwaters.mosaic()
                    ? family.fitting(band, maple) : family.candidates(TARGET_HEIGHT[band], maple);
                for (int i = 0; i < 5 && !options.isEmpty(); i++) {
                    TreeGeometry shape = options.get(random.nextInt(options.size()));
                    if (shape.radius <= maxRadius && shape.height + 1 <= MAX_STAGE_HEIGHT[band]
                            && (chosen == null || shape.crownCover > chosen.crownCover)) chosen = shape;
                }
            }
            if (chosen == null || chosen.voxels.length + 2 > forest.remaining || !forest.safeArea(origin, chosen.radius)) continue;
            boolean detail = !library && forest.settings.forestObjects && habit != TreeForms.Habit.CANES && habit != TreeForms.Habit.FRONDS;
            int slim = generated && detail && band > 0 && band <= 2 && random.nextInt(8) == 0 ? chosen.slimBase() : 0;
            var accents = detail ? new TreeDetails(forest, site.seed(), log, slim, false) : null;
            // Rotate the complete template around its author-defined anchor. Try the
            // opposite aspect on a bank before stepping down a size class.
            boolean placed = chosen.place(forest.level, origin, facing, turning, log, leaves, nativeTree, soil, logs, foliage, accents);
            if (!placed && living && chosen.radius > 1)
                placed = chosen.place(forest.level,origin,facing,Rotation.values()[(turning.ordinal()+2)%4],
                    log,leaves,nativeTree,soil,logs,foliage,accents);
            if (placed) {
                if (living && SEEN.add("library/"+wood))
                    RTFCommon.LOGGER.info("[RTF grove] {} {} tier {} radius {} at {}",wood,family,band,chosen.radius,origin);
                forest.remaining -= chosen.voxels.length;
                ForestDecoration.planted(wood, origin);
                return true;
            }
        }
        return false;
    }

    // The two lowest sections of some young procedural trees can be thin posts. Require one
    // continuous central stem with no low foliage, roots or forks and a full log immediately above.
    private int slimBase() {
        int layers = 3;
        for (int v : voxels) {
            if (y(v) < layers && (!isWood(state(v)) || x(v) != 0 || z(v) != 0)) layers = y(v);
            if (layers < 2) return 0;
        }
        return layers - 1;
    }

    static void plantPalm(ForestDecoration forest, TreePlacementEngine.Site site, BlockPos pos,
            BiConsumer<BlockPos, BlockState> write) {
        if (site.stage() < 2) return;
        var log = Blocks.JUNGLE_LOG.defaultBlockState();
        var leaves = Blocks.JUNGLE_LEAVES.defaultBlockState();
        var coconut = BuiltInRegistries.BLOCK.getOptional(Identifier.parse("natures_spirit:coconut_log"));
        var fronds = BuiltInRegistries.BLOCK.getOptional(Identifier.parse("natures_spirit:coconut_leaves"));
        if (coconut.isPresent() && fronds.isPresent()
                && supports(coconut.get().defaultBlockState(), fronds.get().defaultBlockState())) {
            log = coconut.get().defaultBlockState();
            leaves = fronds.get().defaultBlockState();
        }
        if (!supports(log, leaves)) return;
        RandomSource rng = RandomSource.create(site.seed());
        int stage = Math.min(3, site.stage());
        TreeGeometry shape;
        if (forest.settings.watershed() && (forest.settings.headwaters.trails() || forest.settings.headwaters.revision()==2 || forest.settings.headwaters.living() && forest.settings.proceduralTrees)) {
            shape=shaped(BuiltInRegistries.BLOCK.getKey(log.getBlock()).toString(), SculptedCrown.Style.PALM,
                stage, rng.nextInt(SculptedCrown.VARIANTS),forest.settings.headwaters.trails(),forest.settings.headwaters.grove());
        } else if (!forest.settings.watershed() && forest.settings.proceduralTrees) {
            shape = form(BuiltInRegistries.BLOCK.getKey(log.getBlock()).toString(), Family.PALM, stage, rng, true);
        } else {
            var shapes = forest.settings.watershed() && forest.settings.headwaters.mosaic()
                ? Family.PALM.fitting(stage, false) : Family.PALM.candidates(TARGET_HEIGHT[stage], false);
            if (shapes.isEmpty()) return;
            shape = shapes.get(rng.nextInt(shapes.size()));
        }
        if (shape.radius > TreePlacementEngine.crownLimit(stage) || shape.voxels.length + 2 > forest.remaining
                || !forest.safeArea(pos, shape.radius)) return;
        var details = new TreeDetails(forest, site.seed(), log, 0, true);
        if (shape.place(forest.level, pos, Mirror.NONE, Rotation.values()[rng.nextInt(4)], log, leaves, true,
                below -> {}, write, write, details)) forest.remaining -= shape.voxels.length;
    }

    static boolean canShedWood(BlockState block) {
        String id = BuiltInRegistries.BLOCK.getKey(block.getBlock()).toString();
        return Palettes.DEADWOOD.contains(id);
    }

    static boolean plantGrove(WorldGenRegion level, BlockPos pos, int stage, boolean birch, RandomSource random) {
        BlockState log = (birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG).defaultBlockState();
        BlockState leaves = (birch ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES).defaultBlockState();
        if (!supports(log, leaves)) return false;
        return plantStand(level, pos, stage, log, leaves, random);
    }

    static boolean plantStand(WorldGenRegion level, BlockPos pos, int stage, BlockState log, BlockState leaves, RandomSource random) {
        Family family = family(log, leaves);
        if (family == null || !supports(log, leaves)) return false;
        String id = BuiltInRegistries.BLOCK.getKey(log.getBlock()).toString();
        BiConsumer<BlockPos, BlockState> write = (p, state) -> level.setBlock(p, state, 2);
        return form(id, family, stage, random).place(level, pos, Mirror.NONE, Rotation.NONE,
            log, leaves, true, below -> level.setBlock(below, Blocks.DIRT.defaultBlockState(), 2), write, write);
    }

    static boolean placeVariants(Family family, int height, boolean maple, RandomSource random, WorldGenRegion level,
            BlockPos origin, Mirror mirror, Rotation rotation, BlockState log, BlockState leaves,
            boolean nativeTree, Consumer<BlockPos> soil, BiConsumer<BlockPos, BlockState> logs,
            BiConsumer<BlockPos, BlockState> foliage) {
        Mirror facing = nativeTree ? Mirror.values()[random.nextInt(Mirror.values().length)] : mirror;
        Rotation turning = nativeTree ? Rotation.values()[random.nextInt(Rotation.values().length)] : rotation;
        String wood = BuiltInRegistries.BLOCK.getKey(log.getBlock()).toString();
        boolean specialist = TreeForms.Habit.of(wood, family) != TreeForms.Habit.NORMAL;
        if (specialist || random.nextInt(100) < (maple ? 35 : 85)) {
            int stage = TreeForms.stage(height, random.nextInt(100));
            if (form(wood, family, stage, random).place(level, origin, facing, turning, log, leaves,
                    nativeTree, soil, logs, foliage)) {
                return true;
            }
            // A blocked canopy can give way to a smaller tree. Never cut a crown to fit.
            if (stage >= 3 && form(wood, family, 1 + random.nextInt(2), random).place(level, origin, facing,
                    turning, log, leaves, nativeTree, soil, logs, foliage)) {
                return true;
            }
        }
        // A blocked bamboo stand must never fall through to the catalogue's round oaks.
        if (specialist) return false;
        List<TreeGeometry> candidates = family.candidates(height, maple);
        if (candidates.isEmpty()) {
            return false;
        }
        int first = maple ? random.nextInt(candidates.size()) : choose(candidates, random, -1);
        if (candidates.get(first).place(level, origin, facing, turning, log, leaves, nativeTree, soil, logs, foliage)) {
            return true;
        }
        if (maple || candidates.size() < 2) {
            return false;
        }
        int second = choose(candidates, random, first);
        return candidates.get(second).place(level, origin, facing, turning, log, leaves, nativeTree, soil, logs, foliage);
    }

    private static void addWood(BlockState[] states, int start, BlockState wood, Mirror mirror, Rotation rotation) {
        if (wood != null && wood.hasProperty(BlockStateProperties.AXIS)) {
            Direction.Axis[] axes = Direction.Axis.values();
            for (int axis = 0; axis < axes.length; axis++) {
                states[start + axis] = wood.setValue(BlockStateProperties.AXIS, axes[axis]).mirror(mirror).rotate(rotation);
            }
        }
    }

    private static int x(int voxel) { return (voxel & 31) - 15; }
    private static int z(int voxel) { return ((voxel >>> 5) & 31) - 15; }
    private static int y(int voxel) { return (voxel >>> 10) & 63; }
    private static int state(int voxel) { return voxel >>> 16; }

    enum Family {
        BAOBAB, BLOSSOM, CONIFER, PALM, REDWOOD, ROUND, SAVANNA, SLENDER, TROPICAL, WIDE, WILLOW;

        private static final Map<Family, List<List<TreeGeometry>>> SHAPES = new ConcurrentHashMap<>();

        private List<TreeGeometry> candidates(int desiredHeight, boolean maple) {
            if (desiredHeight < 0 || desiredHeight > MAX_HEIGHT) {
                return List.of();
            }
            List<List<TreeGeometry>> byHeight = maple ? CleanMaple.SHAPES : SHAPES.computeIfAbsent(this,
                family -> read(family.name().toLowerCase(Locale.ROOT) + "-natural.bin.gz"));
            if (byHeight.isEmpty()) {
                return List.of();
            }
            return byHeight.get(desiredHeight);
        }

        List<TreeGeometry> fitting(int band, boolean maple) {
            var byHeight = maple ? CleanMaple.SHAPES : SHAPES.computeIfAbsent(this,
                family -> read(family.name().toLowerCase(Locale.ROOT) + "-natural.bin.gz"));
            return byHeight.isEmpty() ? List.of() : byHeight.get(MAX_HEIGHT + 1 + band);
        }

        // Keep every existing valid stage. Where tolerance excludes a whole shape,
        // use only the smallest stage that can contain the complete footprint.
        private static int bands(TreeGeometry shape) {
            int preferred = 0;
            int first = 0;
            for (int i = 0; i < TARGET_HEIGHT.length; i++) {
                if (shape.height + 1 > MAX_STAGE_HEIGHT[i] || shape.radius > TreePlacementEngine.crownLimit(i))
                    continue;
                if (first == 0) first = 1 << i;
                int target = TARGET_HEIGHT[i];
                if (Math.abs(shape.height - target) <= tolerance(target)) preferred |= 1 << i;
            }
            return preferred != 0 ? preferred : first;
        }

        private static int tolerance(int height) {
            return height <= 10 ? 2 : height <= 18 ? 3 : 5;
        }

        private static List<List<TreeGeometry>> read(String file) {
            try (InputStream resource = open(file);
                 DataInputStream data = new DataInputStream(new GZIPInputStream(resource))) {
                if (data.readInt() != FORMAT || data.readUnsignedByte() != 1) {
                    throw new IOException("Unrecognized tree geometry format");
                }
                int count = data.readUnsignedShort();
                if (count < 1 || count > 200) {
                    throw new IOException("Invalid tree variant count");
                }
                List<TreeGeometry> shapes = new ArrayList<>(count);
                for (int index = 0; index < count; index++) {
                    shapes.add(readShape(data));
                }
                if (data.read() != -1) {
                    throw new IOException("Trailing tree geometry data");
                }
                List<List<TreeGeometry>> byHeight = new ArrayList<>(MAX_HEIGHT + 1);
                for (int height = 0; height <= MAX_HEIGHT; height++) {
                    int target = height;
                    int tolerance = tolerance(height);
                    byHeight.add(shapes.stream().filter(shape -> Math.abs(shape.height - target) <= tolerance).toList());
                }
                // The legacy [0, MAX_HEIGHT] index keeps its order and membership.
                for (int band = 0; band < TARGET_HEIGHT.length; band++) {
                    int bit = 1 << band;
                    byHeight.add(shapes.stream().filter(shape -> (bands(shape) & bit) != 0).toList());
                }
                return List.copyOf(byHeight);
            } catch (IOException e) {
                RTFCommon.LOGGER.warn("Could not load enhanced tree geometry {}", file, e);
                return List.of();
            }
        }

        private static TreeGeometry readShape(DataInputStream data) throws IOException {
            int size = data.readUnsignedShort();
            if (size < 2 || size > 16000) {
                throw new IOException("Invalid tree block count");
            }
            int[] voxels = new int[size];
            int height = 0;
            int radius = 0;
            boolean anchored = false;
            boolean hasLeaves = false;
            for (int index = 0; index < size; index++) {
                int voxel = (data.readUnsignedByte() << 16) | data.readUnsignedShort();
                if (state(voxel) >= STATE_COUNT || y(voxel) > MAX_HEIGHT || Math.abs(x(voxel)) > 15 || Math.abs(z(voxel)) > 15) {
                    throw new IOException("Invalid tree voxel");
                }
                voxels[index] = voxel;
                height = Math.max(height, y(voxel));
                radius = Math.max(radius, Math.max(Math.abs(x(voxel)), Math.abs(z(voxel))));
                anchored |= x(voxel) == 0 && y(voxel) == 0 && z(voxel) == 0 && state(voxel) < FIRST_LEAF;
                hasLeaves |= isLeaf(state(voxel));
            }
            if (!anchored || !hasLeaves) {
                throw new IOException("Tree variant is missing its trunk anchor or canopy");
            }
            return new TreeGeometry(voxels, height, radius, exposedEnds(voxels, radius));
        }
    }

    private static InputStream open(String file) throws IOException {
        InputStream stream = TreeGeometry.class.getResourceAsStream(RESOURCE_ROOT + file);
        if (stream == null) {
            throw new IOException("Missing bundled data " + file);
        }
        return stream;
    }

    private static class CleanMaple {
        private static final List<List<TreeGeometry>> SHAPES = Family.read("round.bin.gz");
    }

    private record Palette(Family family, String wood, String stripped, String alternate) {
    }

    private static class Palettes {
        private static final Map<String, Palette> MATERIALS = load();
        private static final java.util.Set<String> DEADWOOD = deadwood();

        private static java.util.Set<String> deadwood() {
            java.util.Set<String> names = new java.util.HashSet<>();
            MATERIALS.forEach((key, palette) -> {
                String id = key.substring(0, key.indexOf('\t'));
                TreeForms.Habit habit = TreeForms.Habit.of(id, palette.family());
                if (habit != TreeForms.Habit.CANES && habit != TreeForms.Habit.FRONDS) {
                    names.add(id);
                    if (!palette.wood().equals("-")) names.add(palette.wood());
                }
            });
            return java.util.Set.copyOf(names);
        }

        private static Map<String, Palette> load() {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(open("palettes.tsv"), StandardCharsets.UTF_8))) {
                Map<String, Palette> palettes = new LinkedHashMap<>();
                for (String line; (line = reader.readLine()) != null; ) {
                    String[] columns = line.split("\t", -1);
                    if (columns.length != 6) {
                        throw new IOException("Invalid tree material row");
                    }
                    String key = columns[0] + "\t" + columns[1];
                    Family family = Family.valueOf(columns[2].toUpperCase(Locale.ROOT));
                    if (palettes.putIfAbsent(key, new Palette(family, columns[3], columns[4], columns[5])) != null) {
                        throw new IOException("Duplicate tree material pair " + key);
                    }
                }
                return Map.copyOf(palettes);
            } catch (IOException | IllegalArgumentException e) {
                RTFCommon.LOGGER.warn("Could not load enhanced tree material profiles", e);
                return Map.of();
            }
        }
    }
}
