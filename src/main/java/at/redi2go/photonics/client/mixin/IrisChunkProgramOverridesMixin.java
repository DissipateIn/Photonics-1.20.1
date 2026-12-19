package at.redi2go.photonics.client.mixin;

import at.redi2go.photonics.client.Raytracer;
import at.redi2go.photonics.client.VoxelTerrainPrograms;
import me.jellysquid.mods.sodium.client.gl.shader.GlProgram;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import me.jellysquid.mods.sodium.client.render.chunk.vertex.format.ChunkVertexType;
import net.irisshaders.iris.compat.sodium.impl.shader_overrides.IrisChunkProgramOverrides;
import net.irisshaders.iris.compat.sodium.impl.shader_overrides.IrisChunkShaderInterface;
import net.irisshaders.iris.shadows.ShadowRenderingState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Supplies the pack's voxels / shadow-voxels programs for Photonics' extra terrain pass. */
@Mixin(value = {IrisChunkProgramOverrides.class}, remap = false)
public class IrisChunkProgramOverridesMixin {
   // RETURN (not HEAD) so Oculus still performs its reload-counter bookkeeping before we swap the result.
   @Inject(method = "getProgramOverride", at = @At("RETURN"), cancellable = true)
   private void photonics$voxelProgram(
      TerrainRenderPass pass, ChunkVertexType vertexType, CallbackInfoReturnable<GlProgram<IrisChunkShaderInterface>> cir
   ) {
      if (pass == Raytracer.VOXEL) {
         cir.setReturnValue(VoxelTerrainPrograms.get(ShadowRenderingState.areShadowsCurrentlyBeingRendered(), vertexType));
      }
   }

   @Inject(method = "deleteShaders", at = @At("HEAD"))
   private void photonics$deleteVoxelShaders(CallbackInfo ci) {
      VoxelTerrainPrograms.delete();
   }
}
