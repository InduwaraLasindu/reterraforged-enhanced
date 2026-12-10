package raccoonman.reterraforged.mixin;

import java.util.List;
import java.util.Set;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;



import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import raccoonman.reterraforged.world.worldgen.surface.rule.StrataLast;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.NoiseColumn;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.WorldLookup;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SpawnTargetPoint;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.biome.spawn.SpawnFinderFix;
import raccoonman.reterraforged.world.worldgen.feature.ErodeFeature;

@Mixin(NoiseBasedChunkGenerator.class)
class MixinNoiseBasedChunkGenerator {

	@WrapMethod(method = "getBaseColumn")
	private NoiseColumn sampleBaseColumn(int x, int z, LevelHeightAccessor heightAccessor, RandomState randomState, Operation<NoiseColumn> original) {
		WorldLookup.beginBaseColumn();
		try {
			return original.call(x, z, heightAccessor, randomState);
		} finally {
			WorldLookup.endBaseColumn();
		}
	}

	@Shadow
	@Final
	private Holder<NoiseGeneratorSettings> settings;

	// the world spawn is searched around the preset's spawn search center (vanilla: around 0, 0)
	@Inject(at = @At("HEAD"), method = "getOrigin", cancellable = true)
	private void getOrigin(RandomState randomState, CallbackInfoReturnable<ChunkPos> callback) {
		List<SpawnTargetPoint> spawnTarget = this.settings.value().spawnTarget();
		if((Object) randomState instanceof RTFRandomState rtfRandomState && !spawnTarget.isEmpty()) {
			BlockPos center = rtfRandomState.spawnSearchCenter();
			if(center != null) {
				SamplerContext samplerContext = SamplerContext.builder().enableCaches().build();
				callback.setReturnValue(ChunkPos.containing(new SpawnFinderFix(spawnTarget, randomState.samplersWithContext(samplerContext), center, rtfRandomState.spawnWater()).result.location()));
			}
		}
	}

	@ModifyArg(method = "buildTerrain", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/world/level/levelgen/ChunkTerrainBuilder;<init>(Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/levelgen/densityfunction/DensitySamplerSet;Lnet/minecraft/world/level/levelgen/densityfunction/DensityVolume;Lnet/minecraft/world/level/levelgen/material/rule/MaterialRule;Lnet/minecraft/world/level/biome/BiomeResolver;Ljava/util/Set;)V"), index = 3)
	private MaterialRule moveStrataAfterModRules(MaterialRule rule) {
		return StrataLast.apply(rule);
	}

	// 26.4 places material and carver output during the same terrain pass.
	@Inject(at = @At("RETURN"), method =
		"buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;Lnet/minecraft/world/level/levelgen/NoiseSettings;)Lnet/minecraft/world/level/chunk/ChunkAccess;")
	private void reterraforged$erode(ChunkAccess chunk, Blender blender, RandomState randomState, StructureManager structures, WorldGenRegion region, Set<Holder<Biome>> biomes, NoiseSettings settings, CallbackInfoReturnable<ChunkAccess> callback) {
		GeneratorContext generatorContext;
		Preset preset;
		if(!((Object) randomState instanceof RTFRandomState rtfRandomState) || (generatorContext = rtfRandomState.generatorContext()) == null || (preset = rtfRandomState.preset()) == null) {
			return;
		}
		// the preset's erosion decorator (no registry access here: the same settings PresetConfiguredFeatures registers)
		if(!preset.miscellaneous().erosionDecorator) {
			return;
		}
		ErodeFeature.erodeChunk(ErodeFeature.Config.of(preset), generatorContext, (NoiseBasedChunkGenerator) (Object) this, chunk, chunk::getBiome, null);
		chunk.setInhabitedTime(Math.max(chunk.getInhabitedTime(), ErodeFeature.ERODED));
	}
}
