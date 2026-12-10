package raccoonman.reterraforged.client.gui.screen.presetconfig;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureResources;

final class PreviewTexture implements AutoCloseable {
    private final NativeImage pixels;
    private final TextureResources resources;

    PreviewTexture(String label, int size, FilterMode filter) {
        this.pixels = new NativeImage(size, size, true);
        try {
            this.resources = TextureResources.from2dImage(() -> label, this.pixels,
                RenderSystem.getSamplerCache().getClampToEdge(filter));
        } catch (RuntimeException | Error error) {
            this.pixels.close();
            throw error;
        }
    }

    NativeImage pixels() {
        return this.pixels;
    }

    void upload() {
        this.pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), this.resources.texture());
    }

    void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.blit(this.resources.textureView(), this.resources.sampler(),
            x, y, x + width, y + height, 0, 1, 0, 1);
    }

    @Override
    public void close() {
        try {
            this.resources.close();
        } finally {
            this.pixels.close();
        }
    }
}
