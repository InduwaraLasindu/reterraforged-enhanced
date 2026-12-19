package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.placement.FeaturePlacer;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import raccoonman.reterraforged.world.worldgen.feature.template.EnhancedTrees;

@Mixin(FeaturePlacer.class)
abstract class MixinFeaturePlacer {
    @Shadow @Final private WorldGenLevel level;

    @WrapMethod(method = "placeWithBiomeCheck")
    private boolean reterraforged$enhancedTrees(PlacedFeature feature, RandomSource random,
            BlockPos origin, Operation<Boolean> original) {
        WorldGenRegion previous = EnhancedTrees.enter(this.level);
        try {
            return original.call(feature, random, origin);
        } finally {
            EnhancedTrees.exit(previous);
        }
    }
}
