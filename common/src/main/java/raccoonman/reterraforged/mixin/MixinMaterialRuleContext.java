package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import raccoonman.reterraforged.world.worldgen.surface.StrataColumnContext;

@Mixin(MaterialRuleContext.class)
class MixinMaterialRuleContext implements StrataColumnContext {
    @Unique
    private int reterraforged$columnTop = NO_COLUMN;

    @Override
    public int reterraforged$columnTop() {
        return this.reterraforged$columnTop;
    }

    @Override
    public void reterraforged$setColumnTop(int y) {
        this.reterraforged$columnTop = y;
    }
}
