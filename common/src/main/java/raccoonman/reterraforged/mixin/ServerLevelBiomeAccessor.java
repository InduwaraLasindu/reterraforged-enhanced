package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.BiomeManager;

@Mixin(ServerLevel.class)
public interface ServerLevelBiomeAccessor {
    @Accessor("uncachedBiomeResolver")
    BiomeManager reterraforged$uncachedBiomeResolver();
}
