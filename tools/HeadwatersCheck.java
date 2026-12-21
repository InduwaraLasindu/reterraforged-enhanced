package raccoonman.reterraforged.world.worldgen.wildlands;

import java.util.stream.IntStream;
import java.util.*;
import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Exercises production code on instrumented inputs, not screenshots or completed game chunks. */
public final class HeadwatersCheck {
    static void check(boolean condition,String message) { if(!condition) throw new AssertionError(message); }
    static int isolated(long seed, boolean old) {
        int count=0;
        int[][] map = new int[514][514];
        for (int i=0;i<514;i++) for(int j=0;j<514;j++) {
            int x = i-257,z = j-257;
            double a = old ? Scatter.fleck(seed,x,z) : Weathering.patch(seed,x,z,1);
            map[i][j] = a < -0.27 ? -1 : a > 0.27 ? 1 : 0;
            for (boolean east : new boolean[]{true,false}) {
                int k = Weathering.site(seed,x,z,east)-2*((east ? x : z)>>4);
                check(k>=-2 && k<=4,"biome sample beyond halo");
            }
        }
        for (int i=1;i<=512;i++) for (int j=1;j<=512;j++) {
            int a=map[i][j];
            if(a!=map[i-1][j]&&a!=map[i+1][j]&&a!=map[i][j-1]&&a!=map[i][j+1]) count++;
        }
        return count;
    }

    public static void main(String[] args) {
        long[] seeds={0,1,-987654321L,Long.MAX_VALUE,20261013L};
        for(long seed:seeds) {
            Hillslope flat = new Hillslope(seed,(x,z)->40,3,2,1);
            check(flat.node(0,0).change()==0,"flat changed");
            Hillslope.Source hill=(x,z)->40+Math.max(0,160-Math.hypot(x,z));
            Hillslope h=new Hillslope(seed,hill,3,2,1);
            double cut=0,deposit=0;
            for(int i=-10;i<=10;i++) for(int j=-10;j<=10;j++) {
                var s=h.node(i,j);
                cut+=s.cut(); deposit+=s.deposit();
            }
            check(cut>0 && Math.abs(cut-deposit)<1e-7,"sediment mass");
            int before=isolated(seed,true), after=isolated(seed,false);
            check(after*5<before,"speckling");
            System.out.printf(Locale.ROOT,"seed %d / cut %.6f / deposit %.6f / isolated cells %d -> %d of 262144%n",seed,cut,deposit,before,after);
            var basin=new Hillslope(seed,(x,z)->Math.hypot(x,z)+80,3,3,1);
            check(basin.node(0,0).flow()>2 && basin.node(0,0).deposit()>0,"closed sink");
            for(int n=1;n<=10;n++) {
                final int level=n;
                double ceiling=EpicScale.of(n).top()-62;
                Hillslope.Source source=(x,z)->Relief.shape(seed,x,z,level,ceiling,72,42,0,0,0);
                var a=new Hillslope(seed,source,n,1+n%3,0.65);
                var b=new Hillslope(seed,source,n,1+n%3,0.65);
                double[] result=new double[1024];
                for(int i=0;i<1024;i++) {
                    int x=(i%32-16)*16, z=(i/32-16)*16;
                    double value=a.shape(x,z,source.height(x,z),ceiling,0,0);
                    check(Double.isFinite(value)&&value<=ceiling-15.99,"height budget");
                    result[i]=value;
                    check(Math.abs(a.sample(x+0.0001,z).change()-a.sample(x-0.0001,z).change())<0.001,"edge");
                }
                int[] shuffle=IntStream.range(0,1024).map(v->(v*673+97)&1023).toArray();
                Arrays.stream(shuffle).parallel().forEach(i->{
                    int x=(i%32-16)*16, z=(i/32-16)*16;
                    double value=b.shape(x,z,source.height(x,z),ceiling,0,0);
                    check(value==result[i],"parallel order");
                });
                for(int i:new int[]{-29999984,29999984,-1,0,1}) check(Double.isFinite(a.sample(i,-i).flow()),"border");
            }
            var c=new Channel(seed,40,12,4000,400,t->-900*t*t,new Channel.Join[]{new Channel.Join(0.55,300)},true);
            var d=new Channel(seed,40,12,4000,400,t->-900*t*t,new Channel.Join[0],false);
            check(Math.abs(c.mouth()-d.mouth()-300)<1e-7,"lost tributary");
            check(c.bank(0.5,1)>c.bank(0.5,-1)&&c.depth(0.5,1)<c.depth(0.5,-1),"bend asymmetry");
            for(int i=1;i<=500;i++) {
                double t=i/500.0;
                check(c.flow(t)>=c.flow(t-0.002)-1e-8,"upstream gain");
                check(c.bar(t,0)==0 && c.bar(t,-0.5)==0 && d.bar(t,0.4)==0,"blocked main channel");
            }
        }
        System.out.println("PASS 5 seeds x 10 levels x 1024 forward and parallel samples, shore bounds, mass balance and joins");
    }
}
