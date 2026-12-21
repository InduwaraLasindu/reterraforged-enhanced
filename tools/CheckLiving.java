package raccoonman.reterraforged.world.worldgen.wildlands;

import java.util.*;
import java.util.stream.IntStream;
import raccoonman.reterraforged.world.worldgen.feature.template.TreePlacementEngine;

public final class CheckLiving {
    private static void require(boolean valid) {
        if (!valid) throw new AssertionError();
    }
    public static void main(String[] args) {
        int companions=0, veterans=0, gaps=0, fungi=0, reservations=0;
        for (long seed : new long[]{0,1,-987654321,Long.MAX_VALUE,20261013}) {
            var engine = new TreePlacementEngine(seed,1.08,45,35,80,60,true,3);
            var sites = IntStream.range(0,1024).mapToObj(i -> engine.plan(i%32-16,i/32-16)).toList();
            IntStream.range(0,1024).parallel().forEach(i ->
                require(sites.get(1023-i).equals(engine.plan(15-i%32,15-i/32))));
            for (int i=0;i<1024;i++) for(var a : sites.get(i)) {
                reservations++;
                for(int j=Math.max(0,i-66);j<=Math.min(1023,i+66);j++) for(var b:sites.get(j))
                    if (a!=b) require(Math.hypot(a.x()-b.x(),a.z()-b.z())>=a.radius()+b.radius());
            }
            for(int i=0;i<20000;i++) {
                int x=i*7-70000,z=i*13-130000;
                var stand = Succession.stand(seed,x,z,1,0.82,0.03,0,1,8);
                var ridge = Succession.stand(seed,x,z,1,0.82,0.46,1,0.2,16);
                require(stand.retention()>=0 && stand.retention()<=1 && ridge.ceiling()<=2);
                require(stand.moisture()>=ridge.moisture() && ridge.light()>=stand.light());
                if(stand.retention()==0)gaps++;
                if(stand.ceiling()==5)veterans++;
                if(Succession.fungi(seed,x,z,stand)>0)fungi++;
                require(Succession.fungi(seed,x,z,ridge)==0);
                double t=Succession.companion(seed,x,z,0.12,1500,95);
                if(t>=0){require(t<0.79 && (t-0.12)*1500>190);companions++;}
                require(Succession.companion(seed,x,z,0.12,100,95)<0);
                var soil=new Hillslope.Soil(0.3,0.2,2,0.18,0.5,0.7);
                double h=i%512;
                double r=Succession.relief(seed,x,z,h,512,0.4,0,soil,0.65);
                require(Math.abs(r-h)<2 && (h>5 && h<494 || r==h));
                require(Succession.relief(seed,x,z,h,512,1,1,soil,1)==h);
                require(Succession.relief(seed,x,z,h,512,1,0,soil,0)==h);
            }
        }
        require(Succession.energy(0.2,0,0,0,0,0.8,3)>Succession.energy(0.2,0,0,0,1,0.8,3));
        require(companions>0 && veterans>0 && gaps>0 && fungi>0 && reservations>0);
        System.out.printf("PASS 5120 chunks, %d reservations, 100000 probes: %d gap cores, %d veteran-capable, %d fungi, %d pairs%n",
            reservations,gaps,veterans,fungi,companions);
    }
}
