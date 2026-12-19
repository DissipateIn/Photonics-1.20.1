package at.redi2go.photonics.client.rendering.world;

import at.redi2go.photonics.client.Photonics;
import at.redi2go.photonics.client.Raytracer;
import at.redi2go.photonics.client.rendering.opengl.objects.Destructable;
import net.minecraft.client.Minecraft;

public class WorldCompilerThread extends Thread implements Destructable {
   private WorldRegistry worldRegistry;
   private volatile boolean started = false;

   public WorldCompilerThread(WorldRegistry worldRegistry) {
      this.worldRegistry = worldRegistry;
      super.setDaemon(true);
      super.setName("WorldCompilerThread");
   }

   public void ensureRunning() {
      if (!this.started) {
         // Publish the running state before start(): run() may execute immediately.
         this.started = true;
         this.start();
      }
   }

   public void sendStopSignal() {
      this.started = false;
      // Wake the worker if it is in its timed wait so shutdown is not delayed.
      this.interrupt();
   }

   @Override
   public void run() {
      super.run();

      try {
         while (this.started) {
            synchronized (Raytracer.LOCK) {
               if (this.worldRegistry == null) {
                  return;
               }

               try {
                  this.worldRegistry.compileWorld();
               } catch (Exception var7) {
                  var7.printStackTrace();
               }
            }

            synchronized (this) {
               try {
                  this.wait(1000L);
               } catch (InterruptedException var5) {
                  // Re-check the volatile stop flag at the top of the loop.
               }
            }
         }
      } catch (OutOfMemoryError var9) {
         Minecraft.getInstance()
            .execute(
               () -> Photonics.sendStatusMessage(
                     "The RT structure has run out of memory. Consider lowering your render distance & reloading shaders to resolve the problem."
                  )
            );
      } catch (Error | Exception var10) {
         Photonics.error("An error was thrown in the world compiler thread", var10);
      }
   }

   @Override
   public void free() {
      this.sendStopSignal();
      this.worldRegistry = null;
   }
}
