package raccoonman.reterraforged.mixin.cooling;

import java.util.Set;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import raccoonman.reterraforged.world.worldgen.AltitudeCooling;
import raccoonman.reterraforged.world.worldgen.surface.RTFSurfaceSystem;

@Mixin(NoiseBasedChunkGenerator.class)
class MixinNoiseBasedChunkGenerator {
    @WrapMethod(method =
        "buildTerrain(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/server/level/WorldGenRegion;Ljava/util/Set;Lnet/minecraft/world/level/levelgen/NoiseSettings;)Lnet/minecraft/world/level/chunk/ChunkAccess;")
    private ChunkAccess bindTerrainContext(ChunkAccess chunk, Blender blender, RandomState randomState, StructureManager structures, WorldGenRegion region, Set<Holder<Biome>> biomes, NoiseSettings settings, Operation<ChunkAccess> original) {
        float previous = AltitudeCooling.enter(AltitudeCooling.of(randomState));
        RTFSurfaceSystem.BUILDING_CHUNK.set(chunk);
        try {
            return original.call(chunk, blender, randomState, structures, region, biomes, settings);
        } finally {
            RTFSurfaceSystem.BUILDING_CHUNK.remove();
            AltitudeCooling.exit(previous);
        }
    }
}
