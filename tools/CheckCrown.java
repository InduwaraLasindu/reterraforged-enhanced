package raccoonman.reterraforged.world.worldgen.feature.template;
import java.util.*;
public class CheckCrown {
 public static void main(String[] args) {
  for(var s:SculptedCrown.Style.values()){
   int n=0,max=0; Set<Integer> unique=new HashSet<>();
   for(int b=0;b<6;b++)for(int v=0;v<SculptedCrown.VARIANTS;v++){
    int[] a=SculptedCrown.grow(s,b,v);
    if(!Arrays.equals(a,SculptedCrown.grow(s,b,v)))throw new AssertionError();
    var set=new HashMap<Integer,Integer>();
    for(int i:a){int p=i&65535, c=i>>>16;
     if(c>33||set.put(p,c)!=null||Math.abs((p&31)-15)>14||Math.abs((p>>5&31)-15)>14)throw new AssertionError();
    }
    int anchor=15+15*32;
    if(set.getOrDefault(anchor,0)<9)throw new AssertionError();
    var q=new ArrayDeque<Integer>();q.add(anchor);
    var reach=new HashSet<Integer>();
    while(!q.isEmpty()){int p=q.remove();if(!reach.add(p))continue;for(int k:new int[]{1,-1,32,-32,1024,-1024})if(set.containsKey(p+k))q.add(p+k);}
    if(reach.size()!=set.size())throw new AssertionError(s+" "+b+" "+v+" disconnected "+(set.size()-reach.size()));
    unique.add(set.toString().hashCode());max=Math.max(max,a.length);n++;
   }
   System.out.println(s+" "+n+" connected and repeatable, unique "+unique.size()+", largest "+max);
  }
 }
}
