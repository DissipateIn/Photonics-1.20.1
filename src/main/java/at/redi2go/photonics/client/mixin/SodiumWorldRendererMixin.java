package at.redi2go.photonics.client.mixin;

import at.redi2go.photonics.client.Raytracer;
import me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {SodiumWorldRenderer.class},
   remap = false
)
public class SodiumWorldRendererMixin {
   @Shadow(
      remap = false
   )
   private RenderSectionManager renderSectionManager;

   @Inject(
      method = {"drawChunkLayer"},
      at = {@At("HEAD")}
   )
   public void drawChunkLayer(RenderType renderLayer, PoseStack matrixStack, double x, double y, double z, CallbackInfo ci) {
      // Embeddium 0.3.x takes a PoseStack and builds the ChunkRenderMatrices itself.
      // Do not schedule the custom terrain pass when Photonics is inactive or
      // before Embeddium has finished creating its section manager.
      if (!Raytracer.isDisabled() && this.renderSectionManager != null && renderLayer == RenderType.solid()) {
         this.renderSectionManager.renderLayer(ChunkRenderMatrices.from(matrixStack), Raytracer.VOXEL, x, y, z);
      }
   }
}
