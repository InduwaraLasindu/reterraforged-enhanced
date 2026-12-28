package raccoonman.reterraforged.world.worldgen.wildlands;

import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Shared world-coordinate tests used by both the terrain and final block passes. */
public final class TrailRelief {
    private TrailRelief() {}

    // The linked channel and both pools must stay submerged through their entire core.
    // The dry collar rises gradually before the surface pass releases the column.
    static int bed(int water,double distance,int raw) {
        int bottom=water-12;
        int inner=water-2+(int)Math.round(3*ramp(.78,1.01,distance));
        int outer=water-3+(int)Math.round(4*ramp(.86,1.01,distance));
        return Math.clamp(raw, Math.max(bottom,Math.min(outer,water-12+(int)Math.round(13*ramp(.40,1.01,distance)))),
            inner+(int)Math.round(5*ramp(1.01,1.15,distance)));
    }

    static double snow(double line,int top,double heat,double patch,double grains) {
        // Fade the snow line beyond the build limit instead of cutting across a temperature contour.
        return mix(line,Math.max(line,top+12),ramp(.48,.64,heat+.024*patch+.012*grains));
    }

    static boolean footpath(long seed,int x,int z,double slope,double wet,double drop) {
        if(slope>.33 || wet>.69 || drop>.52)return false;
        double contour=noise(seed+8121,x,z,127);
        if(Math.abs(contour)>.12)return false;
        double bend=contour+.102*noise(seed+8123,x,z,37)+.021*noise(seed+8124,x,z,8);
        return Math.abs(bend)<.009+.006*unit(seed+8122,x,z);
    }
}
