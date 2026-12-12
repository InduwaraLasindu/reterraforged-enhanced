package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.MouseHandler;

@Mixin(MouseHandler.class)
public interface MousePositionAccessor {
	@Accessor("xpos")
	void reterraforged$setXpos(double value);

	@Accessor("ypos")
	void reterraforged$setYpos(double value);
}
