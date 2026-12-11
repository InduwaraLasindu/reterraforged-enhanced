package raccoonman.reterraforged.mixin.seedgen;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.biome.Biome;

// SeedGen resolves the client biome for its colours. DH 3.3.3 then looks up that
// object by identity in the server level, which can have a distinct copy of it.
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.common.wrappers.block.BiomeWrapper", remap = false)
abstract class MixinDhBiomeWrapper {
	@Shadow @Final public Holder<Biome> biome;

	@ModifyVariable(method = "serialize", at = @At("STORE"), ordinal = 0, require = 0)
	private Identifier reterraforged$resolveBiome(Identifier id, @Local RegistryAccess registries) {
		if (id != null || biome == null) return id;
		// Only recover keys that actually exist in the destination level.
		var key = biome.unwrapKey().orElse(null);
		if (key == null || registries.lookupOrThrow(Registries.BIOME).get(key).isEmpty()) return null;
		return key.identifier();
	}
}
