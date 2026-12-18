package at.redi2go.photonics.client.config.lights;

import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public class FakeLevelReader implements LevelReader {
   private final BlockState blockState;

   public FakeLevelReader(BlockState blockState) {
      this.blockState = Objects.requireNonNull(blockState, "block was null");
   }

   public boolean hasChunk(int i, int j) {
      return true;
   }

   @NonNull
   public BlockState getBlockState(@NonNull BlockPos blockPos) {
      return this.blockState;
   }

   @Nullable
   public BlockEntity getBlockEntity(@NonNull BlockPos blockPos) {
      return null;
   }

   @NonNull
   public RegistryAccess registryAccess() {
      return Objects.requireNonNull(Minecraft.getInstance().level).registryAccess();
   }

   @Nullable
   public ChunkAccess getChunk(int i, int j, @NonNull ChunkStatus chunkStatus, boolean bl) {
      throw new UnsupportedOperationException("getChunk");
   }

   public int getHeight(@NonNull Types types, int i, int j) {
      throw new UnsupportedOperationException("getHeight");
   }

   public int getSkyDarken() {
      throw new UnsupportedOperationException("getSkyDarken");
   }

   @NonNull
   public BiomeManager getBiomeManager() {
      throw new UnsupportedOperationException("getBiomeManager");
   }

   @NonNull
   public Holder<Biome> getUncachedNoiseBiome(int i, int j, int k) {
      throw new UnsupportedOperationException("getUncachedNoiseBiome");
   }

   public boolean isClientSide() {
      return true;
   }

   public int getSeaLevel() {
      throw new UnsupportedOperationException("getSeaLevel");
   }

   @NonNull
   public DimensionType dimensionType() {
      throw new UnsupportedOperationException("dimensionType");
   }

   @NonNull
   public FeatureFlagSet enabledFeatures() {
      throw new UnsupportedOperationException("enabledFeatures");
   }

   public float getShade(@NonNull Direction direction, boolean bl) {
      throw new UnsupportedOperationException("getShade");
   }

   @NonNull
   public LevelLightEngine getLightEngine() {
      throw new UnsupportedOperationException("getLightEngine");
   }

   @NonNull
   public WorldBorder getWorldBorder() {
      throw new UnsupportedOperationException("getWorldBorder");
   }

   @NonNull
   public List<VoxelShape> getEntityCollisions(@Nullable Entity entity, @NonNull AABB aABB) {
      throw new UnsupportedOperationException("getEntityCollisions");
   }

   @NonNull
   public FluidState getFluidState(@NonNull BlockPos blockPos) {
      throw new UnsupportedOperationException("getFluidState");
   }
}
