package raccoonman.reterraforged.server;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.feature.template.TreePlacementEngine;
import raccoonman.reterraforged.world.worldgen.wildlands.Mosaic;

/** Diagnostics only. Consume already generated survey chunks and the analytical fields.
 * Never call from a world generation worker. */
final class MosaicSurvey {
    final List<String> rows = new ArrayList<>();
    private final GeneratorContext context;
    private final TreePlacementEngine trees;
    private final Cell cell = new Cell();
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    MosaicSurvey(GeneratorContext context, long seed) {
        this.context = context;
        var settings = context.preset.miscellaneous();
        trees = new TreePlacementEngine(seed,settings.treeDensity,settings.forestSpacing,settings.forestClearings,
            settings.forestVariation,settings.oldGrowthRarity,settings.forestEdges,settings.epicScale);
        rows.add("seed,revision,scale,site,x,z,groundY,waterDepth,material,biome,terrain,temperature,moisture,"
            + "flow,cut,deposit,hardness,lee,plantMoisture,canopyPotential");
    }

    void record(ServerLevel level, ChunkAccess chunk, int site, int x, int z, int groundY) {
        var map = context.generator.getHeightmap();
        map.applyColumn(cell.reset(),x,z,true);
        var soil = map.landforms().soil(map,x,z);
        var settings = context.preset.miscellaneous();
        double moisture = Mosaic.moisture(soil,cell.regionMoisture,cell.riverMask,settings.headwaters.rainShadow()*0.01);
        int depth = 0;
        while (groundY+depth+1 < settingsTop() && chunk.getBlockState(pos.set(x,groundY+depth+1,z))
            .getFluidState().is(net.minecraft.tags.FluidTags.WATER)) depth++;
        var block = chunk.getBlockState(pos.set(x,groundY,z)).getBlock();
        var biome = level.getBiome(pos).getRegisteredName();
        rows.add(level.getSeed()+","+settings.headwaters.revision()+","+settings.epicScale+","+site+","+x+","+z+","
            +groundY+","+depth+","+BuiltInRegistries.BLOCK.getKey(block)+","+biome+","+cell.terrain.getName()+","
            +cell.regionTemperature+","+cell.regionMoisture+","+soil.flow()+","+soil.cut()+","+soil.deposit()+","
            +soil.hard()+","+soil.lee()+","+moisture+","+trees.heat(x,z));
    }

    private int settingsTop() {
        return context.preset.world().properties.worldHeight;
    }
}
