package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;
import net.minecraft.world.level.WorldGenLevel;
import raccoonman.reterraforged.world.worldgen.feature.template.Woodland;
import raccoonman.reterraforged.world.worldgen.feature.template.ForestDecoration;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.WorldLookup;

@Mixin(ChunkGenerator.class)
class MixinChunkGenerator {

	@WrapMethod(method = "applyBiomeDecoration(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/StructureManager;)V")
	private void reterraforged$woodland(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, Operation<Void> original) {
		ForestDecoration previous = ForestDecoration.begin(level, chunk);
		try {
			original.call(level, chunk, structures);
			Woodland.decorate(level, chunk);
		} finally {
			ForestDecoration.end(previous);
		}
	}

	// the structure starts of a chunk being generated read the tiles (WorldLookup.inStructureGeneration)
	@WrapMethod(method = "createStructuresForSets")
	private ChunkAccess createStructures(List<Holder<StructureSet>> sets, HolderGetter.Provider registryAccess, ChunkGeneratorStructureState structureState, StructureManager structureManager, ChunkAccess chunk, StructureTemplateManager templateManager, ResourceKey<Level> levelKey, Operation<ChunkAccess> original) {
		WorldLookup.beginStructureGeneration();
		try {
			return original.call(sets, registryAccess, structureState, structureManager, chunk, templateManager, levelKey);
		} finally {
			WorldLookup.endStructureGeneration();
		}
	}
}
