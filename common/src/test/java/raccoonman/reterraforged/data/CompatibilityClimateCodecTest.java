package raccoonman.reterraforged.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.minecraft.resources.Identifier;
import raccoonman.reterraforged.data.worldgen.preset.settings.ClimateSettings;
import raccoonman.reterraforged.data.worldgen.preset.settings.ClimateSettings.BiomeNoise;
import raccoonman.reterraforged.data.worldgen.preset.settings.ClimateSettings.BiomeShape;
import raccoonman.reterraforged.data.worldgen.preset.settings.ClimateSettings.RangeValue;
import raccoonman.reterraforged.data.worldgen.preset.settings.TerraBlenderSettings;

class CompatibilityClimateCodecTest {
	private static final Identifier REGION = Identifier.fromNamespaceAndPath("example", "coast");
	private static final Identifier TARGET = Identifier.fromNamespaceAndPath("minecraft", "has_structure/village_plains");
	private static final Identifier SOURCE = Identifier.fromNamespaceAndPath("c", "is_plains");

	@Test
	void existingPresetsKeepTheirOriginalClimate() {
		JsonObject encoded = encode(climate());
		assertFalse(encoded.has("biomeTagImports"));
		assertFalse(encoded.has("terraBlender"));
		ClimateSettings loaded = ClimateSettings.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
		assertEquals(Map.of(), loaded.biomeTagImports);
		assertEquals(100, loaded.terraBlender.weightPercent(REGION));
	}

	@Test
	void biomeTagImportsAndRegionOverridesSurvivePresetCopyAndEncoding() {
		ClimateSettings climate = climate();
		climate.biomeTagImports = Map.of(TARGET, List.of(SOURCE));
		climate.terraBlender = new TerraBlenderSettings(100, Map.of(REGION, 0));

		ClimateSettings copy = climate.copy();
		copy.setTerraBlenderRegionWeightPercent(175);
		ClimateSettings result = ClimateSettings.CODEC.parse(JsonOps.INSTANCE, encode(copy)).getOrThrow();
		assertEquals(Map.of(TARGET, List.of(SOURCE)), result.biomeTagImports);
		assertEquals(0, result.terraBlender.weightPercent(REGION));
		assertEquals(175, result.terraBlender.moddedRegionWeightPercent());
		assertEquals(100, climate.terraBlender.moddedRegionWeightPercent());
	}

	@Test
	void tagImportsRejectInvalidPaths() {
		JsonObject encoded = encode(climate());
		JsonObject imports = new JsonObject();
		var sources = new JsonArray();
		sources.add("c:is_plains");
		imports.add("minecraft:../outside", sources);
		encoded.add("biomeTagImports", imports);
		assertTrue(ClimateSettings.CODEC.parse(JsonOps.INSTANCE, encoded).error().isPresent());
	}

    @Test
    void tagImportsRejectIndirectCyclesOnReadAndWrite() {
        ClimateSettings climate = climate();
        climate.biomeTagImports = Map.of(TARGET, List.of(SOURCE), SOURCE, List.of(REGION), REGION, List.of(TARGET));
        assertTrue(ClimateSettings.CODEC.encodeStart(JsonOps.INSTANCE, climate).error().isPresent());

        JsonObject imports = new JsonObject();
        climate.biomeTagImports.forEach((target, sources) -> {
            JsonArray tags = new JsonArray();
            sources.forEach(source -> tags.add(source.toString()));
            imports.add(target.toString(), tags);
        });
        JsonObject encoded = encode(climate());
        encoded.add("biomeTagImports", imports);
        String error = ClimateSettings.CODEC.parse(JsonOps.INSTANCE, encoded).error().orElseThrow().message();
        assertTrue(error.contains("Circular references in biomeTagImports"));
    }

    @Test
    void tagImportsAllowChainsAndSharedOptionalSources() {
        ClimateSettings climate = climate();
        climate.biomeTagImports = Map.of(TARGET, List.of(SOURCE, REGION, REGION), SOURCE, List.of(REGION, SOURCE));
        ClimateSettings decoded = ClimateSettings.CODEC.parse(JsonOps.INSTANCE, encode(climate)).getOrThrow();
        assertEquals(climate.biomeTagImports, decoded.biomeTagImports);
    }

	private static JsonObject encode(ClimateSettings climate) {
		return ClimateSettings.CODEC.encodeStart(JsonOps.INSTANCE, climate).getOrThrow().getAsJsonObject();
	}

	private static ClimateSettings climate() {
		return new ClimateSettings(new RangeValue(0, 6, 2, 0, 1, 0), new RangeValue(0, 6, 1, 0, 1, 0),
			new BiomeShape(225, 8, 150, 80), new BiomeNoise(BiomeNoise.EdgeType.SIMPLEX, 24, 2, 0.5F, 2.65F, 14));
	}
}
