package raccoonman.reterraforged.world.worldgen.feature.template;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/**
 * World-space canopy reservations. No level access, shared random stream or retained world state.
 * Each chunk owns the roots in its 16 x 16 square. Its halo is evaluated from the seed alone.
 */
public final class TreePlacementEngine {
    private static final int CELL = 4;
    private static final int SIDE = 16 / CELL;
    // Maximum horizontal extent in the asset catalogue for each size band.
    private static final int[] CROWN = {3, 5, 6, 8, 13, 15};
    private static final double[] ROOT = {1.25, 1.6, 1.9, 2.2, 2.7, 3.0};
    private static final Comparator<Site> ORDER = Comparator.comparingDouble(Site::priority).reversed()
        .thenComparingInt(Site::x).thenComparingInt(Site::z);

    public record Site(int x, int z, int stage, double radius, double heat, double priority, long seed) {}
    public record Habitat(double slope, double moisture, double biomeInterior, double bankDistance,
                          double belowTreeLine, boolean submerged) {}

    // Distinguish a sampled empty cell from an unseen cell. Never expose this sentinel.
    private static final Site EMPTY = new Site(0,0,0,0,0,0,0);
    private final long seed;
    private final double density, spacing, clearings, variation, veteran, scale;
    private final boolean adapt;

    public TreePlacementEngine(long seed, double density, int spacing, int clearings, int variation,
                               int rarity, boolean adapt, int terrainScale) {
        this.seed = seed;
        this.density = Double.isFinite(density) ? Math.clamp(density, 0, 2) : 0;
        this.spacing = 0.207 + Math.clamp(spacing, 0, 100) * 0.0034;
        this.clearings = Math.clamp(clearings, 0, 100) * 0.01;
        this.variation = Math.clamp(variation, 0, 100) * 0.01;
        this.veteran = (100 - Math.clamp(rarity, 0, 100)) * 0.01;
        this.adapt = adapt;
        this.scale = 1 + (Math.clamp(terrainScale, 1, 10) - 1) * 0.105;
    }

    /** Continuous density shared by canopy, debris and open-ground plants. */
    public double heat(int x, int z) {
        double bend = 22 * noise(seed + 981, x, z, 82 * scale);
        double stands = 0.67 * noise(seed - 811, x + bend, z, 104 * scale)
            + 0.25 * noise(seed + 244, x, z - bend, 37 * scale) + 0.08 * noise(seed + 721, x, z, 12);
        double threshold = -0.93 + 1.29 * clearings;
        double core = ramp(threshold, threshold + 0.41, stands);
        // Local gaps and thickets within a stand. Retain truly open ground in a glade.
        double patch = 0.5 + 0.5 * noise(seed + 550, x, z, 21 + 4 * scale);
        return core * (0.75 + 0.25 * ramp(0.06, 0.60, patch));
    }

    static int crownLimit(int stage) {
        return CROWN[stage];
    }

    private double radius(int stage) {
        return Math.max(ROOT[stage], CROWN[stage] * spacing);
    }

    private Site candidate(int cx, int cz) {
        int x = cx * CELL + (int) (CELL * unit(seed - 9, cx, cz));
        int z = cz * CELL + (int) (CELL * unit(seed + 2, cx, cz));
        double chance = Math.min(1, density * 0.74);
        double draw = unit(seed + 40, x, z);
        if (draw >= chance) return EMPTY;
        double heat = heat(x, z);
        if (draw >= chance * heat) return EMPTY;
        double age = 0.5 + noise(seed + 693, x, z, 59 * scale) * 0.5;
        double maturity = 0.42 * age + 0.37 * heat + 0.11 + (unit(seed - 51, x, z) - 0.5) * variation;
        int stage = maturity < 0.23 ? 0 : maturity < 0.43 ? 1 : maturity < 0.67 ? 2 : maturity < 0.94 ? 3 : 4;
        if (maturity > 0.79 && heat > 0.8 && unit(seed + 412, x, z) < veteran * 0.36) stage = 5;
        // A small head start prevents older trees losing every competition to their many neighbors.
        double priority = unit(seed - 43, x, z) + 0.030 * stage;
        return new Site(x, z, stage, radius(stage), heat, priority, hash(seed + 42719, x, z));
    }

    /** Matérn type II thinning. A higher-ranked neighbor vetoes a site even if it is itself vetoed.
     * That conservative rule bounds the dependency radius and makes the result independent of visit order. */
    public List<Site> plan(int chunkX, int chunkZ) {
        if (density == 0) return List.of();
        int halo = (int) Math.ceil(2 * radius(5) / CELL);
        int stride = SIDE + 2 * halo;
        Site[] area = new Site[stride * stride];
        int ox = chunkX * SIDE - halo, oz = chunkZ * SIDE - halo;
        List<Site> winners = null;
        for (int j = halo; j < halo + SIDE; j++) {
            for (int i = halo; i < halo + SIDE; i++) {
                int index = j * stride + i;
                Site a = area[index];
                if (a == null) area[index] = a = candidate(ox + i, oz + j);
                if (a == EMPTY) continue;
                int range = (int) Math.ceil((a.radius + radius(5)) / CELL);
                boolean blocked = false;
                for (int v = j - range; v <= j + range && !blocked; v++) {
                    for (int u = i - range; u <= i + range; u++) {
                        int neighbour = v * stride + u;
                        Site b = area[neighbour];
                        if (b == null) area[neighbour] = b = candidate(ox + u, oz + v);
                        if (b == EMPTY || b == a || ORDER.compare(b, a) >= 0) continue;
                        int dx = b.x - a.x, dz = b.z - a.z;
                        double exclusion = b.radius + a.radius;
                        if (dx * dx + dz * dz < exclusion * exclusion) {
                            blocked = true;
                            break;
                        }
                    }
                }
                if (!blocked) {
                    if (winners == null) winners = new ArrayList<>(6);
                    winners.add(a);
                }
            }
        }
        if (winners == null) return List.of();
        winners.sort(ORDER);
        return List.copyOf(winners);
    }

    /** One isolated target per 32-block square. Padding prevents guests clumping at borders. */
    boolean guest(int x, int z) {
        int cx = Math.floorDiv(x, 32), cz = Math.floorDiv(z, 32);
        int dx = Math.floorMod(x, 32) - 5 - (int) (22 * unit(seed + 909, cx, cz));
        int dz = Math.floorMod(z, 32) - 5 - (int) (22 * unit(seed - 178, cx, cz));
        return dx * dx + dz * dz <= 2;
    }

    // Keep the immediate strand readable. A moist belt follows farther inland.
    static double waterWeight(double distance, double base) {
        double fringe = 0.035 + 0.965 * ramp(1, 4, distance);
        return fringe * mix(1.0, base, ramp(8, 16, distance));
    }

    static double mountainWeight(long seed, int x, int z) {
        return 0.025 + 0.37 * ramp(0.06, 0.59, noise(seed + 191, x, z, 32));
    }

    /** Site probes can reject or shrink a reservation, never expand its footprint. */
    public int stage(Site site, Habitat habitat, double suitability) {
        if (habitat.submerged || habitat.belowTreeLine <= 0 || habitat.slope >= 0.55) return -1;
        double chance = suitability * ramp(0.55, 0.16, habitat.slope)
            * ramp(0, 24, habitat.belowTreeLine) * (0.76 + 0.24 * ramp(0, 0.58, habitat.moisture));
        if (!(unit(site.seed, 3, 0) < chance)) return -1;
        int stage = site.stage;
        if (adapt) {
            double interior = Math.min(site.heat, Math.min(habitat.biomeInterior, habitat.bankDistance));
            int cap = interior < 0.24 ? 1 : interior < 0.49 ? 2 : interior < 0.74 ? 3 : 5;
            stage = Math.min(stage, cap);
        }
        if (habitat.belowTreeLine < 22 || habitat.slope > 0.32) stage = Math.min(2, stage);
        if (habitat.slope > 0.16) stage = Math.min(3, stage);
        return stage;
    }
}
