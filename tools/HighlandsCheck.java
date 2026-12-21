package raccoonman.reterraforged.world.worldgen.wildlands;

/** Exercises the actual material sampler and the regional part of the height function. */
public final class HighlandsCheck {
    public static void main(String[] args) {
        int left = 0, right = 0;
        long seed = 20261013L;
        for (int x = -96; x < 96; x++) for (int z = -512; z < 512; z++) {
            int i = Scatter.site(seed, x, z, true);
            int j = Scatter.site(seed, x, z, false);
            int u = i - 2 * (x >> 4), v = j - 2 * (z >> 4);
            if (u < -2 || u > 4 || v < -2 || v > 4) throw new AssertionError("outside halo");
            // Synthetic straight boundary halfway between samples at x=-8 and x=0.
            if (x < -4 && i >= 0) left++;
            if (x >= -4 && i < 0) right++;
            if (Math.abs(x + 4) > 24 && (x < -4) != (i < 0)) throw new AssertionError("bleed");
        }
        if (left < 400 || right < 400) throw new AssertionError("one-sided transition");
        System.out.printf("Boundary crossings in both directions %d / %d%n", left, right);
        double worst = 0;
        for (int n = 1; n <= 10; n++) {
            int head = EpicScale.of(n).top() - 62;
            for (int z = -6500; z < 6500; z += 457) {
                double last = 0;
                for (int x = -7200; x < 7200; x += 10) {
                    // Even if the local source contains a sheer step, the high relief
                    // must be carried by the broad field rather than that step.
                    double raw = (x & 32) == 0 ? 30 : 700;
                    double y = Relief.shape(seed, x, z, n, head, raw, 43, 0, 0, 0, 1, 0.83, 0);
                    if (x > -7200) worst = Math.max(worst, Math.abs(y - last));
                    last = y;
                }
            }
        }
        System.out.printf("Regional terrain, greatest sampled rise over ten blocks %.2f%n", worst);
        if (!Double.isFinite(worst) || worst > 70) throw new AssertionError("regional wall");
    }
}
