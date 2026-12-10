package raccoonman.reterraforged.mixin;

import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SpawnTargetPoint;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.WorldSettings;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import raccoonman.reterraforged.world.worldgen.cell.biome.spawn.SpawnFinderFix;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.WorldLookup;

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

	@WrapOperation(method = "createNoiseChunk", at = @At(value = "NEW", target = "net/minecraft/world/level/levelgen/NoiseChunk"))
	private NoiseChunk applyPresetFluidPicker(RandomState randomState, DensityVolume volume, ContextMap samplerFields,
			DensityFunction density, @Nullable Aquifer.Config aquifer, Aquifer.FluidPicker fluidPicker,
			Operation<NoiseChunk> original) {
		RTFRandomState state = (RTFRandomState) (Object) randomState;
		Preset preset = state.preset();
		if (preset != null && state.generatorContext() != null) {
			WorldSettings.Properties properties = preset.world().properties;
			NoiseGeneratorSettings noise = this.settings.value();
			if (noise.seaLevel() == properties.seaLevel
					&& noise.noiseSettings().minY() == -properties.worldDepth
					&& noise.noiseSettings().height() == properties.worldDepth + properties.worldHeight) {
				int fluidBoundary = Math.min(properties.lavaLevel, properties.seaLevel);
				Aquifer.FluidStatus lava = new Aquifer.FluidStatus(properties.lavaLevel, Blocks.LAVA.defaultBlockState());
				Aquifer.FluidStatus water = new Aquifer.FluidStatus(properties.seaLevel, noise.defaultFluid());
				fluidPicker = (x, y, z) -> y < fluidBoundary ? lava : water;
			}
		}
		return original.call(randomState, volume, samplerFields, density, aquifer, fluidPicker);
	}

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
}
