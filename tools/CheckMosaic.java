package raccoonman.reterraforged.world.worldgen.wildlands;

import java.util.Arrays;
import java.util.stream.IntStream;
import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

public final class CheckMosaic {
    static void require(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    static double sample(Hillslope hill, int i, int room) {
        int x = (i&255)-128, z = (i>>8)-128;
        var s = hill.sample(x,z);
        double regional = 0.5 + 0.5*noise(19,x,z,176);
        double wet = Mosaic.moisture(s,regional,0.32,0.65);
        require(wet>=0 && wet<=1);
        double h = room*(0.5+0.48*noise(153,x,z,79));
        double y = Mosaic.land(h,room,regional,0,s,0.65);
        require(y>0 && y<room);
        require(Mosaic.land(h,room,regional,1,s,1)==h);
        require(Mosaic.land(h,room,regional,0,s,0)==h);
        if (h<=10 || h>=room-24) require(y==h);
        return y+wet;
    }

    // Repeat the previous and new vertical rock calculations on the same folded face.
    static double wall(boolean cached) {
        double sum=0;
        for (int x=-128;x<128;x++) for (int z=-128;z<128;z++) {
            double hard=0, fold=0, displacement=0;
            for (int y=120;y<132;y++) {
                if (!cached || y==120) {
                    hard=Hillslope.hardness(73,x,z);
                    fold=Weathering.fold(73,x,z);
                    displacement=Weathering.displacement(73,x,z);
                }
                double band=Math.sin(Weathering.layer(fold,x,y,z)*0.21+1.2*hard);
                sum+=0.54*band+0.35*(hard-0.5)+Weathering.joint(73,x,y,z,displacement);
            }
        }
        return sum;
    }

    public static void main(String[] args) {
        for (int k=0;k<=8;k++) {
            double t=k/8.0, sum=0;
            for(int d=-1;d<=2;d++) sum+=Mosaic.weight(d,t);
            require(sum==1);
        }
        for(int d=-1;d<=3;d++) require(Mosaic.weight(d,1)==Mosaic.weight(d-1,0));
        for(int level=1;level<=10;level++) {
            int room=EpicScale.of(level).top()-63;
            Hillslope.Source src=(x,z)->80+72*noise(62,x,z,97);
            Hillslope a=new Hillslope(-23,src,level,2,0.65);
            Hillslope b=new Hillslope(-23,src,level,2,0.65);
            double[] expected=IntStream.range(0,65536).mapToDouble(i->sample(a,i,room)).toArray();
            IntStream.range(0,65536).parallel().forEach(i->
                require(expected[65535-i]==sample(b,65535-i,room)));
        }
        var valley=new Hillslope.Soil(0,0,3,0,0.4,0.15);
        require(Mosaic.land(380,512,0,0,valley,1)<380);
        require(Mosaic.moisture(valley,0.4,0,1)>Mosaic.moisture(valley,0.4,1,1));
        require(Mosaic.contact(0.6,0.5,1,0,0)<Mosaic.contact(0.6,0.5,-1,0,0));
        System.out.println("PASS 655360 paired column probes, 10 scales, reverse parallel order, moisture, valley, contact and filter joins");
        double check=wall(false);
        require(wall(true)==check);
        long[][] ns=new long[2][7];
        for(int n=0;n<7;n++) for(int i=0;i<2;i++) {
            int mode=(n+i)&1;
            long start=System.nanoTime();
            require(wall(mode==1)==check);
            ns[mode][n]=System.nanoTime()-start;
        }
        for(long[] v:ns) Arrays.sort(v);
        System.out.printf("Rock math only, 786432 voxels, medians of seven: old %.2f ms, cached %.2f ms, checksum %.9f%n",
            ns[0][3]/1e6,ns[1][3]/1e6,check);
    }
}
