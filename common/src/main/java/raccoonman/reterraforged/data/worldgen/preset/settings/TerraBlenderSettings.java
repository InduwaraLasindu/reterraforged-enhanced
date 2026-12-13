package raccoonman.reterraforged.data.worldgen.preset.settings;

import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;

/** Relative weights for TerraBlender's registered Overworld regions in this preset. */
public record TerraBlenderSettings(int moddedRegionWeightPercent, Map<Identifier, Integer> regionWeightPercent) {
	public static final int DEFAULT_WEIGHT_PERCENT = 100;
	public static final int MAX_WEIGHT_PERCENT = 400;
	public static final TerraBlenderSettings DEFAULT = new TerraBlenderSettings(DEFAULT_WEIGHT_PERCENT, Map.of());
	private static final Codec<Integer> WEIGHT = Codec.intRange(0, MAX_WEIGHT_PERCENT);
	public static final Codec<TerraBlenderSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		WEIGHT.optionalFieldOf("moddedRegionWeightPercent", DEFAULT_WEIGHT_PERCENT).forGetter(TerraBlenderSettings::moddedRegionWeightPercent),
		Codec.unboundedMap(Identifier.CODEC, WEIGHT).optionalFieldOf("regionWeightPercent", Map.of()).forGetter(TerraBlenderSettings::regionWeightPercent)
	).apply(instance, TerraBlenderSettings::new));

	public TerraBlenderSettings {
		regionWeightPercent = Map.copyOf(regionWeightPercent);
	}

	public int weightPercent(Identifier region) {
		return this.regionWeightPercent.getOrDefault(region, this.moddedRegionWeightPercent);
	}
}
