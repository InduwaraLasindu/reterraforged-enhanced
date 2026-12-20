package raccoonman.reterraforged.world.worldgen.feature.template;

import java.util.SplittableRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Small additions to an already grounded specimen. Never remove a supporting log from a crown. */
record TreeDetails(ForestDecoration forest, long seed, BlockState trunk, int slim, boolean beach) {
    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private Block matching(String suffix) {
        var id = BuiltInRegistries.BLOCK.getKey(trunk.getBlock());
        String name = id.getPath();
        if (!name.endsWith("_log")) return Blocks.AIR;
        return BuiltInRegistries.BLOCK.getOptional(id.withPath(name.substring(0, name.length() - 4) + suffix))
            .orElse(Blocks.AIR);
    }

    BlockState stem(BlockState original) {
        Block fence = matching("_fence");
        return fence instanceof FenceBlock ? fence.defaultBlockState() : original;
    }

    private boolean room(BlockPos p) {
        var world = forest.level;
        return forest.remaining > 0 && !world.isOutsideBuildHeight(p) && world.ensureCanWrite(p)
            && world.getBlockState(p).isAir();
    }

    private boolean add(BlockPos pos, BlockState state) {
        if (!room(pos) || !state.canSurvive(forest.level, pos)) return false;
        if (!forest.level.setBlock(pos, state, 2)) return false;
        forest.remaining--;
        return true;
    }

    private static BlockState connect(BlockState state, Direction d) {
        return state.setValue(switch (d) {
            case NORTH -> BlockStateProperties.NORTH;
            case SOUTH -> BlockStateProperties.SOUTH;
            case WEST -> BlockStateProperties.WEST;
            case EAST -> BlockStateProperties.EAST;
            default -> throw new IllegalArgumentException("Horizontal branch required");
        }, true);
    }

    void finish(BlockPos[] shape, BlockPos base, int height) {
        if (!forest.settings.forestObjects || height < 3) return;
        var world = forest.level;
        var rng = new SplittableRandom(seed ^ 0x4D4F53534CL);
        Direction side = SIDES[rng.nextInt(4)];
        if (beach) {
            // Vanilla has no coconuts. Cocoa pods only survive on jungle wood.
            if (!trunk.is(Blocks.JUNGLE_LOG)) return;
            int count = 0;
            for (BlockPos wood : shape) {
                if (wood.getY() < base.getY() + height - 4 || !world.getBlockState(wood).is(Blocks.JUNGLE_LOG)) continue;
                if (add(wood.relative(side), Blocks.COCOA.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, side.getOpposite()))) count++;
                if (count == 2) return;
                side = side.getClockWise();
            }
            return;
        }

        double roll = rng.nextDouble();
        if (roll > 0.34) return;
        if (roll < 0.15) {
            BlockPos ground = base.relative(side);
            if (BlockUtils.isSoil(world, ground.below())) add(ground, Blocks.MOSS_CARPET.defaultBlockState());
            return;
        }
        boolean gate = roll < 0.18;
        int start = rng.nextInt(shape.length);
        for (int i = 0; i < Math.min(40, shape.length); i++) {
            BlockPos from = shape[(start + i) % shape.length];
            if (from.getY() < base.getY() + 3) continue;
            BlockState on = world.getBlockState(from);
            if (roll > 0.26) {
                if (on.is(BlockTags.LEAVES) && add(from.above(), Blocks.MOSS_CARPET.defaultBlockState())) return;
                if (on.is(BlockTags.LOGS) && add(from.below(), Blocks.HANGING_ROOTS.defaultBlockState())) return;
                continue;
            }
            if (!on.is(BlockTags.LOGS)) continue;
            Block fence = matching("_fence");
            if (!(fence instanceof FenceBlock)) return;
            BlockPos tip = from.relative(side);
            if (!forest.safeArea(tip, 0) || !room(tip)) continue;
            var twig = connect(fence.defaultBlockState(), side.getOpposite());
            BlockPos end = tip.relative(side);
            if (gate && forest.remaining >= 2 && matching("_fence_gate") instanceof FenceGateBlock joint
                    && forest.safeArea(end, 0) && room(end)) {
                var branch = joint.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, side.getClockWise());
                if (add(tip, connect(twig, side))) add(end, branch);
            } else {
                add(tip, twig);
            }
            return;
        }
    }
}
