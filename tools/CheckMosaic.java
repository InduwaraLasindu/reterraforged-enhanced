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

    static double bench(Hillslope hill,boolean cached) {
        double sum=0;
        for (int oz=-512;oz<512;oz+=16) for (int ox=-512;ox<512;ox+=16) {
            var window=cached ? hill.window(ox,oz) : null;
            for (int z=oz;z<oz+16;z++) for(int x=ox;x<ox+16;x++) {
                var s=cached ? window.sample(x,z) : hill.sample(x,z);
                sum+=s.hard()+s.flow()+s.cut()+s.deposit()+s.slope()+s.lee();
            }
        }
        return sum;
    }

    private static void checkChannels() {
        var empty = new Channel.Join[0];
        for (long seed : new long[]{0,1,-987654321,Long.MAX_VALUE,20261013}) {
            var base = new Channel(seed,0,0,5000,0,t->0,empty,true,true);
            var old = new Channel(seed,0,0,5000,0,t->0,empty,true);
            var legacy = new Channel(seed,0,0,5000,0,t->0,
                new Channel.Join[]{new Channel.Join(1,300)},true);
            require(Math.abs(legacy.mouth()-old.mouth()-150)<1e-8);
            for (int join=0;join<=100;join++) {
                var links = new Channel.Join[]{new Channel.Join(join/100.0,300),
                    new Channel.Join(0.99,200),new Channel.Join(0.02,75)};
                var c = new Channel(seed,0,0,5000,0,t->0,links,true,true);
                require(c.flow(0)==0 && Math.abs(c.mouth()-base.mouth()-575)<1e-8);
                for (int k=1;k<=256;k++) {
                    double t=k/256.0, previous=(k-1)/256.0;
                    require(c.flow(t)>=c.flow(previous));
                    require(c.size(t)>=c.size(previous) && c.size(t)<=1.241);
                    require(c.depth(t,0)>=c.depth(previous,0) && c.depth(t,0)<=1.191);
                    require(c.bar(t,0)==0);
                }
            }
        }
        System.out.println("PASS 505 three-tributary reaches, endpoint conservation, monotone size and depth, legacy parity");
    }

    public static void main(String[] args) {
        checkChannels();
        int sheltered=0, exposed=0;
        for (int x=-128;x<128;x++) for(int z=-128;z<128;z++) {
            double patch = noise(20261013,x,z,45);
            double grain = Weathering.patch(-73,x,z,1);
            double bowl = Mosaic.shelter(0.35,0.48,-0.32,0.73,0.6);
            double spur = Mosaic.shelter(-0.35,-0.48,0.32,0.27,0.1);
            double a = Mosaic.snowShift(220,bowl,patch,grain);
            double b = Mosaic.snowShift(220,spur,patch,grain);
            require(Double.isFinite(a) && a < b && a >= -34 && b <= 34);
            double position = 18*noise(11,x,z,19);
            if(position >= a) sheltered++;
            if(position >= b) exposed++;
            double wet = Mosaic.fringe(0.18,0.9,0.1,patch);
            double dry = Mosaic.fringe(0.18,0.1,0.8,patch);
            require(wet>=dry && wet<=1 && dry>=0.52);
            require(Mosaic.fringe(1,0,1,patch)==1);
            double forest = (patch+1)*0.5;
            require(Mosaic.litter(forest,0.9,0.1,0.4)>=Mosaic.litter(forest,0.3,0.5,0.8));
            require(Mosaic.litter(forest,1,1,0)==0 && Mosaic.litter(0,1,0,0)==0);
        }
        require(sheltered > exposed && exposed > 0 && sheltered < 65536);
        System.out.printf("PASS synthetic snow transect: %d sheltered, %d exposed of 65536, fringe and litter bounds%n",sheltered,exposed);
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
        for (int level=1;level<=10;level++) for (int q=1;q<=3;q++) {
            Hillslope h=new Hillslope(0,(x,z)->60+50*noise(7,x,z,124),level,q,0.65);
            for(int i=-40;i<=40;i++) {
                int ox=i*16, oz=-(i+1)*48;
                var window=h.window(ox,oz);
                for(int x=ox;x<ox+16;x++) for(int z=oz;z<oz+16;z++)
                    {
                        var s=h.sample(x,z);
                        var v=window.sample(x,z);
                        require(s.cut()==v.cut() && s.deposit()==v.deposit() && s.flow()==v.flow()
                            && s.lee()==v.lee() && s.hard()==v.hard() && s.slope()==v.slope());
                        require(Weathering.scree(s,0.5,0.3)==Weathering.scree(v,0.5,0.3));
                    }
            }
        }
        System.out.println("PASS 622080 exact soil comparisons across all 30 scale and quality combinations");
        Hillslope hill=new Hillslope(73,(x,z)->75+64*noise(49,x,z,113),3,2,0.65);
        double check=bench(hill,false);
        require(bench(hill,true)==check);
        var meter=(com.sun.management.ThreadMXBean)java.lang.management.ManagementFactory.getThreadMXBean();
        long[][] bytes=new long[2][7];
        long[][] ns=new long[2][7];
        for(int n=0;n<7;n++) for(int i=0;i<2;i++) {
            int mode=(n+i)&1;
            long allocated=meter.getCurrentThreadAllocatedBytes();
            long start=System.nanoTime();
            require(bench(hill,mode==1)==check);
            ns[mode][n]=System.nanoTime()-start;
            bytes[mode][n]=meter.getCurrentThreadAllocatedBytes()-allocated;
        }
        for(long[] v:bytes) Arrays.sort(v);
        System.out.printf("Median thread allocations (bytes): scalar %d, window %d%n",bytes[0][3],bytes[1][3]);
        for(long[] v:ns) Arrays.sort(v);
        System.out.printf("Hillslope only, 1048576 samples, medians of seven: old %.2f ms, cached %.2f ms, checksum %.9f%n",
            ns[0][3]/1e6,ns[1][3]/1e6,check);
    }
}
