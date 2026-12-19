package at.redi2go.photonics.client.mixin;

import at.redi2go.photonics.client.Raytracer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Component.Serializer;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge 1.20.1 port: LevelRenderer.renderLevel has the 1.20.1 signature
 * (PoseStack, float, long, boolean, Camera, GameRenderer, LightTexture, Matrix4f) and the chunk layer
 * method is called renderChunkLayer (1.21 renamed it renderSectionLayer and replaced the partial tick with DeltaTracker).
 */
@Mixin({LevelRenderer.class})
public abstract class WorldRendererMixin {
   @Shadow
   @Nullable
   private ClientLevel level;
   @Unique
   private static boolean initialMessageSent = false;

   @Inject(
      method = {"renderLevel"},
      at = {@At("HEAD")}
   )
   public void photonics$captureWorldSnapshot(
      PoseStack poseStack,
      float partialTick,
      long finishNanoTime,
      boolean renderBlockOutline,
      Camera camera,
      GameRenderer gameRenderer,
      LightTexture lightTexture,
      Matrix4f projectionMatrix,
      CallbackInfo ci
   ) {
      if (!Raytracer.isDisabled()) {
         Raytracer.INSTANCE.getRenderDispatcher().captureWorldSnapshot();
      }
   }

   @Inject(
      method = {"renderLevel"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;renderChunkLayer(Lnet/minecraft/client/renderer/RenderType;Lcom/mojang/blaze3d/vertex/PoseStack;DDDLorg/joml/Matrix4f;)V",
         ordinal = 0
      )}
   )
   public void renderSectionLayer0(
      PoseStack poseStack,
      float partialTick,
      long finishNanoTime,
      boolean renderBlockOutline,
      Camera camera,
      GameRenderer gameRenderer,
      LightTexture lightTexture,
      Matrix4f projectionMatrix,
      CallbackInfo ci
   ) {
      if (!Raytracer.isDisabled()) {
         Raytracer.INSTANCE.getMainRenderer().setup();
      }
   }

   @Inject(
      method = {"renderLevel"},
      at = {@At("TAIL")}
   )
   public void renderLevelTail(
      PoseStack poseStack,
      float partialTick,
      long finishNanoTime,
      boolean renderBlockOutline,
      Camera camera,
      GameRenderer gameRenderer,
      LightTexture lightTexture,
      Matrix4f projectionMatrix,
      CallbackInfo ci
   ) {
      if (!Raytracer.isDisabled() && !initialMessageSent && this.level != null) {
         String initialMessage = "[\"\",{\"text\":\"Thank you for trying out \"},{\"text\":\"Photonics\",\"color\":\"red\"},{\"text\":\"!\\nRemember that this is a \"},{\"text\":\"Beta\",\"color\":\"dark_aqua\"},{\"text\":\" version of my raytracing mod, bugs are expected! If you experience a bug, please report them on my Github. Thank you! (I'm using my freetime to develop this mod and it took me 3 years to get to this point, so please be friendly and leave feedback)\\n\\nReminder:\\n- You can enable \"},{\"text\":\"Multi-Threading\",\"color\":\"green\"},{\"text\":\" for increased loading speeds in the mod settings, might break some things, though\\n\\nHave fun!\"}]";
         Component initialMessageText = Serializer.fromJson(initialMessage);
         if (initialMessageText != null) {
            Minecraft.getInstance().gui.getChat().addMessage(initialMessageText);
         }

         initialMessageSent = true;
      }
   }
}
