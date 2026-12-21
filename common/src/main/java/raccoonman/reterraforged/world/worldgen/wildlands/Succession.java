package raccoonman.reterraforged.world.worldgen.wildlands;

import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Revision 3. All inputs except coordinates, slope and water distance are fractions.
 * The same windthrow swath governs light, regrowth, debris and canopy openings.
 * No block queries, thread-local state or neighbour chunk requests. */
public final class Succession {
    private Succession() {}

    public record Stand(double retention, double moisture, double light, int ceiling) {}

    public static Stand stand(long seed, int x, int z, double cover, double moisture,
                              double slope, double exposure, double edge, int water) {
        double scar = Weathering.disturbance(seed,x,z);
        double age = ramp(-0.6,0.65,noise(seed+9117,x,z,103));
        double gap = scar * (1 - 0.75 * age);
        double fringe = 4 * gap * (1 - gap);
        double wet = Math.clamp(moisture + 0.25*ramp(14,2,water) - 0.16*exposure
            - 0.12*ramp(0.10,0.46,slope),0,1);
        double canopy = cover * (1-gap) * (1-0.66*exposure) * (0.62+0.38*edge);
        double light = Math.clamp(1 - canopy*(0.66+0.31*age),0,1);
        double retention = (1-ramp(0.34,0.83,gap)) * (0.83 + 0.17*wet + 0.12*fringe);
        double shelter = Math.min(Math.min(edge,1-exposure),ramp(0.44,0.08,slope));
        double maturity = Math.min(shelter,(0.35 + 0.65*age)*(1-gap));
        int ceiling = maturity < 0.18 ? 1 : maturity < 0.33 ? 2 : maturity < 0.52 ? 3
            : maturity < 0.74 || wet < 0.39 ? 4 : 5;
        return new Stand(Math.clamp(retention,0,1),wet,light,ceiling);
    }

    // Separate shade-loving decomposers from sunny flower colonies. Require a moist
    // nurse patch as well as valid soil and canSurvive at the write site.
    public static double fungi(long seed, int x, int z, Stand stand) {
        double patch = ramp(0.13,0.62,noise(seed+384,x,z,12));
        return 0.16*patch*ramp(0.42,0.79,stand.moisture)*ramp(0.52,0.16,stand.light);
    }

    /** At most one companion basin along the same river, leaving room for both banks. */
    public static double companion(long seed, int x, int z, double t, double length, double radius) {
        if (length < 700 || t > 0.48 || radius <= 0) return -1;
        double rain = noise(seed-538,x,z,617);
        if (unit(seed+6363,x,z) >= 0.16+0.13*rain) return -1;
        double next = t + (2.4*radius + 96 + 94*unit(seed+615,x,z))/length;
        return next < 0.79 ? next : -1;
    }

    /** Retain broad spurs, cut smaller side ravines and round their mouths into fans.
     * Heights are relative to sea level. The incoming waterline and roof are protected. */
    public static double relief(long seed,double x,double z,double h,double room,double dry,
                                double cone,Hillslope.Soil soil,double strength) {
        if (h <= 5 || h >= room-18 || cone >= 1 || strength <= 0) return h;
        double window = ramp(5,34,h)*ramp(room-18,room-50,h)*(1-cone)*strength;
        double scale = Math.clamp(room/510,0.8,3.2);
        double a = x/scale, b = z/scale;
        double warp = noise(seed+7601,a,b,139);
        double valley = Math.abs(noise(seed+7621,a+22*warp,b-12*warp,83));
        double stream = ramp(0.32,0.013,valley)*ramp(0.51,2.3,soil.flow());
        double cliff = ramp(0.19,0.94,soil.slope());
        double fan = ramp(0.04,1.1,soil.deposit())*(1-cliff)*ramp(0.55,0.15,valley);
        double incision = stream*(0.45+cliff)*(1-0.65*soil.hard())*(2.6+3.6*dry);
        double lip = Math.sin((h+5*warp)*0.48)*0.85*dry*soil.hard()*cliff;
        return h + window * Math.min(2.4*scale,0.12*h)
            * Math.clamp((1.8*fan + lip - incision)*0.5,-1,1);
    }

    /** Deep channels carry coarse bedload. Quiet, damp margins trap fine sediment. */
    public static double energy(double slope,double patch,double grain,double hollow,
                               double riverMask,double moisture,double flow) {
        double core = ramp(0.52,0.03,riverMask);
        return slope + 0.19*patch + 0.06*grain + 0.11*(1-hollow)
            + core*(0.15+0.24*ramp(0.55,3,flow)) - 0.15*(1-core)*moisture;
    }
}
