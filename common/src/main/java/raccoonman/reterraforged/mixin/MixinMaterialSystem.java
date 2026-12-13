package raccoonman.reterraforged.mixin;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.spongepowered.asm.mixin.Implements;
import org.spongepowered.asm.mixin.Interface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.material.MaterialSystem;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.worldgen.surface.RTFSurfaceSystem;
import raccoonman.reterraforged.world.worldgen.surface.rule.StrataRule;

// 26.3: the surface system is MaterialSystem
@Mixin(MaterialSystem.class)
@Implements(@Interface(iface = RTFSurfaceSystem.class, prefix = RTFCommon.MOD_ID + "$RTFSurfaceSystem$"))
class MixinMaterialSystem {
	@Unique
	private static final Identifier GEOLOGY_RANDOM = RTFCommon.location("geology");
	@Unique
	private RandomState randomState;
	@Unique
	private Map<Identifier, List<List<StrataRule.Layer>>> strata;

	@Inject(
		at = @At("TAIL"),
		method = "<init>"
	)
    public void MaterialSystem(RandomState randomState, int seaLevel, DensityFunction preliminarySurfaceFunction, PositionalRandomFactory noiseRandom, CallbackInfo callback) {
    	this.randomState = randomState;
    	this.strata = new ConcurrentHashMap<>();
	}

	public List<List<StrataRule.Layer>> reterraforged$RTFSurfaceSystem$getOrCreateStrata(Identifier name, Function<RandomSource, List<List<StrataRule.Layer>>> strata) {
		var cached = this.strata.get(name);
		if (cached != null) {
			return cached;
		}
		// A worldgen worker can re-enter this cache while loading another mod's classes.
		PositionalRandomFactory factory = this.randomState.getOrCreateRandomFactory(GEOLOGY_RANDOM);
		var layers = strata.apply(factory.fromHashOf(name));
		var existing = this.strata.putIfAbsent(name, layers);
		return existing != null ? existing : layers;
	}
}
