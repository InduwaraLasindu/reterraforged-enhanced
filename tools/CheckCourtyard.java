package raccoonman.reterraforged.world.worldgen.feature.template;
import java.util.*;
class CheckCourtyard {
    public static void main(String[] args) {
        Random random=new Random(20261013);
        int built=0;
        for(int t=0;t<5000;t++){
            int[][] h=new int[16][16];
            for(int u=1;u<=14;u++)for(int v=1;v<=14;v++)h[u][v]=80-random.nextInt(3);
            if(t%20==0)for(int u=1;u<=14;u++)h[u][14]=78;
            Courtyard a=Courtyard.plan(h,80,t%3==0,t%5==0,t%7==0);
            if(a==null){if(t%20!=0)for(int u=1;u<=14;u++)if(h[u][14]>78)throw new AssertionError();continue;}
            built++;
            Courtyard b=Courtyard.plan(h,80,t%3==0,t%5==0,t%7==0);
            if(!Arrays.equals(a.wear,b.wear))throw new AssertionError();
            Set<Integer> seen=new HashSet<>();
            var q=new ArrayDeque<Integer>();
            q.add(Courtyard.key(6,10));
            while(!q.isEmpty()){
                int p=q.removeFirst();
                if(!seen.add(p))continue;
                if(a.uses[p]!=Courtyard.Zone.NONE)continue;
                for(int d:new int[]{1,-1,16,-16})if(a.wear[p+d]>0&&Math.abs(a.grades[p]-a.grades[p+d])<=1)q.add(p+d);
            }
            boolean exit=false;
            for(int i=0;i<256;i++)if(a.wear[i]>0){
                if(!seen.contains(i))throw new AssertionError("unreachable");
                if(i/16==14)exit=true;
            }
            if(!exit)throw new AssertionError();
        }
        System.out.println("5000 deterministic yard plans, "+built+" accessible, "+(5000-built)+" rejected");
    }
}
