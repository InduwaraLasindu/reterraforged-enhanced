package raccoonman.reterraforged.world.worldgen.wildlands;

import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Material fields are spatially correlated. There is no independent voxel draw. */
public final class Weathering {
    private Weathering() {}

    public static int site(long seed, int x, int z, boolean east) {
        long salt = east ? seed + 1741 : seed - 532;
        double warp = 9 * noise(salt,x,z,23) + 3 * noise(salt+1,x,z,8);
        return (int)Math.floor(((east ? x : z) + warp)/8.0 + 0.5);
    }
    public static double patch(long seed, int x, int z, double size) {
        double a = noise(seed+131,x,z,29*size);
        return 0.68*noise(seed,x+4*a,z-6*a,14*size) + 0.24*noise(seed+11,x,z,6*size) + 0.08*a;
    }

    public static double moisture(Hillslope.Soil s, double regional, double water, double concave,
                                   double wind, double shadow) {
        return moisture((Hillslope.Values)s,regional,water,concave,wind,shadow);
    }
    static double moisture(Hillslope.Values s, double regional, double water, double concave,
                                   double wind, double shadow) {
        return Math.clamp(regional*0.76 + 0.1 + 0.29*water + 0.13*concave + 0.09*wind
            + 0.12*ramp(0.5,3.2,s.flow()) - 0.24*s.lee()*shadow,0,1);
    }
    public static double scree(Hillslope.Soil s, double concave, double slope) {
        return scree((Hillslope.Values)s,concave,slope);
    }
    static double scree(Hillslope.Values s, double concave, double slope) {
        return ramp(0.08,1.6,s.deposit()) * ramp(1.12,0.22,slope) * (0.7 + 0.3*concave);
    }
    public static double snowBias(double wet, double wind, double relief) {
        return Math.max(1,relief)*(0.14*(0.52-wet) + 0.053*wind);
    }
    public static double disturbance(long seed,int x,int z) {
        double swath = noise(seed-93,x+0.38*z,z*1.6,68) + 0.21*noise(seed+2740,x,z,18);
        return ramp(0.48,0.84,swath);
    }
    public static double stratum(long seed,int x,int y,int z) {
        double fold = 9*noise(seed+211,x,z,138) + 2.1*noise(seed+81,x,z,31);
        return y - fold - 0.035*x + 0.022*z;
    }
    public static double joint(long seed,int x,int y,int z) {
        double line = x*0.72 + z*0.46 + y*0.18 + 4*noise(seed+840,x,z,35);
        return ramp(0.19,0.025,Math.abs(noise(seed+773,line,z*0.16,16)));
    }
}
