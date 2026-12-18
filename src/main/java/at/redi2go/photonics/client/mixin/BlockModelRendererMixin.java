package at.redi2go.photonics.client.mixin;

import at.redi2go.photonics.client.BakedQuadExt;
import at.redi2go.photonics.client.BlockBuilder;
import at.redi2go.photonics.client.Raytracer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ModelBlockRenderer.class})
public class BlockModelRendererMixin {
   @Redirect(
      method = {"tesselateBlock"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/Minecraft;useAmbientOcclusion()Z"
      ),
      require = 0
   )
   public boolean useAmbientOcclusion() {
      return Raytracer.isDisabled() ? Minecraft.useAmbientOcclusion() : false;
   }

   @Inject(
      method = {"putQuadData"},
      at = {@At("HEAD")},
      cancellable = true
   )
   public void putQuadData(
      BlockAndTintGetter blockAndTintGetter,
      BlockState blockState,
      BlockPos blockPos,
      VertexConsumer vertexConsumer,
      Pose pose,
      BakedQuad bakedQuad,
      float f,
      float g,
      float h,
      float i,
      int j,
      int k,
      int l,
      int m,
      int n,
      CallbackInfo ci
   ) {
      if (BlockBuilder.IS_BUILDING_BLOCK_BUFFER) {
         if (!((BakedQuadExt)bakedQuad).photonics$shouldBeVoxelized()) {
            ci.cancel();
         }
      }
   }
}
