package raccoonman.reterraforged.world.worldgen.wildlands;

/** Three-block spillway in the neck between two already surveyed alpine pools.
 * The upstream pool supplies the falling column. Downstream water stays above
 * sea level and the original basin rim is never raised above its old maximum. */
final class Cascade {
    static final int LIP=35, DROP=3;
    private final Landforms.Basin lake;
    private final double cos,sin;

    static Cascade forBasin(Landforms.Basin lake) {
        // Wide pools can overlap at the lip. Leave them level.
        return lake.linked() && lake.water()>0 && Math.max(lake.rx(),lake.rz())<=27
            ? new Cascade(lake) : null;
    }
    private Cascade(Landforms.Basin lake) {
        this.lake=lake;
        double angle=Field.unit(lake.salt(),79,3)*2*Math.PI;
        cos=Math.cos(angle);
        sin=Math.sin(angle);
    }

    double along(int x,int z) { return (x-lake.cx())*cos+(z-lake.cz())*sin; }

    private boolean source(int x,int z) {
        return along(x,z)<LIP && lake.distance(x,z)<.78;
    }

    boolean falls(int x,int z) {
        double u=along(x,z);
        return u>=LIP && u<LIP+1 && lake.distance(x,z)<.90
            && (source(x-1,z)||source(x+1,z)||source(x,z-1)||source(x,z+1));
    }

    int bed(int x,int z,int original) {
        double u=along(x,z);
        if(u<LIP)return original;
        double r=lake.distance(x,z);
        // Keep the dry outside collar. Deeper plunge basin tapers to an
        // outlet still below the surface of the receiving pool.
        int low=lake.water()-DROP;
        if(r>=.90)return Math.max(original,low+1);
        double scour=Field.ramp(8,1,u-LIP)*Field.ramp(.90,.65,r);
        int base=Math.min(low-1,original-DROP);
        return Math.max(low-12,base-(int)Math.round(3*scour));
    }
}
