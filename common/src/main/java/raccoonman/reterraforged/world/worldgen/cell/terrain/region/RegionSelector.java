package raccoonman.reterraforged.world.worldgen.cell.terrain.region;

import java.util.Arrays;
import java.util.List;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.CellPopulator;
import raccoonman.reterraforged.world.worldgen.cell.terrain.populator.WeightedPopulator;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;

public class RegionSelector implements CellPopulator {
	private final int maxIndex;
	private final CellPopulator[] nodes;
	private final int[] ends;
	private final int activeNodes;
	private final byte[] direct;

	public RegionSelector(List<CellPopulator> populators) {
		if (populators.isEmpty()) {
			throw new IllegalArgumentException("A terrain region needs at least one populator");
		}

		float smallest = Float.POSITIVE_INFINITY;
		for (CellPopulator populator : populators) {
			float weight = weight(populator);
			if (!Float.isFinite(weight) || weight < 0.0F) {
				throw new IllegalArgumentException("Terrain region weights must be finite and nonnegative");
			}
			if (weight > 0.0F) {
				smallest = Math.min(smallest, weight);
			}
		}

		this.nodes = new CellPopulator[populators.size()];
		this.ends = new int[this.nodes.length];
		long total = 0;
		int active = 0;
		for (CellPopulator populator : populators) {
			// Keep the float ratio and rounding of the original expanded table. All-zero tables used
			// one slot per populator, while zero weights in mixed tables had no slots.
			int slots = smallest == Float.POSITIVE_INFINITY ? 1 : Math.round(weight(populator) / smallest);
			if (slots == 0) {
				continue;
			}
			total += slots;
			if (total > Integer.MAX_VALUE) {
				throw new IllegalArgumentException("Terrain region weight ratios exceed the supported legacy range");
			}
			this.nodes[active] = populator;
			this.ends[active++] = (int) total;
		}
		this.activeNodes = active;
		this.maxIndex = (int) total - 1;
		// Keep the common small tables on the direct lookup path. The byte index table is
		// limited to 16 bytes per active node and at most 4 KiB, regardless of weight ratios.
		if (active <= 256 && total <= 16L * active) {
			this.direct = new byte[(int) total];
			int start = 0;
			for (int i = 0; i < active; i++) {
				Arrays.fill(this.direct, start, this.ends[i], (byte) i);
				start = this.ends[i];
			}
		} else {
			this.direct = null;
		}
	}

	@Override
	public void apply(Cell cell, float x, float y) {
		this.get(cell.terrainRegionId).apply(cell, x, y);
	}

	public CellPopulator get(float identity) {
		if (!(identity >= 0.0F && identity <= 1.0F)) {
			throw new IllegalArgumentException("Terrain region identity must be in [0, 1]");
		}
		// Large maxima can round up when converted to float, including at identity 1.
		int index = NoiseUtil.round(identity * this.maxIndex);
		if (this.direct != null) {
			return this.nodes[Byte.toUnsignedInt(this.direct[index])];
		}
		index = Math.min(this.maxIndex, index);
		int match = Arrays.binarySearch(this.ends, 0, this.activeNodes, index + 1);
		return this.nodes[match >= 0 ? match : -match - 1];
	}

	private static float weight(CellPopulator populator) {
		return populator instanceof WeightedPopulator weighted ? weighted.weight() : 1.0F;
	}
}
