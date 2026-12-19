package at.redi2go.photonics.client.mixin;

import at.redi2go.photonics.client.BlockRendererExt;
import at.redi2go.photonics.client.Raytracer;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.compile.buffers.ChunkModelBuilder;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.material.Material;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   value = {BlockRenderer.class},
   remap = false
)
public class BlockRendererMixin implements BlockRendererExt {
   @Unique
   private boolean renderingVoxelBlock = false;

   @Redirect(
      method = {"renderModel"},
      at = @At(
         value = "INVOKE",
         target = "Lme/jellysquid/mods/sodium/client/render/chunk/compile/ChunkBuildBuffers;get(Lme/jellysquid/mods/sodium/client/render/chunk/terrain/material/Material;)Lme/jellysquid/mods/sodium/client/render/chunk/compile/buffers/ChunkModelBuilder;"
      )
   )
   public ChunkModelBuilder get(ChunkBuildBuffers instance, Material material) {
      return !this.renderingVoxelBlock ? instance.get(material) : instance.get(Raytracer.VOXEL);
   }

   @Override
   public boolean photonics$isRenderingVoxelBlock() {
      return this.renderingVoxelBlock;
   }

   @Override
   public void photonics$setRenderingVoxelBlock(boolean renderingVoxelBlock) {
      this.renderingVoxelBlock = renderingVoxelBlock;
   }
}
