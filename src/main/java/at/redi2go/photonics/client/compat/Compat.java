package at.redi2go.photonics.client.compat;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.IntSupplier;
import java.util.function.Consumer;
import net.irisshaders.iris.gl.sampler.GlSampler;
import net.irisshaders.iris.gl.sampler.SamplerHolder;
import net.irisshaders.iris.gl.texture.TextureType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.PreparableReloadListener.PreparationBarrier;
import net.minecraft.util.Unit;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class Compat {
   private Compat() {
   }

   public static boolean isKeyDown(Window var0, int var1) {
      return InputConstants.isKeyDown(var0.getWindow(), var1);
   }

   public static void bindFb(RenderTarget var0) {
      GlStateManager._glBindFramebuffer(36160, var0.frameBufferId);
   }

   public static boolean addDynamic(SamplerHolder var0, IntSupplier var1, GlSampler var2, String[] var3) {
      return var0.addDynamicSampler(TextureType.TEXTURE_2D, var1, var2, var3);
   }

   public static ItemStack slotItem(Inventory var0, EquipmentSlot var1) {
      return var0.player.getItemBySlot(var1);
   }

   public static PreparableReloadListener listener(final Runnable var0) {
      return listener(resourceManager -> var0.run());
   }

   public static PreparableReloadListener listener(final Consumer<ResourceManager> var0) {
      return new PreparableReloadListener() {
         public CompletableFuture<Void> reload(
            PreparationBarrier var1, ResourceManager var2, ProfilerFiller var3, ProfilerFiller var4, Executor var5, Executor var6
         ) {
            return var1.wait(Unit.INSTANCE).thenRunAsync(() -> var0.accept(var2), var6);
         }
      };
   }
}
