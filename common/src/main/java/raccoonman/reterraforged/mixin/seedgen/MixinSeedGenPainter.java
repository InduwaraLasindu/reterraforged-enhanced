package raccoonman.reterraforged.mixin.seedgen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.FeaturePlacer;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

// SeedGen 0.9.1 uses the nested-feature entry point for top-level placements in its
// in-memory chunks. A BiomeFilter needs the top feature to check the local biome.
@Pseudo
@Mixin(targets = "mobius.seedrenderer.dh.TreeGrower", remap = false)
abstract class MixinSeedGenPainter {
	@WrapOperation(method = "paint", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/placement/PlacedFeature;place(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z"))
	private static boolean reterraforged$paintWithBiome(PlacedFeature feature, WorldGenLevel level,
			ChunkGenerator generator, RandomSource random, BlockPos pos, Operation<Boolean> original) {
		for (var modifier : feature.placement()) {
			if (modifier instanceof BiomeFilter) {
				return new FeaturePlacer(level, generator).placeWithBiomeCheck(feature, random, pos);
			}
		}
		return original.call(feature, level, generator, random, pos);
	}
}
