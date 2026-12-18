package at.redi2go.photonics.client;

import at.redi2go.photonics.client.config.PhotonicsConfig;
import at.redi2go.photonics.client.config.PhotonicsConfigWatchThread;
import at.redi2go.photonics.client.config.screen.PhotonicsSettingsScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.api.distmarker.Dist;

/** Forge 1.20.1 entrypoint (replaces the NeoForge 1.21.1 one). Client-only. */
@Mod("photonics")
public class PhotonicNeoForge {
   public PhotonicNeoForge() {
      if (FMLEnvironment.dist != Dist.CLIENT) {
         return;
      }
      PhotonicsConfig.reloadConfig();
      PhotonicsConfigWatchThread.INSTANCE.start();
      ModLoadingContext.get().registerExtensionPoint(
         ConfigScreenHandler.ConfigScreenFactory.class,
         () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new PhotonicsSettingsScreen(parent))
      );
   }
}
