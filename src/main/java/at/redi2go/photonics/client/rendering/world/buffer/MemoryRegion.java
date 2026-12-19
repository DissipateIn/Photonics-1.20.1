package at.redi2go.photonics.client.rendering.world.buffer;

import java.nio.ByteBuffer;

public class MemoryRegion {
   private final ByteBuffer buffer;
   public final int begin;
   public final int end;
   public volatile boolean allocated = true;
   /**
    * Changes whenever this region is freed or allocated again. Upload snapshots
    * use this token to reject writes targeting a region that has since been reused.
    */
   public volatile long generation = 1L;

   MemoryRegion(ByteBuffer buffer, int begin, int end) {
      this.buffer = buffer;
      this.begin = begin;
      this.end = end;
   }

   public ByteBuffer getBuffer() {
      return this.buffer.duplicate().order(this.buffer.order());
   }
}
