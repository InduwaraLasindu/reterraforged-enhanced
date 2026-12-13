package raccoonman.reterraforged.mixin;

import java.util.function.BiConsumer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import raccoonman.reterraforged.world.worldgen.feature.template.EnhancedTrees;

@Mixin(TreeFeature.class)
abstract class MixinTreeFeature {
    // Keep the native height and clearance checks, plus the outer decorator and leaf-update pass.
    @Inject(method = "doPlace", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/levelgen/feature/trunkplacers/TrunkPlacer;placeTrunk"
        + "(Lnet/minecraft/world/level/WorldGenLevel;Ljava/util/function/BiConsumer;Lnet/minecraft/util/RandomSource;"
        + "ILnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/feature/TreeFeature;)Ljava/util/List;"),
        cancellable = true)
    private void reterraforged$treeGeometry(WorldGenLevel level, RandomSource random, BlockPos origin,
            BiConsumer<BlockPos, BlockState> roots, BiConsumer<BlockPos, BlockState> logs,
            FoliagePlacer.FoliageSetter leaves, CallbackInfoReturnable<Boolean> callback,
            @Local(index = 15) int freeHeight) {
        if (EnhancedTrees.active(level) && EnhancedTrees.placeNative(level, origin, freeHeight, (TreeFeature) (Object) this, logs, leaves::set)) {
            callback.setReturnValue(true);
        }
    }
}
