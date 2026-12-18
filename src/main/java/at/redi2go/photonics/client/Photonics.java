package at.redi2go.photonics.client;

import at.redi2go.photonics.client.compat.SemVer;
import java.nio.file.Path;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Photonics {
   public static final SemVer VERSION = new SemVer(0, 3, 4);
   public static final String MOD_ID = "photonics";
   public static String MOD_VERSION = "0.3.4";
   public static final Path CONFIG_PATH = FMLPaths.CONFIGDIR.get().resolve("photonics.json");
   public static final String DEFAULT_CONFIG_PATH = "assets/photonics/default_config.json";
   private static final Logger LOGGER = LoggerFactory.getLogger("Photonics");

   public static void info(String var0, Object... var1) {
      LOGGER.info(var0, var1);
   }

   public static void warn(String var0, Object... var1) {
      LOGGER.warn(var0, var1);
   }

   public static void error(Exception var0) {
      LOGGER.error("Photonics reported an error:", var0);
   }

   public static void error(String var0, Throwable var1) {
      LOGGER.error(var0, var1);
   }

   public static void sendStatusMessage(String var0) {
      LOGGER.info(var0);
   }
}
