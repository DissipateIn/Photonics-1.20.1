package at.redi2go.photonics.client.mixin;

import at.redi2go.photonics.client.Raytracer;
import java.util.Map;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockElementRotation;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({BlockElement.class})
public class ModelElementMixin {
   @Mutable
   @Final
   @Shadow
   public Map<Direction, BlockElementFace> faces;

   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")}
   )
   private void init(Vector3f from, Vector3f to, Map<Direction, BlockElementFace> faces, BlockElementRotation blockElementRotation, boolean bl, CallbackInfo ci) {
      Raytracer.filterDoubleFaces(faces, new Vector3f(from.x, from.y, from.z), new Vector3f(to.x, to.y, to.z));
   }
}
