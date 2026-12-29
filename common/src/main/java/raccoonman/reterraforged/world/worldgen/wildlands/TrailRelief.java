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

    // Fold a narrow crest into broad uplands. Preserve saddles and low foothills.
    static double ridges(long seed,double x,double z,double land,double ceiling,
                         double flow,double hardness,double dry) {
        double gain=ramp(22,Math.max(76,.32*ceiling),land)*ramp(ceiling,ceiling*.78,land);
        if(gain<=0)return land;
        double warp=noise(seed+646,x,z,160);
        double seam=Math.abs(noise(seed+647,x+warp*44,z-warp*31,237));
        double rib=ramp(.32,.015,seam);
        double fold=noise(seed+648,x+.25*z,z,59);
        double lift=(rib*(.55+.45*hardness)+.16*fold)*(1-ramp(.16,.80,flow));
        double cut=ramp(.16,.71,flow)*(.42+.25*fold);
        double delta=gain*Math.min(84,ceiling*.085)*(lift-cut)*(1-.55*dry);
        return Math.min(ceiling-1,land+delta);
    }

    static boolean footpath(long seed,int x,int z,double slope,double wet,double drop) {
        if(slope>.33 || wet>.69 || drop>.52)return false;
        double contour=noise(seed+8121,x,z,127);
        if(Math.abs(contour)>.12)return false;
        double bend=contour+.102*noise(seed+8123,x,z,37)+.021*noise(seed+8124,x,z,8);
        return Math.abs(bend)<.009+.006*unit(seed+8122,x,z);
    }
}
