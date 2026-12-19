package at.redi2go.photonics.client.rendering.world;

import net.minecraft.world.level.block.state.BlockState;

/**
 * Immutable copy of one 16x16x16 world section, captured on the client thread.
 * The compiler thread may safely consume these values without querying a Level.
 */
public final class WorldChunkSnapshot {
   private static final int VOLUME = 16 * 16 * 16;
   private final int chunkX;
   private final int chunkY;
   private final int chunkZ;
   private final long gameTime;
   private final BlockState[] blockStates;
   private final int[] skyBrightness;

   public WorldChunkSnapshot(int chunkX, int chunkY, int chunkZ, long gameTime, BlockState[] blockStates, int[] skyBrightness) {
      if (blockStates.length != VOLUME || skyBrightness.length != VOLUME) {
         throw new IllegalArgumentException("A chunk snapshot must contain exactly 4096 block and light entries");
      }
      this.chunkX = chunkX;
      this.chunkY = chunkY;
      this.chunkZ = chunkZ;
      this.gameTime = gameTime;
      this.blockStates = blockStates.clone();
      this.skyBrightness = skyBrightness.clone();
   }

   public int getChunkX() {
      return this.chunkX;
   }

   public int getChunkY() {
      return this.chunkY;
   }

   public int getChunkZ() {
      return this.chunkZ;
   }

   public long getGameTime() {
      return this.gameTime;
   }

   public BlockState getBlockState(int x, int y, int z) {
      return this.blockStates[index(x, y, z)];
   }

   public int getSkyBrightness(int x, int y, int z) {
      return this.skyBrightness[index(x, y, z)];
   }

   private static int index(int x, int y, int z) {
      if ((x | y | z) < 0 || x >= 16 || y >= 16 || z >= 16) {
         throw new IndexOutOfBoundsException("Chunk-local coordinates must be between 0 and 15");
      }
      return (y << 8) | (z << 4) | x;
   }
}
