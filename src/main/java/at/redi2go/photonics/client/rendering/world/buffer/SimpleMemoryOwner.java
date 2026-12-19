package at.redi2go.photonics.client.rendering.world.buffer;

public class SimpleMemoryOwner implements MemoryOwner {
   private volatile MemoryRegion memory;
   private final int size;

   public SimpleMemoryOwner(GlMemoryManager memoryManager, int size) {
      this.size = size;
      this.allocate(memoryManager);
   }

   public int[] test() {
      int[] test = new int[this.getSize() >> 2];
      MemoryRegion region = this.getMemory();
      if (region == null) {
         return test;
      }
      region.getBuffer().asIntBuffer().get(test);

      for (int i = 0; i < test.length; i++) {
         if (test[i] != 0) {
            System.out.println("found " + test[i] + " at " + i);
         }
      }

      return test;
   }

   @Override
   public synchronized void allocate(MemoryManager memoryManager) {
      if (this.memory != null) {
         this.free(memoryManager);
      }

      this.memory = memoryManager.allocate(this.size);
   }

   @Override
   public synchronized void free(MemoryManager memoryManager) {
      MemoryRegion current = this.memory;
      if (current != null) {
         memoryManager.free(current);
         this.memory = null;
      }
   }

   @Override
   public boolean update(MemoryManager memoryManager) {
      return false;
   }

   @Override
   public void afterUpload() {
   }

   @Override
   public int getSize() {
      return this.size;
   }

   @Override
   public MemoryRegion getMemory() {
      return this.memory;
   }
}
