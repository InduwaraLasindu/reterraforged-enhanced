package raccoonman.reterraforged.world.worldgen.wildlands;

import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;
import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * Finite hillslope transport, upstream of the continental river graph. Coordinates and heights
 * are in blocks relative to sea level. The input must be the unfiltered, river-free uplift.
 * Every output node sees the same stencil regardless of which chunk first touched it.
 */
public final class Hillslope {
    @FunctionalInterface public interface Source { double height(int x, int z); }
    interface Values {
        double cut();
        double deposit();
        double flow();
        double lee();
        double hard();
        double slope();
    }

    public record Soil(double cut, double deposit, double flow, double lee, double hard, double slope) implements Values {
        double change() { return deposit - cut; }
    }
    private record Height(int i, int j, double h) {}
    private record Node(int i, int j, Soil soil) {}
    private final AtomicReferenceArray<Height> heights = new AtomicReferenceArray<>(32768);
    private final AtomicReferenceArray<Node> nodes = new AtomicReferenceArray<>(16384);
    private final Source source;
    final int pitch, steps;
    volatile DrainagePlan plan;
    private final long seed;
    private final double strength;

    public Hillslope(long seed, Source source, int level, int quality, double strength) {
        this.source = source;
        this.seed = seed;
        this.strength = strength;
        pitch = 24 + 2 * level + (2 - quality) * 6;
        steps = quality;
    }

    public static double hardness(long seed, double x, double z) {
        return ramp(-0.75, 0.75, noise(seed + 732, x, z, 376) + 0.23 * noise(seed - 27, x, z, 89));
    }

    double height(int i, int j) {
        int slot = (int)hash(seed + 98133, i, j) & (heights.length() - 1);
        Height a = heights.get(slot);
        if (a != null && a.i == i && a.j == j) return a.h;
        double h = source.height(i * pitch, j * pitch);
        heights.set(slot, new Height(i, j, h));
        return h;
    }

    // Single downhill link. Strict descent prevents cycles, including on level saddles.
    private record Link(int i, int j, int di, int dj, double grade, double rain, double hard,
                        double lee, double loose) {}
    private final AtomicReferenceArray<Link> links = new AtomicReferenceArray<>(32768);
    private Link link(int i, int j) {
        int slot = (int)hash(seed - 943, i, j) & (links.length() - 1);
        Link cached = links.get(slot);
        if (cached != null && cached.i == i && cached.j == j) return cached;
        int di = 0, dj = 0, x = i * pitch, z = j * pitch;
        double h = height(i, j), grade = 0, drop = 0;
        for (int v = -1; v <= 1; v++) for (int u = -1; u <= 1; u++) {
            if ((u | v) == 0) continue;
            double delta = h - height(i + u, j + v);
            double g = delta / (pitch * (u * v == 0 ? 1 : Math.sqrt(2)));
            if (g > grade) { grade = g; di = u; dj = v; drop = delta; }
        }
        double hard = hardness(seed, x, z);
        // Westerly wind. Compare the same upwind positions even across tile boundaries.
        double upwind = 0.62 * height(i - 2, j) + 0.38 * height(i - 5, j - 1);
        double lee = Math.tanh((upwind - h) / (pitch * 2.4));
        double rain = Math.clamp(0.50 + 0.32 * noise(seed - 538, x, z, 617)
            - 0.30 * lee + 0.13 * hard, 0.04, 1.0);
        double loose = Math.min(1.75, drop * 0.11) * ramp(0.45 + 0.41 * hard, 1.15, grade) * (1 - 0.84 * hard);
        Link value = new Link(i, j, di, dj, grade, rain, hard, lee, loose);
        links.set(slot, value);
        return value;
    }

    // Runoff in equivalent saturated cells, finite travel horizon independent of tile size.
    private double flow(Link l, int remaining) {
        double q = l.rain;
        if (remaining == 0) return q;
        for (int v = -1; v <= 1; v++) for (int u = -1; u <= 1; u++) {
            if ((u | v) == 0) continue;
            Link n = link(l.i + u, l.j + v);
            if (n.di == -u && n.dj == -v) q += 0.92 * flow(n, remaining - 1);
        }
        return q;
    }

    private double send(Link l, double q) {
        if (l.grade <= 0) return 0;
        double power = Math.sqrt(q) * Math.min(l.grade, 1.3) * (1.55 - 1.20 * l.hard);
        double receiver = height(l.i + l.di, l.j + l.dj);
        double available = Math.max(0, height(l.i, l.j) - receiver);
        return strength * ramp(0, 12, receiver) * Math.min(available * 0.19, Math.min(4, l.loose + power));
    }

    byte direction(int i,int j) {
        Link l=link(i,j);
        return (byte)((l.dj+1)*3+l.di+1);
    }

    public Soil node(int i, int j) {
        int slot = (int)hash(seed + 9021, i, j) & (nodes.length() - 1);
        Node a = nodes.get(slot);
        if (a != null && a.i == i && a.j == j) return a.soil;
        DrainagePlan prepared=plan;
        if(prepared!=null) {
            Soil saved=prepared.lookup(i,j);
            if(saved!=null) {
                nodes.set(slot,new Node(i,j,saved));
                return saved;
            }
        }
        Link l = link(i, j);
        double q = flow(l, steps), receive = 0;
        for (int v = -1; v <= 1; v++) for (int u = -1; u <= 1; u++) {
            if ((u | v) == 0) continue;
            Link n = link(i + u, j + v);
            if (n.di == -u && n.dj == -v) receive += send(n, flow(n, steps));
        }
        Soil result = new Soil(send(l, q), receive, q, l.lee, l.hard, l.grade);
        nodes.set(slot, new Node(i, j, result));
        return result;
    }

    public Soil sample(double x, double z) {
        double u = x / pitch, v = z / pitch;
        int i = (int)Math.floor(u), j = (int)Math.floor(v);
        double a = fade(u - i), b = fade(v - j);
        Soil nw = node(i,j), ne = node(i+1,j), sw = node(i,j+1), se = node(i+1,j+1);
        return interpolate(nw,ne,sw,se,a,b);
    }

    /** One worker-owned 16x16 window. Pitch is at least 20 blocks even at quality 3.
     * Read at most nine nodes once, then interpolate with exactly the scalar arithmetic.
     * Windows are owned by a surface pass, never retained by the generator. */
    final class Window implements Values {
        private double cut, deposit, flow, lee, hard, slope;
        public double cut() { return cut; }
        public double deposit() { return deposit; }
        public double flow() { return flow; }
        public double lee() { return lee; }
        public double hard() { return hard; }
        public double slope() { return slope; }

        private final int i, j;
        private final Soil[] grid = new Soil[9];

        private Window(int ox, int oz) {
            i = Math.floorDiv(ox,pitch);
            j = Math.floorDiv(oz,pitch);
            int width = Math.floorDiv(ox+15,pitch)-i+2;
            int height = Math.floorDiv(oz+15,pitch)-j+2;
            for (int z=0; z<height; z++) for (int x=0; x<width; x++)
                grid[z*3+x] = node(i+x,j+z);
        }

        // Borrowed until the next call. Never publish this view to a cache.
        Values sample(int x, int z) {
            double u=x/(double)pitch, v=z/(double)pitch;
            int a=(int)Math.floor(u), b=(int)Math.floor(v);
            int k=(b-j)*3 + a-i;
            Soil nw=grid[k], ne=grid[k+1], sw=grid[k+3], se=grid[k+4];
            double tx=fade(u-a), tz=fade(v-b);
            cut=blend(nw.cut,ne.cut,sw.cut,se.cut,tx,tz);
            deposit=blend(nw.deposit,ne.deposit,sw.deposit,se.deposit,tx,tz);
            flow=blend(nw.flow,ne.flow,sw.flow,se.flow,tx,tz);
            lee=blend(nw.lee,ne.lee,sw.lee,se.lee,tx,tz);
            hard=blend(nw.hard,ne.hard,sw.hard,se.hard,tx,tz);
            slope=blend(nw.slope,ne.slope,sw.slope,se.slope,tx,tz);
            return this;
        }
    }

    Window window(int ox,int oz) { return new Window(ox,oz); }

    private static Soil interpolate(Soil nw, Soil ne, Soil sw, Soil se, double a, double b) {
        return new Soil(blend(nw.cut,ne.cut,sw.cut,se.cut,a,b), blend(nw.deposit,ne.deposit,sw.deposit,se.deposit,a,b),
            blend(nw.flow,ne.flow,sw.flow,se.flow,a,b), blend(nw.lee,ne.lee,sw.lee,se.lee,a,b),
            blend(nw.hard,ne.hard,sw.hard,se.hard,a,b), blend(nw.slope,ne.slope,sw.slope,se.slope,a,b));
    }

    private static double blend(double nw, double ne, double sw, double se, double a, double b) {
        return mix(mix(nw,ne,a),mix(sw,se,a),b);
    }

    public double shape(double x, double z, double h, double room, double arid, double volcanic) {
        if (h <= 1 || room < 32) return h;
        return shape(x,z,h,room,arid,volcanic,sample(x,z));
    }

    double shape(double x,double z,double h,double room,double arid,double volcanic,Soil s) {
        double elevation = h / room;
        double cold = ramp(0.39, 0.73, elevation) * (1 - arid) * ramp(-0.38,0.33,noise(seed + 8,x,z,607));
        double glacial = cold * ramp(0.75, 2.3, s.flow) * ramp(1.5,0.42,s.slope);
        double joint = Math.abs(noise(seed - 22, x + 0.67*z,z*0.38,42));
        double crag = ramp(0.34,1.25,s.slope) * s.hard;
        double ribs = (0.52 + s.hard) * noise(seed+588,x,z,26) - 2.2 * ramp(0.16,0.018,joint);
        double talus = Math.clamp(s.change(),-3,4);
        double wear = talus + strength * (crag*ribs - Math.min(13,0.024*room) * glacial);
        // Protect shorelines, vents and the roof margin.
        return h + wear * ramp(1,15,h) * (1 - volcanic) * ramp(room - 16,room - 36,h);
    }
}
