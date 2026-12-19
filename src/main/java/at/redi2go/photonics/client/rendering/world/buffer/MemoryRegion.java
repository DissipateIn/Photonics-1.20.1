package at.redi2go.photonics.client.rendering.world.buffer;

import java.nio.ByteBuffer;

public class MemoryRegion {
   private final ByteBuffer buffer;
   private final MemoryRegion parent;
   private final long parentGeneration;
   public final int begin;
   public final int end;
   public volatile boolean allocated = true;
   /**
    * Changes whenever this region is freed or allocated again. Upload snapshots
    * use this token to reject writes targeting a region that has since been reused.
    */
   public volatile long generation = 1L;

   MemoryRegion(ByteBuffer buffer, int begin, int end) {
      this(buffer, begin, end, null);
   }

   MemoryRegion(ByteBuffer buffer, int begin, int end, MemoryRegion parent) {
      this.buffer = buffer;
      this.begin = begin;
      this.end = end;
      this.parent = parent;
      this.parentGeneration = parent == null ? 0L : parent.generation;
   }

   /**
    * A subregion remains valid only while its owning parent allocation is still
    * the same allocation. This prevents stale child references from surviving
    * release and reuse of the parent region.
    */
   public boolean isValid() {
      return this.allocated
         && (this.parent == null
            || (this.parent.allocated
               && this.parent.generation == this.parentGeneration
               && this.parent.isValid()));
   }

   public ByteBuffer getBuffer() {
      return this.buffer.duplicate().order(this.buffer.order());
   }
}
