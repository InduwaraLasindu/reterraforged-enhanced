package raccoonman.reterraforged.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import raccoonman.reterraforged.world.worldgen.wildlands.TrailCooling;

@Mixin(ServerLevel.class)
abstract class MixinTrailCooling {
    @Inject(method="tickBlock", at=@At("HEAD"))
    private void reterraforged$cool(BlockPos pos, Block block, CallbackInfo ci) {
        TrailCooling.cool((ServerLevel)(Object)this,pos,block);
    }
}
