package raccoonman.reterraforged.world.worldgen.feature.template;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.zip.GZIPInputStream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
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
    private static final int STATE_COUNT = 9;

    private final int[] voxels;
    private final int height;
    private final int radius;

    private TreeGeometry(int[] voxels, int height, int radius) {
        this.voxels = voxels;
        this.height = height;
        this.radius = radius;
    }

    static Family family(BlockState log, BlockState leaves) {
        String key = BuiltInRegistries.BLOCK.getKey(log.getBlock()) + "\t" + BuiltInRegistries.BLOCK.getKey(leaves.getBlock());
        return Palettes.FAMILIES.get(key);
    }

    static boolean supports(BlockState log, BlockState leaves) {
        return log.is(BlockTags.LOGS) && log.hasProperty(BlockStateProperties.AXIS)
            && leaves.is(BlockTags.LEAVES) && leaves.hasProperty(BlockStateProperties.DISTANCE)
            && leaves.hasProperty(BlockStateProperties.PERSISTENT);
    }

    boolean place(WorldGenRegion level, BlockPos origin, Mirror mirror, Rotation rotation, BlockState log, BlockState leaves,
            int margin, boolean nativeTree, BiConsumer<BlockPos, BlockState> logSetter, BiConsumer<BlockPos, BlockState> leafSetter) {
        int reach = this.radius + margin;
        ChunkPos center = level.getCenter();
        if (((origin.getX() - reach) >> 4) < center.x() - 1 || ((origin.getX() + reach) >> 4) > center.x() + 1
                || ((origin.getZ() - reach) >> 4) < center.z() - 1 || ((origin.getZ() + reach) >> 4) > center.z() + 1
                || level.isOutsideBuildHeight(origin.below())
                || level.isOutsideBuildHeight(origin.above(this.height + margin))) {
            return false;
        }
        if (!level.ensureCanWrite(origin.below()) || !level.ensureCanWrite(origin.above(this.height))) {
            return false;
        }

        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
        BlockPos[] positions = new BlockPos[this.voxels.length];
        for (int index = 0; index < this.voxels.length; index++) {
            int voxel = this.voxels[index];
            int y = y(voxel);
            position.set(x(voxel), y, z(voxel));
            BlockPos target = FeatureTemplate.transform(position, mirror, rotation).offset(origin);
            BlockState current = level.getBlockState(target);
            boolean replaceable = nativeTree ? BlockUtils.canSaplingTreeReplace(level, target) : BlockUtils.canTreeReplace(level, target);
            if (!current.getFluidState().isEmpty() || !replaceable
                    || (y == 0 && state(voxel) < FIRST_LEAF && !BlockUtils.isSoil(level, target.below()))) {
                return false;
            }
            positions[index] = target;
        }

        BlockState[] states = new BlockState[STATE_COUNT];
        Direction.Axis[] axes = Direction.Axis.values();
        for (int axis = 0; axis < axes.length; axis++) {
            states[axis] = log.setValue(BlockStateProperties.AXIS, axes[axis]).mirror(mirror).rotate(rotation);
        }
        for (int index = FIRST_LEAF; index < states.length; index++) {
            states[index] = leaves.setValue(BlockStateProperties.DISTANCE, index - FIRST_LEAF + 1)
                .setValue(BlockStateProperties.PERSISTENT, false);
        }
        for (int index = 0; index < this.voxels.length; index++) {
            int state = state(this.voxels[index]);
            (state < FIRST_LEAF ? logSetter : leafSetter).accept(positions[index], states[state]);
        }
        return true;
    }

    private static int x(int voxel) { return (voxel & 31) - 15; }
    private static int z(int voxel) { return ((voxel >>> 5) & 31) - 15; }
    private static int y(int voxel) { return (voxel >>> 10) & 63; }
    private static int state(int voxel) { return voxel >>> 16; }

    enum Family {
        BAOBAB, BLOSSOM, CONIFER, PALM, REDWOOD, ROUND, SAVANNA, SLENDER, TROPICAL, WIDE, WILLOW;

        private static final Map<Family, List<List<TreeGeometry>>> SHAPES = new ConcurrentHashMap<>();

        TreeGeometry choose(int desiredHeight, RandomSource random) {
            if (desiredHeight < 0 || desiredHeight > MAX_HEIGHT) {
                return null;
            }
            List<List<TreeGeometry>> byHeight = SHAPES.computeIfAbsent(this, Family::read);
            if (byHeight.isEmpty()) {
                return null;
            }
            List<TreeGeometry> candidates = byHeight.get(desiredHeight);
            return candidates.isEmpty() ? null : candidates.get(random.nextInt(candidates.size()));
        }

        private static List<List<TreeGeometry>> read(Family family) {
            String file = family.name().toLowerCase(Locale.ROOT) + ".bin.gz";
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
                    int tolerance = height <= 10 ? 2 : height <= 18 ? 3 : 5;
                    byHeight.add(shapes.stream().filter(shape -> Math.abs(shape.height - target) <= tolerance).toList());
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
                hasLeaves |= state(voxel) >= FIRST_LEAF;
            }
            if (!anchored || !hasLeaves) {
                throw new IOException("Tree variant is missing its trunk anchor or canopy");
            }
            return new TreeGeometry(voxels, height, radius);
        }
    }

    private static InputStream open(String file) throws IOException {
        InputStream stream = TreeGeometry.class.getResourceAsStream(RESOURCE_ROOT + file);
        if (stream == null) {
            throw new IOException("Missing bundled data " + file);
        }
        return stream;
    }

    private static class Palettes {
        private static final Map<String, Family> FAMILIES = load();

        private static Map<String, Family> load() {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(open("palettes.tsv"), StandardCharsets.UTF_8))) {
                Map<String, Family> families = new LinkedHashMap<>();
                for (String line; (line = reader.readLine()) != null; ) {
                    String[] columns = line.split("\t");
                    if (columns.length != 3) {
                        throw new IOException("Invalid tree material row");
                    }
                    String key = columns[0] + "\t" + columns[1];
                    if (families.putIfAbsent(key, Family.valueOf(columns[2].toUpperCase(Locale.ROOT))) != null) {
                        throw new IOException("Duplicate tree material pair " + key);
                    }
                }
                return Map.copyOf(families);
            } catch (IOException | IllegalArgumentException e) {
                RTFCommon.LOGGER.warn("Could not load enhanced tree material profiles", e);
                return Map.of();
            }
        }
    }
}
