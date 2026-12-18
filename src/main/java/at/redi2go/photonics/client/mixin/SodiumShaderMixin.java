package at.redi2go.photonics.client.mixin;

import java.util.List;
import java.util.function.Supplier;
import me.jellysquid.mods.sodium.client.render.chunk.shader.ShaderBindingContext;
import net.irisshaders.iris.gl.blending.BlendModeOverride;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.pipeline.programs.SodiumShader;
import net.irisshaders.iris.pipeline.programs.SodiumPrograms.Pass;
import net.irisshaders.iris.uniforms.custom.CustomUniforms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {SodiumShader.class},
   remap = false
)
public class SodiumShaderMixin {
   @Shadow
   private boolean isShadowPass;

   @Inject(
      method = {"<init>"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/irisshaders/iris/pipeline/programs/SodiumShader;buildUniforms(Lnet/irisshaders/iris/pipeline/programs/SodiumPrograms$Pass;ILnet/irisshaders/iris/uniforms/custom/CustomUniforms;)Lnet/irisshaders/iris/gl/program/ProgramUniforms;"
      )}
   )
   public void buildUniforms(
      IrisRenderingPipeline pipeline,
      Pass pass,
      ShaderBindingContext context,
      int handle,
      BlendModeOverride blendModeOverride,
      List bufferBlendOverrides,
      CustomUniforms customUniforms,
      Supplier flipState,
      float alphaTest,
      boolean containsTessellation,
      CallbackInfo ci
   ) {
      this.isShadowPass = this.isShadowPass | pass == Pass.valueOf("SHADOW_VOXELS");
   }
}
