import java.util.stream.IntStream;
import raccoonman.reterraforged.world.worldgen.wildlands.*;

/** Minecraft-independent regression checks for the functions used by the generator. */
public final class EpicTerrainCheck {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    private static double height(int level, int x, int z, double base, double dry, double mesa, double cone) {
        return 62 + Relief.shape(20261013L, x, z, level, EpicScale.of(level).top() - 62,
            base, base, dry, mesa, cone);
    }
    public static void main(String[] args) {
        int previous = 0, biome = 0;
        for (int i = 1; i <= 10; i++) {
            EpicScale scale = EpicScale.of(i);
            check(scale.top() > previous && scale.top() <= 2032 && scale.depth() <= 2032, "Y limits");
            check((scale.top() | scale.depth()) % 16 == 0 && scale.biomeSize() > biome, "presets");
            previous = scale.top();
            biome = scale.biomeSize();
            double max = 0;
            for (int x = -256; x <= 256; x += 4) for (int z = -256; z <= 256; z += 4) {
                for (int kind = 0; kind < 4; kind++) {
                    double y = height(i, x, z, kind == 0 ? 200 : kind == 1 ? 178 : 19,
                        kind == 2 ? 1 : 0, kind == 3 ? 1 : 0, kind == 1 ? 1 : 0);
                    check(Double.isFinite(y) && y < scale.top() - 14 && y >= 62, "height");
                    max = Math.max(max, y);
                }
                double left = height(i, x, z, 4, 0, 0, 0);
                double right = height(i, x + 1, z, 4, 0, 0, 0);
                check(Math.abs(left - right) < 0.05, "uneven beach");
            }
            check(max > scale.top() * 0.85, "underused upper range");
            System.out.printf("Level %2d, top %4d, depth %4d, biome %4d, synthetic peak %.1f%n",
                i, scale.top(), scale.depth(), scale.biomeSize(), max);
        }
        int arches = 0, pillars = 0, openings = 0, sinks = 0, largest = 0, clearings = 0, dense = 0;
        for (int i = -10000; i < 10000; i++) {
            int x = i * 256, z = -x;
            Badlands b = Badlands.at(20261013, x, z);
            if (b != null) {
                check(b.equals(Badlands.at(20261013, x + 255, z + 255)), "split landmark");
                if (b.arch()) {
                    arches++;
                    Badlands.Span s = b.span(b.cx(), b.cz(), 88, 88);
                    check(s != null && s.low() > 120 && s.high() > s.low() + 4, "bridge clearance");
                } else pillars++;
            }
            Caverns c = Caverns.at(20261013, 62, -64, x, z, true);
            if (c.open()) openings++;
            Sinkhole h = Sinkhole.at(c);
            if (h != null) {
                sinks++;
                largest = Math.max(largest, h.radius());
                check(h.radius() <= 96 && h.floor(c, c.cx(), 92, c.cz()) < c.y(), "sinkhole centre");
                check(h.floor(c, c.cx() + h.radius(), 92, c.cz()) == 92, "sinkhole radius");
            }
            double cover = Relief.stands(20261013, i, 170, true);
            if (cover == 0) clearings++;
            if (cover == 1) dense++;
        }
        check(arches > 0 && arches < pillars / 7, "arch rate");
        check(openings > 0 && openings < 1000 && sinks > 0 && sinks < 400 && largest == 96, "portal rate");
        check(dense > 3500 && clearings > 1900, "stands and clearings");
        System.out.printf("20000 candidates, arches %d, pillar groups %d, small mouths %d, pits %d, max radius %d%n",
            arches, pillars, openings, sinks, largest);
        System.out.printf("Forest transect, %d open and %d dense out of 20000%n", clearings, dense);
        double[] sample = IntStream.range(-5000, 5000).mapToDouble(x -> height(7, x, 23, 111, 0, 0, 0)).toArray();
        IntStream.range(0, sample.length).parallel().forEach(i ->
            check(sample[i] == height(7, i - 5000, 23, 111, 0, 0, 0), "thread-dependent result"));
        System.out.println("PASS");
    }
}
