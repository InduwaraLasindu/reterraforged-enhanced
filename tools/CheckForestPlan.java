package raccoonman.reterraforged.world.worldgen.feature.template;

import java.util.Arrays;
import java.util.stream.IntStream;

public class CheckForestPlan {
    static long sample(int i) {
        int band = i % 5;
        var engine = new TreePlacementEngine(new long[]{0,-1,20261013,Long.MAX_VALUE,-987654321}[band],
            0.25 + band * 0.43,25*band,100-25*band,80,60,true,1+i%10);
        int x = i%128 - 64, z = i/128 - 64;
        long h = 1;
        for (var s : engine.plan(x,z)) {
            h = h*31 + s.hashCode();
            if ((s.x()>>4)!=x || (s.z()>>4)!=z) throw new AssertionError("foreign anchor");
        }
        return h;
    }

    public static void main(String[] args) {
        long[] expected = IntStream.range(0,16384).mapToLong(CheckForestPlan::sample).toArray();
        IntStream.range(0,expected.length).parallel().forEach(i->{
            int j = expected.length-1-i;
            if(sample(j)!=expected[j]) throw new AssertionError("Order dependence");
        });
        if (Arrays.hashCode(expected) != -95697264) throw new AssertionError("Reservation drift");
        var meter = (com.sun.management.ThreadMXBean)java.lang.management.ManagementFactory.getThreadMXBean();
        long[] bytes = new long[7], time = new long[7];
        for(int i=0;i<7;i++){
            long before=meter.getCurrentThreadAllocatedBytes(), start=System.nanoTime();
            for(int j=0;j<expected.length;j++) if(sample(j)!=expected[j]) throw new AssertionError();
            time[i]=System.nanoTime()-start;
            bytes[i]=meter.getCurrentThreadAllocatedBytes()-before;
        }
        Arrays.sort(time);
        Arrays.sort(bytes);
        System.out.printf("hash %d median %.2f ms, %d bytes%n", Arrays.hashCode(expected),time[3]/1e6,bytes[3]);
    }
}
