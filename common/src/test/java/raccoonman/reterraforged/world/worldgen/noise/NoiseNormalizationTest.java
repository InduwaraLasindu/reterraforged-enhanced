package raccoonman.reterraforged.world.worldgen.noise;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class NoiseNormalizationTest {
	@Test
	void constantDoubleRangeUsesTheSameEndpointsAsFloatNormalization() {
		assertEquals(-2.0D, NoiseUtil.map(0.0D, -2.0D, 7.0D, 1.0D, 1.0D));
		assertEquals(7.0D, NoiseUtil.map(1.0D, -2.0D, 7.0D, 1.0D, 1.0D));
		assertEquals(7.0D, NoiseUtil.map(2.0D, -2.0D, 7.0D, 1.0D, 1.0D));
		assertEquals(5.0D, NoiseUtil.map(2.0D, 0.0D, 10.0D, 1.0D, 3.0D));
	}
}
