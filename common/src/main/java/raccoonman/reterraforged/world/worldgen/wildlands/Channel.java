package raccoonman.reterraforged.world.worldgen.wildlands;

import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** A reach sampled from upstream (0) to mouth (1). Flow is effective length in blocks,
 * not cubic metres per second. Tributary discharge is conserved across the junction ramp.
 * The immutable section tables are constructed once, before publishing the river map. */
public final class Channel {
    public interface Offset { double at(double t); }
    public record Join(double t, double flow) {}
    private static final int N = 64;
    private final double[] discharge = new double[N+1], curvature = new double[N+1], bars = new double[N+1];
    private final boolean braid;

    public Channel(long seed, double x, double z, double dx, double dz, Offset offset, Join[] joins, boolean braid) {
        this.braid = braid;
        double length = Math.max(1,Math.hypot(dx,dz));
        double previous = 0;
        for (int i=0;i<=N;i++) {
            double t = i/(double)N;
            double px = x+t*dx, pz = z+t*dz;
            double wet = 0.61 + 0.28*noise(seed-538,px,pz,617) + 0.11*Hillslope.hardness(seed,px,pz);
            if (i>0) previous += wet*length/N;
            double q = previous;
            for (Join j : joins) q += j.flow*ramp(j.t-0.035,j.t+0.035,t);
            discharge[i] = q;
            double d = Math.min(0.05,38/length);
            if (t>d && t<1-d) {
                // Inverse warp, so negate the central second difference.
                double deflection = 2*offset.at(t)-offset.at(t-d)-offset.at(t+d);
                curvature[i] = Math.tanh(deflection * 0.21);
            }
            bars[i] = ramp(0.04,0.48,noise(seed+1092,px,pz,154))
                * ramp(0.24,0.40,t) * ramp(0.98,0.83,t);
        }
    }

    private static double value(double[] table, double t) {
        double u = Math.clamp(t,0,1)*N;
        int k = Math.min((int)u,N-1);
        return mix(table[k],table[k+1],u-k);
    }
    public double flow(double t) { return value(discharge,t); }
    public double mouth() { return discharge[N]; }
    public double bend(double t) { return value(curvature,t); }
    public double size(double t) { return 0.86 + 0.38 * (1 - Math.exp(-flow(t)/1350)); }
    public double bank(double t, double across) {
        return size(t) * (1 + 0.22 * bend(t) * Math.tanh(2.4*across));
    }
    public double depth(double t, double across) {
        double outside = -bend(t) * Math.tanh(3*across);
        return (0.82 + 0.37*ramp(0,3200,flow(t))) * (1 + 0.31 * outside);
    }
    /** A low gravel bar divides the shallows. Leave the main thalweg on the opposite side. */
    public double bar(double t, double across) {
        if (!braid || across <= 0.09 || across >= 0.79) return 0;
        return value(bars,t) * ramp(1300,2600,flow(t)) * ramp(0.82,0.26,Math.abs(bend(t)))
            * ramp(0.30,0.06,Math.abs(across - 0.43 - 0.045 * Math.sin(t*58)));
    }
}
