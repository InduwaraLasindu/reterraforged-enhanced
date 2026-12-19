package raccoonman.reterraforged.world.worldgen.wildlands;

import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Centred on the existing main vault, so both types of entrance lead into open space. */
public record Sinkhole(int radius, boolean shaft) {
    public static Sinkhole at(Caverns cave) {
        if (unit(cave.salt(), 73, 4) >= 0.013) return null;
        return new Sinkhole(37 + (int) (60 * unit(cave.salt(), 74, 4)), unit(cave.salt(), 75, 4) < 0.42);
    }

    public int floor(Caverns cave, int x, int surface, int z) {
        double r = Math.hypot(x - cave.cx(), z - cave.cz()) / radius;
        if (r >= 1) return surface;
        r += 0.075 * (1 + noise(cave.salt() + 181, x, z, 29)) + 0.022 * (1 + noise(cave.salt(), x, z, 8));
        double lip = shaft ? ramp(0.71, 1, r) : ramp(0.15, 1, r);
        return (int) Math.round(mix(cave.y() - 6 + 3 * noise(cave.salt(), x, z, 11), surface, lip));
    }
}
