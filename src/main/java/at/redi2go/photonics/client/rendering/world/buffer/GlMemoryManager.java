package at.redi2go.photonics.client.rendering.world.buffer;

import com.mojang.blaze3d.systems.RenderSystem;

import at.redi2go.photonics.client.rendering.opengl.objects.GlTarget;
import at.redi2go.photonics.client.rendering.util.BufferUtils;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL43;

public class GlMemoryManager implements MemoryManager {
   private volatile int id;
   private final GlTarget target;
   private final boolean staticData;
   private final String name;
   private final ByteBuffer buffer;
   public int index = 0;
   private volatile int uploadBatchSize = Integer.MAX_VALUE;
   private final Deque<MemoryOwner> uploadQueue = new ConcurrentLinkedDeque<>();
   public final Queue<MemoryRegion> unusedBuffers = new ConcurrentLinkedQueue<>();

   public GlMemoryManager(GlTarget target, String name, int byteSize, boolean staticData) {
      this.target = target;
      this.name = name;
      this.staticData = staticData;
      this.buffer = BufferUtils.createByteBuffer(byteSize);
   }

   private boolean isOpen() {
      return this.id != -1;
   }

   @Override
   public synchronized MemoryRegion allocate(int byteSize) {
      this.ensureOpen();
      Iterator<MemoryRegion> memoryIterator = this.unusedBuffers.iterator();

      while (memoryIterator.hasNext()) {
         MemoryRegion region = memoryIterator.next();
         if (region.end - region.begin == byteSize) {
            memoryIterator.remove();
            region.generation++;
            region.allocated = true;
            return region;
         }
      }

      int begin = this.index;
      int end = this.index + byteSize;
      if (end > this.buffer.capacity()) {
         throw new OutOfMemoryError("Could not allocate " + byteSize + " bytes");
      } else {
         this.index += byteSize;
         return new MemoryRegion(this.buffer.slice(begin, end - begin).order(this.buffer.order()), begin, end);
      }
   }

   public synchronized MemoryManager allocateRegion(int byteSize) {
      return new GlMemoryManager.BufferRegion(this.allocate(byteSize));
   }

   public synchronized void bind(int program, int blockIndex, int bindingPointIndex) {
      this.ensureAllocated();
      GL30.glBindBufferBase(this.target.target, bindingPointIndex, this.id);
      if (this.target == GlTarget.SSBO) {
         GL43.glShaderStorageBlockBinding(program, blockIndex, bindingPointIndex);
      } else if (this.target == GlTarget.UBO) {
         GL31.glUniformBlockBinding(program, blockIndex, bindingPointIndex);
      }
   }

   @Nullable
   public synchronized GlProgramBuffer findInProgram(int program) {
      this.ensureAllocated();

      int blockIndex = switch (this.target) {
         case SSBO -> GL43.glGetProgramResourceIndex(program, 37606, this.name);
         case UBO -> GL31.glGetUniformBlockIndex(program, this.name);
      };
      return blockIndex == -1 ? null : new GlMemoryManager.FoundBuffer(program, blockIndex);
   }

   /**
    * Copies owner data without holding the manager monitor, then submits those
    * immutable copies on the calling (render) thread. This method never acquires
    * an owner monitor while it holds the manager monitor, so owner updates can
    * safely queue work while holding their own monitor.
    */
   @Override
   public boolean upload() {
      RenderSystem.assertOnRenderThread();
      List<MemoryOwner> owners = new ArrayList<>();
      synchronized (this) {
         if (!this.isOpen()) {
            return true;
         }

         int count = Math.max(0, this.uploadBatchSize);
         for (int i = 0; i < count; i++) {
            MemoryOwner owner = this.uploadQueue.pollFirst();
            if (owner == null) {
               break;
            }
            owners.add(owner);
         }
      }

      List<UploadSnapshot> snapshots = new ArrayList<>(owners.size());
      for (MemoryOwner owner : owners) {
         synchronized (owner) {
            MemoryRegion region = owner.getMemory();
            if (region == null || !region.isValid()) {
               continue;
            }

            ByteBuffer source = region.getBuffer();
            source.clear();
            ByteBuffer copy = ByteBuffer.allocateDirect(source.remaining()).order(source.order());
            copy.put(source);
            copy.flip();
            snapshots.add(new UploadSnapshot(owner, region, region.generation, copy));
         }
      }

      boolean[] uploaded = new boolean[snapshots.size()];
      if (!snapshots.isEmpty()) {
         synchronized (this) {
            if (this.isOpen()) {
               this.ensureAllocated();
               GL15.glBindBuffer(this.target.target, this.id);
               try {
                  for (int i = 0; i < snapshots.size(); i++) {
                     UploadSnapshot snapshot = snapshots.get(i);
                     MemoryRegion region = snapshot.region;
                     // Allocation/free/reuse is serialized by this manager monitor.
                     if (region.isValid() && region.generation == snapshot.generation) {
                        GL15.glBufferSubData(this.target.target, (long)region.begin, snapshot.data);
                        uploaded[i] = true;
                     }
                  }
               } finally {
                  GL15.glBindBuffer(this.target.target, 0);
               }
            }
         }
      }

      // Preserve the owner-side callback lock without nesting it under the manager lock.
      for (int i = 0; i < snapshots.size(); i++) {
         if (uploaded[i]) {
            UploadSnapshot snapshot = snapshots.get(i);
            synchronized (snapshot.owner) {
               if (snapshot.owner.getMemory() == snapshot.region
                  && snapshot.region.isValid()
                  && snapshot.region.generation == snapshot.generation) {
                  snapshot.owner.afterUpload();
               }
            }
         }
      }

      synchronized (this) {
         return this.uploadQueue.isEmpty();
      }
   }

   public synchronized void download(Consumer<ByteBuffer> downloadContext) {
      RenderSystem.assertOnRenderThread();
      this.ensureAllocated();
      GL15.glBindBuffer(this.target.target, this.id);
      ByteBuffer downloadedBuffer = GL15.glMapBuffer(this.target.target, 35002, null);
      downloadContext.accept(downloadedBuffer);
      GL15.glUnmapBuffer(this.target.target);
      GL15.glBindBuffer(this.target.target, 0);
   }

   @Override
   public synchronized void queueUpload(MemoryOwner memoryOwner) {
      if (memoryOwner == null) {
         System.err.println("Trying to upload null?");
      } else if (this.isOpen()) {
         this.uploadQueue.addLast(memoryOwner);
      }
   }

   @Override
   public synchronized void queueUploadPriority(MemoryOwner memoryOwner) {
      if (memoryOwner == null) {
         System.err.println("Trying to upload null?");
      } else if (this.isOpen()) {
         this.uploadQueue.addFirst(memoryOwner);
      }
   }

   @Override
   public synchronized void free(MemoryRegion memoryRegion) {
      if (this.isOpen() && memoryRegion != null && memoryRegion.allocated) {
         memoryRegion.allocated = false;
         memoryRegion.generation++;
         this.unusedBuffers.add(memoryRegion);
      }
   }

   private void ensureOpen() {
      if (!this.isOpen()) {
         throw new IllegalStateException("Memory manager '" + this.name + "' has been freed");
      }
   }

   private synchronized void ensureAllocated() {
      RenderSystem.assertOnRenderThread();
      this.ensureOpen();
      if (this.id == 0) {
         this.id = GL15.glGenBuffers();
         GL15.glBindBuffer(this.target.target, this.id);
         GL15.glBufferData(this.target.target, (long)this.buffer.capacity(), this.staticData ? '裤' : '裨');
         GL15.glBindBuffer(this.target.target, 0);
      }
   }

   public synchronized void setUploadBatchSize(int uploadBatchSize) {
      this.uploadBatchSize = uploadBatchSize;
   }

   @Override
   public int getCapacity() {
      return this.buffer.capacity();
   }

   @Override
   public synchronized void free() {
      RenderSystem.assertOnRenderThread();
      if (this.id > 0) {
         GL15.glDeleteBuffers(this.id);
      }
      this.id = -1;
      // Pending owners belong to the old GPU allocation and must not survive disposal.
      this.uploadQueue.clear();
      this.unusedBuffers.clear();
   }

   public int findInProgramIndex(int var1) {
      GlProgramBuffer var2 = this.findInProgram(var1);
      return var2 == null ? -1 : var2.blockIndex();
   }

   private static final class UploadSnapshot {
      private final MemoryOwner owner;
      private final MemoryRegion region;
      private final long generation;
      private final ByteBuffer data;

      private UploadSnapshot(MemoryOwner owner, MemoryRegion region, long generation, ByteBuffer data) {
         this.owner = owner;
         this.region = region;
         this.generation = generation;
         this.data = data;
      }
   }

   private class BufferRegion implements MemoryManager {
      private final MemoryRegion memory;
      private final long memoryGeneration;
      private int index;
      public final Queue<MemoryRegion> unusedBuffers = new ConcurrentLinkedQueue<>();

      public BufferRegion(MemoryRegion region) {
         this.memory = region;
         this.memoryGeneration = region.generation;
         this.index = region.begin;
      }

      @Override
      public int getCapacity() {
         return this.memory.end - this.memory.begin;
      }

      private void ensureActive() {
         if (!this.memory.isValid() || this.memory.generation != this.memoryGeneration) {
            throw new IllegalStateException("Parent memory region has been freed or reused");
         }
      }

      @Override
      public MemoryRegion allocate(int byteSize) {
         synchronized (GlMemoryManager.this) {
            GlMemoryManager.this.ensureOpen();
            this.ensureActive();
            Iterator<MemoryRegion> memoryIterator = this.unusedBuffers.iterator();

            while (memoryIterator.hasNext()) {
               MemoryRegion region = memoryIterator.next();
               if (region.end - region.begin == byteSize) {
                  memoryIterator.remove();
                  region.generation++;
                  region.allocated = true;
                  return region;
               }
            }

            int begin = this.index;
            int end = this.index + byteSize;
            if (end > this.memory.end) {
               throw new OutOfMemoryError("Could not allocate " + byteSize + " bytes");
            } else {
               this.index += byteSize;
               return new MemoryRegion(GlMemoryManager.this.buffer.slice(begin, end - begin).order(GlMemoryManager.this.buffer.order()), begin, end, this.memory);
            }
         }
      }

      @Override
      public boolean upload() {
         return GlMemoryManager.this.upload();
      }

      @Override
      public void queueUpload(MemoryOwner memoryOwner) {
         GlMemoryManager.this.queueUpload(memoryOwner);
      }

      @Override
      public void queueUploadPriority(MemoryOwner memoryOwner) {
         GlMemoryManager.this.queueUploadPriority(memoryOwner);
      }

      @Override
      public void free(MemoryRegion memoryRegion) {
         synchronized (GlMemoryManager.this) {
            if (GlMemoryManager.this.isOpen() && memoryRegion != null && memoryRegion.allocated) {
               memoryRegion.allocated = false;
               memoryRegion.generation++;
               if (this.memory.isValid() && this.memory.generation == this.memoryGeneration) {
                  this.unusedBuffers.add(memoryRegion);
               }
            }
         }
      }

      @Override
      public void free() {
         GlMemoryManager.this.free(this.memory);
      }
   }

   private class FoundBuffer implements GlProgramBuffer {
      private final int program;
      private final int blockIndex;

      FoundBuffer(int program, int blockIndex) {
         this.program = program;
         this.blockIndex = blockIndex;
      }

      @Override
      public int blockIndex() {
         return this.blockIndex;
      }

      @Override
      public void bind(int bindingPointIndex) {
         GlMemoryManager.this.bind(this.program, this.blockIndex, bindingPointIndex);
      }
   }
}
