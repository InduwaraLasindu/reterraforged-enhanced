package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.world.level.levelgen.ChunkTerrainBuilder;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import raccoonman.reterraforged.world.worldgen.surface.rule.StrataLast;

@Mixin(ChunkTerrainBuilder.class)
class MixinChunkTerrainBuilder {
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static MaterialRule orderMaterialRules(MaterialRule rule) {
        return StrataLast.apply(rule);
    }
}
