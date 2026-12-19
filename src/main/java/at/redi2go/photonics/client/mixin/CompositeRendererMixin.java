package at.redi2go.photonics.client.mixin;

import at.redi2go.photonics.client.CompositeRendererExt;
import at.redi2go.photonics.client.Raytracer;
import at.redi2go.photonics.client.rendering.opengl.rendering.PhotonicsShader;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.irisshaders.iris.gl.program.ComputeProgram;
import net.irisshaders.iris.gl.program.Program;
import net.irisshaders.iris.pathways.FullScreenQuadRenderer;
import net.irisshaders.iris.pipeline.CompositeRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {CompositeRenderer.class},
   remap = false
)
public class CompositeRendererMixin implements CompositeRendererExt {
   @Unique
   private List<PhotonicsShader> photonicsShaders = null;
   @Unique
   private int programId = -1;

   @WrapOperation(
      method = {"renderAll"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/irisshaders/iris/gl/program/ComputeProgram;use()V"
      )}
   )
   public void useCompute(ComputeProgram instance, Operation<Void> original) {
      Raytracer.bindBuffers(instance.getProgramId());
      original.call(new Object[]{instance});
   }

   @WrapOperation(
      method = {"renderAll"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/irisshaders/iris/gl/program/Program;use()V"
      )}
   )
   public void use(Program instance, Operation<Void> original) {
      this.programId = instance.getProgramId();
      original.call(new Object[]{instance});
   }

   @WrapOperation(
      method = {"renderAll"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/irisshaders/iris/pathways/FullScreenQuadRenderer;renderQuad()V"
      )}
   )
   public void use(FullScreenQuadRenderer var1, Operation var2, @Local(ordinal = 0) int var3) {
      Raytracer.bindBuffers(this.programId);
      if (this.photonicsShaders != null && this.programId > 0
         && var3 >= 0 && var3 < this.photonicsShaders.size()) {
         PhotonicsShader shader = this.photonicsShaders.get(var3);
         if (shader != null) {
            shader.bindFramebuffer();
         }
         if (Raytracer.CURRENT_FRAMEBUFFER != null) {
            Raytracer.CURRENT_FRAMEBUFFER.bind();
         }
      }

      var2.call(new Object[]{var1});
      if (Raytracer.CURRENT_FRAMEBUFFER != null) {
         Raytracer.CURRENT_FRAMEBUFFER.unbind();
         Raytracer.CURRENT_FRAMEBUFFER = null;
      }
   }

   @Override
   public List<PhotonicsShader> photonics$getPhotonicsShaders() {
      return this.photonicsShaders;
   }

   @Override
   public void photonics$setPhotonicsShaders(List<PhotonicsShader> photonicsShaders) {
      this.photonicsShaders = photonicsShaders;
   }
}
