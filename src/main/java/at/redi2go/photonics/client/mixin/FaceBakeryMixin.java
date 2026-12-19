package at.redi2go.photonics.client.mixin;

import at.redi2go.photonics.client.BakedQuadExt;
import at.redi2go.photonics.client.BlockElementFaceExt;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockElementRotation;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({FaceBakery.class})
public class FaceBakeryMixin {
   @Inject(
      method = {"bakeQuad"},
      at = {@At("RETURN")}
   )
   private void bakeQuad(
      Vector3f vector3f,
      Vector3f vector3f2,
      BlockElementFace blockElementFace,
      TextureAtlasSprite textureAtlasSprite,
      Direction direction,
      ModelState modelState,
      BlockElementRotation blockElementRotation,
      boolean bl,
      ResourceLocation modelLocation,
      CallbackInfoReturnable<BakedQuad> cir
   ) {
      BakedQuad bakedQuad = cir.getReturnValue();
      if (bakedQuad == null) {
         return;
      }
      boolean shouldBeVoxelized = ((BlockElementFaceExt)blockElementFace).photonics$shouldBeVoxelized();
      ((BakedQuadExt)bakedQuad).photonics$setShouldBeVoxelized(shouldBeVoxelized);
   }
}
