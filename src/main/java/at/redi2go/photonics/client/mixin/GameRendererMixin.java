package at.redi2go.photonics.client.mixin;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import java.util.Map;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public class GameRendererMixin {
   @Inject(
      method = {"reloadShaders"},
      at = {@At("TAIL")}
   )
   public void loadShaders(ResourceProvider resourceProvider, CallbackInfo ci) {
      try {
         Map<String, ShaderInstance> shaders = ((GameRendererAccessor)this).getShaders();
         ShaderInstance schematic6 = new ShaderInstance(resourceProvider, "schematic6", DefaultVertexFormat.BLOCK);
         shaders.put("schematic6", schematic6);
         ShaderInstance schematic7 = new ShaderInstance(resourceProvider, "schematic7", DefaultVertexFormat.BLOCK);
         shaders.put("schematic7", schematic7);
      } catch (IOException var6) {
         throw new RuntimeException(var6);
      }
   }
}
