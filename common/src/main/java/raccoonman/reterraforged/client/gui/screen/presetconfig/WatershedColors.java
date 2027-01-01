package raccoonman.reterraforged.client.gui.screen.presetconfig;

import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile;
import raccoonman.reterraforged.world.worldgen.wildlands.Relief;

/** Shaded relief from actual neighbouring samples. Forest cover is suitability, not placed blocks. */
final class WatershedColors {
    private WatershedColors() {}

    static int shade(int rgb,double light) {
        int r=Math.clamp(Math.round((rgb>>16&255)*light),0,255);
        int g=Math.clamp(Math.round((rgb>>8&255)*light),0,255);
        int b=Math.clamp(Math.round((rgb&255)*light),0,255);
        return 0xff000000|r<<16|g<<8|b;
    }

    static int color(Tile tile,Heightmap map,Cell cell,int x,int z,int wx,int wz,int zoom,
                     int seed,int snow,int mapTop,RenderMode mode) {
        int scale=map.levels().worldHeight;
        double dx=(tile.lookup(x+1,z).height-tile.lookup(x-1,z).height)*scale/(2.0*zoom);
        double dz=(tile.lookup(x,z+1).height-tile.lookup(x,z-1).height)*scale/(2.0*zoom);
        double slope=Math.hypot(dx,dz);
        double light=.64+.48*(1+.72*dx+.56*dz)/Math.sqrt(1+dx*dx+dz*dz);
        double y=cell.height*scale;
        if(map.levels().scale(cell.height)>mapTop)return 0xffe61ec8;
        if(y<=map.levels().waterY)return shade(0x286388,1-Math.min(.44,(map.levels().waterY-y)*.005));
        if(map.landforms()!=null) {
            var lake=map.landforms().basin(map,wx,wz);
            if(lake.water()>0 && lake.distance(wx,wz)<.90)return 0xff40abc4;
        }
        if(cell.terrain.isRiver() || cell.terrain.isLake() || cell.riverMask<.15F)return 0xff328bac;
        if(mode==RenderMode.RUNOFF && map.landforms()!=null) {
            double q=map.landforms().soil(map,wx,wz).flow();
            int rock=shade(0xc2b599,light);
            return blend(rock,0xff006584,Math.clamp(Math.log1p(q)/2.1,0,1));
        }
        double cover=Relief.stands(seed,wx,wz,true)*Math.clamp(1.7*cell.regionMoisture,0,1)
            *Math.clamp(1.3-slope,0,1)*Math.clamp((snow-y)/42,0,1);
        int land=blend(cell.regionMoisture<.28?0xe3bd79:0xbac479,0x19533e,cover);
        if(mode==RenderMode.FOREST_POTENTIAL)return shade(land,light);
        land=blend(land,0x918b81,Math.clamp(slope-.24,0,1));
        double cold=Math.clamp((.64-cell.regionTemperature)/.16,0,1);
        return shade(blend(land,0xf3f7fa,cold*Math.clamp((y-snow+15)/36,0,1)),light);
    }

    private static int blend(int a,int b,double t) {
        int rgb=0xff000000;
        for(int shift=0;shift<=16;shift+=8)
            rgb|=(int)Math.round((a>>shift&255)*(1-t)+(b>>shift&255)*t)<<shift;
        return rgb;
    }
}
