package raccoonman.reterraforged.world.worldgen.wildlands;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.RTFRandomState;
import static net.minecraft.world.level.block.Blocks.*;

/** Vanilla lava runs fluid ticks. Only our marked sources receive a scheduled block tick. */
public final class TrailCooling {
    private TrailCooling() {}
    public static void schedule(WorldGenRegion world,ChunkAccess chunk,GeneratorContext ctx) {
        if(ctx==null)return;
        var map=ctx.generator.getHeightmap();
        var field=map.landforms().caldera;
        if(field==null)return;
        var cp=chunk.getPos();
        var vent=field.at(map,cp.getBlockX(8),cp.getBlockZ(8));
        if(vent==null || vent.distance(cp.getBlockX(8),cp.getBlockZ(8))>.66)return;
        for(int z=0;z<16;z++)for(int x=0;x<16;x++){
            int bx=cp.getBlockX(x), bz=cp.getBlockZ(z);
            double r=vent.distance(bx,bz);
            if(!active(vent,bx,bz,r))continue;
            int y=chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG,x,z);
            BlockPos p=new BlockPos(bx,y,bz);
            if (chunk.getBlockState(p).is(MAGMA_BLOCK) && chunk.getBlockState(p.below()).is(COBBLED_DEEPSLATE)) {
                world.setBlock(p,LAVA.defaultBlockState(),2);
                world.scheduleTick(p,net.minecraft.world.level.material.Fluids.LAVA,30);
                world.scheduleTick(p,LAVA,delay(r,Field.unit(vent.salt(),bx,bz)));
                if (r>.19 && r<.26 && !world.isOutsideBuildHeight(p.above(3))
                        && world.isEmptyBlock(p.above()) && world.isEmptyBlock(p.above(2))
                        && world.isEmptyBlock(p.above(3))) {
                    // Only bridge a channel from a real abutment inside this chunk.
                    BlockPos roof=p.above(2);
                    for (var side:net.minecraft.core.Direction.Plane.HORIZONTAL) {
                        BlockPos bank=roof.relative(side);
                        if ((bank.getX()>>4)!=cp.x() || (bank.getZ()>>4)!=cp.z()) continue;
                        var wall=world.getBlockState(bank);
                        if (wall.is(DEEPSLATE) || wall.is(COBBLED_DEEPSLATE) || wall.is(BASALT)) {
                            world.setBlock(roof,DEEPSLATE.defaultBlockState(),2);
                            break;
                        }
                    }
                }
            }
        }
    }

    static int delay(double r,double jitter) {
        return 480+(int)(2200*(.63-r)+420*jitter);
    }
    static boolean active(Caldera.Vent vent,int x,int z,double r) {
        return r>=.155 && r<.58 && vent.run(x,z,r)<1.32;
    }
    static Block cooled(double r,double grain) {
        if(r<.24)return grain<.64 ? OBSIDIAN : DEEPSLATE;
        if(r<.39)return grain<.65 ? DEEPSLATE : COBBLED_DEEPSLATE;
        return grain<.50 ? COBBLESTONE : STONE;
    }
    public static void cool(ServerLevel level,BlockPos pos,Block scheduled) {
        if (scheduled!=LAVA || level.dimension()!=Level.OVERWORLD
                || !((Object)level.getChunkSource().randomState() instanceof RTFRandomState state)) return;
        var ctx=state.generatorContext();
        if(ctx==null || !ctx.preset.miscellaneous().headwaters.trails())return;
        var block=level.getBlockState(pos);
        if (!block.is(LAVA) || !block.getFluidState().isSource()
                || !level.getBlockState(pos.below()).is(COBBLED_DEEPSLATE))return;
        var map=ctx.generator.getHeightmap();
        int x=pos.getX(),z=pos.getZ();
        var vent=map.landforms().caldera.at(map,x,z);
        if(vent==null)return;
        double r=vent.distance(x,z);
        if(active(vent,x,z,r))level.setBlock(pos,cooled(r,Field.unit(vent.salt()+92,x,z)).defaultBlockState(),3);
    }
}
