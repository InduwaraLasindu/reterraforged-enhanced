package raccoonman.reterraforged.mixin;

import java.util.function.BiConsumer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import raccoonman.reterraforged.world.worldgen.feature.template.EnhancedTrees;
import raccoonman.reterraforged.world.worldgen.feature.template.EnhancedTrees.Placement;

@Mixin(TreeFeature.class)
abstract class MixinTreeFeature {
    // Keep the native height and clearance checks, plus the outer decorator and leaf-update pass.
    @Inject(method = "doPlace", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/levelgen/feature/trunkplacers/TrunkPlacer;placeTrunk"
        + "(Lnet/minecraft/world/level/LevelSimulatedReader;Ljava/util/function/BiConsumer;Lnet/minecraft/util/RandomSource;"
        + "ILnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/feature/configurations/TreeConfiguration;)Ljava/util/List;"),
        cancellable = true)
    private void reterraforged$treeGeometry(WorldGenLevel level, RandomSource random, BlockPos origin,
            BiConsumer<BlockPos, BlockState> roots, BiConsumer<BlockPos, BlockState> logs,
            FoliagePlacer.FoliageSetter leaves, TreeConfiguration config, CallbackInfoReturnable<Boolean> callback,
            @Local(index = 16) int freeHeight, @Share("bark") LocalBooleanRef bark) {
        if (EnhancedTrees.active(level)) {
            Placement placement = EnhancedTrees.placeNative(level, origin, freeHeight, config, logs, leaves::set);
            if (placement == Placement.REPLACED || placement == Placement.CLEARING) {
                callback.setReturnValue(placement == Placement.REPLACED);
            }
            bark.set(placement == Placement.BARK_FALLBACK);
        }
    }

    @ModifyArg(method = "doPlace", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/levelgen/feature/trunkplacers/TrunkPlacer;placeTrunk"
        + "(Lnet/minecraft/world/level/LevelSimulatedReader;Ljava/util/function/BiConsumer;Lnet/minecraft/util/RandomSource;"
        + "ILnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/feature/configurations/TreeConfiguration;)Ljava/util/List;"), index = 1)
    private BiConsumer<BlockPos, BlockState> reterraforged$barkFallback(BiConsumer<BlockPos, BlockState> logs,
            @Share("bark") LocalBooleanRef bark) {
        return bark.get() ? (pos, state) -> logs.accept(pos, EnhancedTrees.barkFallback(state)) : logs;
    }
}
