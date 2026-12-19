package at.redi2go.photonics.client.mixin;

import at.redi2go.photonics.client.BlockBuilder;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({VertexBuffer.class})
public class VertexBufferMixin {
   @Inject(
      method = {"_drawWithShader"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/ShaderInstance;apply()V",
         shift = Shift.BEFORE
      )}
   )
   public void drawInternal(Matrix4f viewMatrix, Matrix4f projectionMatrix, ShaderInstance program, CallbackInfo ci) {
      Uniform renderIndex = program.getUniform("RenderIndex");
      if (renderIndex != null) {
         renderIndex.set(BlockBuilder.RENDER_INDEX);
      }
   }
}
