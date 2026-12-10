package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.ChunkTerrainBuilder;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import raccoonman.reterraforged.world.worldgen.surface.StrataColumnContext;
import raccoonman.reterraforged.world.worldgen.surface.rule.StrataLast;

@Mixin(ChunkTerrainBuilder.class)
class MixinChunkTerrainBuilder {
    @Shadow
    @Final
    private MaterialRuleContext ruleContext;

    @Inject(method = "fillColumn", at = @At("HEAD"))
    private void captureColumnTop(ChunkAccess chunk, NoiseColumn column, int x, int z,
            CarvingMask.Column carvingMask, Aquifer aquifer, CallbackInfo callback) {
        // 26.4 applies materials while it fills the column, before the chunk heightmap is populated.
        ((StrataColumnContext) (Object) this.ruleContext).reterraforged$setColumnTop(column.topBlockY());
    }

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static MaterialRule orderMaterialRules(MaterialRule rule) {
        return StrataLast.apply(rule);
    }
}
