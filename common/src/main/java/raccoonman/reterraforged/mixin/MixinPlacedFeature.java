package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import raccoonman.reterraforged.world.worldgen.feature.template.EnhancedTrees;

@Mixin(PlacedFeature.class)
abstract class MixinPlacedFeature {
    @WrapMethod(method = "placeWithBiomeCheck")
    private boolean reterraforged$enhancedTrees(WorldGenLevel level, ChunkGenerator generator, RandomSource random,
            BlockPos origin, Operation<Boolean> original) {
        WorldGenRegion previous = EnhancedTrees.enter(level);
        try {
            return original.call(level, generator, random, origin);
        } finally {
            EnhancedTrees.exit(previous);
        }
    }
}
