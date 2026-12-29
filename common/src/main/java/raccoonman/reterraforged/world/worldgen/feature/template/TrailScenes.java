package raccoonman.reterraforged.world.worldgen.feature.template;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import raccoonman.reterraforged.world.worldgen.wildlands.*;
import static net.minecraft.world.level.block.Blocks.*;
import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Short, supported arrangements. Validate the entire rotated footprint before writing. */
final class TrailScenes {
    private TrailScenes(){}
    enum Form {
        CAIRN("0,0:rs;1,0:s"),
        OUTCROP("0,0:rrs;-1,0:rs;1,0:r;0,1:rs;1,1:s;0,-1:s"),
        TALUS("0,0:rs;0,1:r;1,1:s;-1,0:s"),
        BREAKWATER("0,0:rs;1,0:r;2,0:s;0,-1:s"),
        DRIFTWOOD("-1,0:w;0,0:w;1,0:w;1,1:s"),
        NURSE_LOG("-1,0:w;0,0:wm;1,0:w;2,0:wm"),
        SNAG("0,0:vvv;1,0:v"),
        MOSS_BANK("0,0:rm;0,1:r;1,0:rm;1,-1:s");
        final Column[] columns;
        Form(String layout) {
            String[] parts=layout.split(";");
            columns=new Column[parts.length];
            for(int i=0;i<parts.length;i++) {
                String[] fields=parts[i].split("[,:]");
                columns[i]=new Column(Integer.parseInt(fields[0]),Integer.parseInt(fields[1]),fields[2]);
            }
        }
    }
    record Column(int x,int z,String stack){}
    private static boolean earth(BlockState s) {
        return s.is(GRASS_BLOCK)||s.is(DIRT)||s.is(COARSE_DIRT)||s.is(PODZOL)||s.is(ROOTED_DIRT)||s.is(MOSS_BLOCK);
    }
    private static boolean rock(BlockState s) {
        return s.is(STONE)||s.is(ANDESITE)||s.is(COBBLESTONE)||s.is(TUFF)||s.is(DEEPSLATE)||s.is(GRAVEL);
    }
    static boolean place(WorldGenRegion world, BlockPos pos, BlockState base, Province province,
                         TrailBiomes.Site site, TrailNetwork.Plan route, double moisture,double grade,int sea,long seed) {
        int x=pos.getX(),z=pos.getZ();
        long salt=hash(seed+4091,x,z);
        double roll=unit(salt,1,2);
        boolean sand=base.is(SAND);
        if(!sand&&!earth(base)&&!rock(base))return false;
        Form form;
        if(route.reserved(x,z) && !route.path(x,z) && !sand)form=Form.CAIRN;
        else if(sand && pos.getY()<=sea+4 && province!=Province.DESERT)
            form=roll<.4?Form.DRIFTWOOD:Form.BREAKWATER;
        else if(rock(base) && grade>.13)
            form=moisture>.61 && roll<.47?Form.MOSS_BANK:roll<.72?Form.TALUS:Form.OUTCROP;
        else if(earth(base) && site!=null && site.cover()==TrailBiomes.Habitat.SCREE)form=Form.OUTCROP;
        else if(earth(base) && (province==Province.WOOD||province==Province.PINE||province==Province.JUNGLE))
            form=roll<.23?Form.SNAG:moisture>.62 && roll<.6?Form.MOSS_BANK:Form.NURSE_LOG;
        else return false;
        int turn=(int)salt&3;
        int dx=turn==0?1:turn==2?-1:0,dz=turn==1?1:turn==3?-1:0;
        var biome=world.getBiome(pos);
        BlockPos[] points=new BlockPos[form.columns.length];
        for(int i=0;i<points.length;i++){
            Column c=form.columns[i];
            BlockPos q=pos.offset(c.x*dx-c.z*dz,0,c.x*dz+c.z*dx);
            if((q.getX()>>4)!=(x>>4)||(q.getZ()>>4)!=(z>>4)||route.path(q.getX(),q.getZ())
                    ||world.isOutsideBuildHeight(q.above(c.stack.length()))|| !world.ensureCanWrite(q)
                    ||!world.getBiome(q).equals(biome))return false;
            var floor=world.getBlockState(q.below());
            if(!(sand?floor.is(SAND):earth(base)?earth(floor):rock(floor))
                    ||!floor.isFaceSturdy(world,q.below(),Direction.UP)
                    ||!world.getBlockState(q.below(2)).isFaceSturdy(world,q.below(2),Direction.UP))return false;
            for(int y=0;y<=c.stack.length();y++)if(!world.isEmptyBlock(q.above(y)))return false;
            points[i]=q;
        }
        Block stone=sand?SANDSTONE:form==Form.MOSS_BANK?MOSSY_COBBLESTONE:site!=null?TrailPalette.of(site).rock():TUFF;
        Block slab=sand?SANDSTONE_SLAB:form==Form.CAIRN?COBBLESTONE_SLAB:ANDESITE_SLAB;
        Block bark=province==Province.PINE?SPRUCE_WOOD:province==Province.JUNGLE?JUNGLE_WOOD:OAK_WOOD;
        for(int i=0;i<points.length;i++){
            String stack=form.columns[i].stack;
            for(int y=0;y<stack.length();y++){
                BlockState s=switch(stack.charAt(y)){
                    case 'w' -> bark.defaultBlockState().setValue(BlockStateProperties.AXIS,dx==0?Direction.Axis.Z:Direction.Axis.X);
                    case 'v' -> bark.defaultBlockState();
                    case 's' -> slab.defaultBlockState();
                    case 'm' -> MOSS_CARPET.defaultBlockState();
                    default -> stone.defaultBlockState();
                };
                world.setBlock(points[i].above(y),s,2);
            }
        }
        return true;
    }
}
