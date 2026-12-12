package raccoonman.reterraforged.world.worldgen.cell.terrain.region;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.CellPopulator;
import raccoonman.reterraforged.world.worldgen.cell.terrain.populator.WeightedPopulator;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;

class RegionSelectorTest {
	private record Weighted(float weight) implements CellPopulator, WeightedPopulator {
		@Override
		public void apply(Cell cell, float x, float z) {
		}
	}

	@Test
	void tinyWeightsDoNotAllocateAnExpandedTable() {
		Weighted small = new Weighted(1.0E-9F);
		Weighted large = new Weighted(1);
		RegionSelector selector = new RegionSelector(List.of(small, large));
		assertSame(small, selector.get(0));
		assertSame(large, selector.get(Math.nextDown(1.0F)));
		assertSame(large, selector.get(1));
	}

	@Test
	void selectionMatchesTheExpandedTable() {
		Random random = new Random(0x525446);
		for (int vector = 0; vector < 1000; vector++) {
			List<Weighted> weights = new ArrayList<>();
			int size = 1 + random.nextInt(14);
			for (int i = 0; i < size; i++) {
				weights.add(new Weighted(random.nextInt(11) * 0.1F));
			}
			float min = Float.POSITIVE_INFINITY;
			for (Weighted node : weights) {
				if (node.weight() > 0) {
					min = Math.min(min, node.weight());
				}
			}
			List<Weighted> legacy = new ArrayList<>();
			for (Weighted node : weights) {
				int copies = Float.isInfinite(min) ? 1 : Math.round(node.weight() / min);
				for (int i = 0; i < copies; i++) {
					legacy.add(node);
				}
			}
			RegionSelector selector = new RegionSelector(new ArrayList<>(weights));
			for (int i = 0; i <= 1000; i++) {
				float id = i / 1000.0F;
				assertSame(legacy.get(NoiseUtil.round(id * (legacy.size() - 1))), selector.get(id));
			}
		}
	}

	@Test
	void zeroAndUnweightedNodesKeepTheirLegacyMeaning() {
		Weighted zero = new Weighted(0.0F);
		Weighted secondZero = new Weighted(-0.0F);
		CellPopulator unweighted = (cell, x, z) -> {};
		RegionSelector zeroOnly = new RegionSelector(List.of(zero, secondZero));
		RegionSelector mixed = new RegionSelector(List.of(zero, unweighted, secondZero));
		assertSame(zero, zeroOnly.get(0));
		assertSame(secondZero, zeroOnly.get(1));
		assertSame(unweighted, mixed.get(0));
		assertSame(unweighted, mixed.get(1));
	}

	@Test
	void directIndicesAndCompactLookupAgreeAtTheByteBoundary() {
		List<CellPopulator> nodes = new ArrayList<>();
		for (int i = 0; i < 256; i++) {
			nodes.add(new Weighted(1));
		}
		RegionSelector first = new RegionSelector(nodes);
		assertSame(nodes.get(0), first.get(0));
		assertSame(nodes.get(128), first.get(0.5F));
		assertSame(nodes.get(255), first.get(1));
		nodes.add(new Weighted(1));
		RegionSelector second = new RegionSelector(nodes);
		assertSame(nodes.get(128), second.get(0.5F));
		assertSame(nodes.get(256), second.get(1));
	}

	@Test
	void rejectsInvalidWeightsAndIdentities() {
		assertThrows(IllegalArgumentException.class, () -> new RegionSelector(List.of()));
		for (float weight : new float[] {-1, Float.NaN, Float.POSITIVE_INFINITY}) {
			assertThrows(IllegalArgumentException.class, () -> new RegionSelector(List.of(new Weighted(weight))));
		}
		assertThrows(IllegalArgumentException.class,
			() -> new RegionSelector(List.of(new Weighted(Float.MIN_VALUE), new Weighted(1))));
		RegionSelector selector = new RegionSelector(List.of(new Weighted(1)));
		for (float id : new float[] {-0.01F, Float.NaN, Float.POSITIVE_INFINITY, Math.nextUp(1F)}) {
			assertThrows(IllegalArgumentException.class, () -> selector.get(id));
		}
	}
}
