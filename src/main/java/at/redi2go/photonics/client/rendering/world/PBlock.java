package at.redi2go.photonics.client.rendering.world;

import at.redi2go.photonics.client.rendering.schematics.Schematic;
import at.redi2go.photonics.client.rendering.schematics.SchematicAlgorithms;
import at.redi2go.photonics.client.rendering.util.BufferUtils;
import at.redi2go.photonics.client.rendering.world.buffer.MemoryManager;
import at.redi2go.photonics.client.rendering.world.buffer.MemoryOwner;
import at.redi2go.photonics.client.rendering.world.buffer.MemoryRegion;
import java.nio.IntBuffer;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.joml.Vector3f;

public class PBlock implements MemoryOwner {
   public static final AtomicInteger numAllocated = new AtomicInteger();
   public final int blockId;
   public volatile int emissionColor;
   private volatile Supplier<Schematic> compiledSchematicSupplier;
   private volatile MemoryRegion blockMemory;
   private final AtomicInteger timesUsed = new AtomicInteger();
   private volatile boolean needsUpdate = false;
   public volatile boolean canOcclude = false;
   public static final int BLOCK_SIZE = 16;
   public static final int INT_SIZE = 4;
   public static final int SCHEMATIC_SIZE = 16384;
   public static int BYTE_SIZE = 16392;

   public PBlock(int blockId, Supplier<Schematic> compiledSchematicSupplier) {
      Objects.requireNonNull(compiledSchematicSupplier, "compiledSchematicSupplier must not be null");
      this.blockId = blockId;
      this.compiledSchematicSupplier = compiledSchematicSupplier;
   }

   public boolean needsUpdate() {
      return this.needsUpdate;
   }

   public boolean isUsed() {
      return this.timesUsed.get() > 0;
   }

   public void changeTimesUsed(int delta) {
      this.timesUsed.updateAndGet(count -> Math.max(0, count + delta));
   }

   public boolean isAllocated() {
      return this.blockMemory != null;
   }

   @Override
   public synchronized void allocate(MemoryManager memoryManager) {
      if (this.blockMemory == null) {
         this.blockMemory = memoryManager.allocate(this.getSize());
         this.needsUpdate = true;
         numAllocated.incrementAndGet();
      }
   }

   @Override
   public synchronized void free(MemoryManager memoryManager) {
      MemoryRegion current = this.blockMemory;
      if (current != null) {
         memoryManager.free(current);
         this.needsUpdate = true;
         this.blockMemory = null;
         numAllocated.updateAndGet(count -> Math.max(0, count - 1));
      }
   }

   @Override
   public synchronized boolean update(MemoryManager memoryManager) {
      MemoryRegion currentMemory = this.blockMemory;
      if (!this.needsUpdate || currentMemory == null) {
         return false;
      }

      this.needsUpdate = false;
      Schematic schematic;
      if (this.compiledSchematicSupplier != null) {
         schematic = this.compiledSchematicSupplier.get();
         this.canOcclude = SchematicAlgorithms.canOcclude(schematic);
         this.compiledSchematicSupplier = null;
      } else {
         schematic = null;
      }

      IntBuffer buffer = currentMemory.getBuffer().asIntBuffer();
      buffer.position(0);
      buffer.put(this.blockId);
      buffer.put(this.emissionColor);
      if (schematic != null) {
         buffer.put(schematic.getData());
      }

      // This is safe while holding the owner monitor: upload() never acquires
      // an owner monitor while it holds the memory-manager monitor.
      memoryManager.queueUploadPriority(this);
      return true;
   }

   @Override
   public void afterUpload() {
   }

   @Override
   public int getSize() {
      return BYTE_SIZE;
   }

   @Override
   public MemoryRegion getMemory() {
      return this.blockMemory;
   }

   public int getIndex() {
      MemoryRegion memory = this.blockMemory;
      return memory.begin / (BYTE_SIZE / 8191);
   }

   public synchronized void setCompiledSchematicSupplier(Supplier<Schematic> compiledSchematicSupplier) {
      this.compiledSchematicSupplier = compiledSchematicSupplier;
      this.needsUpdate = true;
   }

   public synchronized void setEmissionColor(Vector3f color) {
      int[] bytes = BufferUtils.packUnorm4x8(color.x, color.y, color.z, 0.0F);
      this.emissionColor = bytes[0] | bytes[1] << 8 | bytes[2] << 16;
      this.needsUpdate = true;
   }
}
