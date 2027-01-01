package raccoonman.reterraforged.platform;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceKey;
public class RegistryUtil {
 public static <T> Registry<T> createRegistry(ResourceKey<Registry<T>> k){return new MappedRegistry<>(k,com.mojang.serialization.Lifecycle.stable());}
}
