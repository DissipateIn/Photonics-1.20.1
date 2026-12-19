package at.redi2go.photonics.client;

import at.redi2go.photonics.client.api.PhotonicsProperties;
import at.redi2go.photonics.client.Raytracer;
import at.redi2go.photonics.client.compat.Compat;
import at.redi2go.photonics.client.config.PhotonicsConfig;
import at.redi2go.photonics.client.config.lights.BlockLightInfo;
import at.redi2go.photonics.client.rendering.MinecraftAccessor;
import at.redi2go.photonics.client.rendering.opengl.objects.AtomicIntegerImage;
import at.redi2go.photonics.client.rendering.opengl.objects.Destructable;
import at.redi2go.photonics.client.rendering.opengl.objects.TextureObject;
import at.redi2go.photonics.client.rendering.opengl.rendering.IRenderDispatcher;
import at.redi2go.photonics.client.rendering.util.IrisUtil;
import at.redi2go.photonics.client.rendering.world.WorldRegistry;
import at.redi2go.photonics.client.rendering.world.WorldChunkSnapshot;
import at.redi2go.photonics.client.rendering.world.position.PChunkPos;
import com.mojang.blaze3d.platform.Window;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentMap;
import kroppeb.stareval.function.FunctionReturn;
import kroppeb.stareval.function.Type;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.parsing.MatrixType;
import net.irisshaders.iris.parsing.VectorType;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.pipeline.WorldRenderingPipeline;
import net.irisshaders.iris.uniforms.CapturedRenderingState;
import net.irisshaders.iris.uniforms.custom.CustomUniforms;
import net.irisshaders.iris.uniforms.custom.cached.CachedUniform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class RenderDispatcher implements IRenderDispatcher, Destructable {
   private static final Minecraft MC_INSTANCE = Minecraft.getInstance();
   private static final Vector3f ENCHANTMENT_GLINT_COLOR = new Vector3f(0.12941177F, 0.050980393F, 0.30980393F);
   private static final Vector2f ENCHANTMENT_GLINT_ATTENUATION = new Vector2f(0.9F, 0.9F);
   private static final float ENCHANTMENT_GLINT_FALLOFF = 0.75F;
   private final AtomicIntegerImage[] gi;
   private final Map<Integer, Integer> boundTextures = new HashMap<>();
   private final float enchantmentGlintStrength;
   private final Vector3f enchantmentGlintColor;
   private final float enchantmentGlintRadius;
   private final RenderDispatcher.HandheldLightCache mainHand = new RenderDispatcher.HandheldLightCache();
   private final RenderDispatcher.HandheldLightCache offHand = new RenderDispatcher.HandheldLightCache();
   private volatile WorldSnapshot worldSnapshot;
   private net.minecraft.client.multiplayer.ClientLevel snapshotLevel;
   private final ConcurrentLinkedQueue<ChunkKey> pendingChunkSnapshots = new ConcurrentLinkedQueue<>();
   private final Set<ChunkKey> requestedChunkSnapshots = ConcurrentHashMap.newKeySet();
   private final ConcurrentMap<ChunkKey, WorldChunkSnapshot> completedChunkSnapshots = new ConcurrentHashMap<>();
   private static final Direction[] SNAPSHOT_FACES = {
      Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH
   };
   private static final int CHUNK_SNAPSHOT_BUDGET_PER_FRAME = 2;

   public RenderDispatcher(float renderScale, PhotonicsProperties properties) {
      this.gi = IntStream.range(0, 5).mapToObj(i -> new AtomicIntegerImage(() -> {
            Window window = Minecraft.getInstance().getWindow();
            return new Vector3f((float)window.getWidth() * renderScale, (float)window.getHeight() * renderScale, 2.0F);
         })).toArray(AtomicIntegerImage[]::new);
      this.enchantmentGlintStrength = properties.getEnchantmentGlintStrength();
      this.enchantmentGlintColor = ENCHANTMENT_GLINT_COLOR.mul(this.enchantmentGlintStrength, new Vector3f());
      this.enchantmentGlintRadius = BlockLightInfo.getBlockRadius(this.enchantmentGlintColor, ENCHANTMENT_GLINT_ATTENUATION, 0.75F);
   }

   @Override
   public TextureObject getTextureObject(String textureType) {
      return switch (textureType) {
         case "gi_x" -> this.gi[0];
         case "gi_y" -> this.gi[1];
         case "gi_z" -> this.gi[2];
         case "gi_w" -> this.gi[3];
         case "gi_d" -> this.gi[4];
         default -> throw new UnsupportedOperationException();
      };
   }

   @Override
   public void onChunkLoad() {
   }

   /**
    * Captures all Minecraft-owned world inputs used by the background world
    * compiler. This method must be called from the client thread.
    */
   public void captureWorldSnapshot() {
      if (!MC_INSTANCE.isSameThread()) {
         throw new IllegalStateException("World snapshots must be captured on the client thread");
      }

      net.minecraft.client.multiplayer.ClientLevel level = MC_INSTANCE.level;
      Entity cameraEntity = MC_INSTANCE.getCameraEntity();
      if (level == null) {
         this.worldSnapshot = null;
         this.snapshotLevel = null;
         this.clearChunkSnapshotQueues();
         this.clearPendingLightEvents();
         return;
      }
      if (this.snapshotLevel != level) {
         this.snapshotLevel = level;
         this.clearChunkSnapshotQueues();
         this.clearPendingLightEvents();
      }
      Raytracer raytracer = Raytracer.INSTANCE;
      if (raytracer != null && raytracer.getRenderDispatcher() == this) {
         raytracer.getWorldRegistry().getLightRegistry().processPendingBlockLoads(level);
      }
      if (cameraEntity == null) {
         this.worldSnapshot = null;
         return;
      }

      Vec3 cameraPosition = cameraEntity.position();
      Vector3d worldCameraPosition = MinecraftAccessor.getCameraPosition();
      int renderRadius = MC_INSTANCE.options.renderDistance().get() + 1;
      long gameTime = level.getGameTime();
      WorldSnapshot previous = this.worldSnapshot;

      // Chunk occupancy changes on game ticks, not every rendered frame.
      // Reuse the immutable occupancy set between ticks while refreshing the
      // interpolated camera position on every frame.
      if (previous != null && previous.level() == level
         && previous.gameTime() == gameTime && previous.renderRadius() == renderRadius) {
         this.worldSnapshot = new WorldSnapshot(
            level, gameTime, renderRadius, previous.inboundNonEmptyChunks(), previous.nonEmptyChunks(),
            worldCameraPosition.x, worldCameraPosition.y, worldCameraPosition.z
         );
         this.captureRequestedChunkSnapshots(level, gameTime, previous.inboundNonEmptyChunks());
         return;
      }

      Vec3 cameraChunkPosition = cameraPosition.multiply(0.0625, 0.0625, 0.0625);
      int snapshotRadius = Math.max(renderRadius, 16);
      Set<PChunkPos> inboundNonEmptyChunks = new HashSet<>();
      Set<PChunkPos> nonEmptyChunks = new HashSet<>();
      Map<Long, LevelChunk> loadedChunks = new HashMap<>();

      for (int x = -snapshotRadius; x < snapshotRadius; x++) {
         for (int y = -snapshotRadius; y < snapshotRadius; y++) {
            for (int z = -snapshotRadius; z < snapshotRadius; z++) {
               PChunkPos chunkPos = new PChunkPos(
                  (int)(cameraChunkPosition.x + (double)x),
                  (int)(cameraChunkPosition.y + (double)y),
                  (int)(cameraChunkPosition.z + (double)z)
               );

               int sectionY = 16 * chunkPos.y;
               if (level.isOutsideBuildHeight(sectionY)) {
                  continue;
               }

               long chunkKey = ((long)chunkPos.x << 32) ^ (chunkPos.z & 0xffffffffL);
               LevelChunk chunk;
               if (loadedChunks.containsKey(chunkKey)) {
                  chunk = loadedChunks.get(chunkKey);
               } else {
                  // Never request chunk creation here: the snapshot only
                  // describes chunks already available to the client.
                  chunk = level.getChunkSource().getChunk(chunkPos.x, chunkPos.z, false);
                  loadedChunks.put(chunkKey, chunk);
               }

               if (chunk != null) {
                  LevelChunkSection[] sections = chunk.getSections();
                  int sectionIndex = chunkPos.y - level.getMinBuildHeight() / 16;
                  if (sectionIndex >= 0 && sectionIndex < sections.length
                     && sections[sectionIndex] != null && !sections[sectionIndex].hasOnlyAir()) {
                     nonEmptyChunks.add(chunkPos);
                     if (x >= -renderRadius && x < renderRadius
                        && y >= -renderRadius && y < renderRadius
                        && z >= -renderRadius && z < renderRadius) {
                        inboundNonEmptyChunks.add(chunkPos);
                     }
                  }
               }
            }
         }
      }

      Set<PChunkPos> immutableInboundChunks = Set.copyOf(inboundNonEmptyChunks);
      this.worldSnapshot = new WorldSnapshot(
         level, gameTime, renderRadius, immutableInboundChunks, Set.copyOf(nonEmptyChunks),
         worldCameraPosition.x, worldCameraPosition.y, worldCameraPosition.z
      );
      this.captureRequestedChunkSnapshots(level, gameTime, immutableInboundChunks);
   }

   @Override
   public void requestChunkSnapshot(PChunkPos chunkPos) {
      ChunkKey key = new ChunkKey(chunkPos.x, chunkPos.y, chunkPos.z);
      // A terrain rebuild invalidates any completed-but-not-yet-consumed copy.
      this.completedChunkSnapshots.remove(key);
      if (this.requestedChunkSnapshots.add(key)) {
         this.pendingChunkSnapshots.add(key);
      }
   }

   @Override
   public WorldChunkSnapshot pollChunkSnapshot(PChunkPos chunkPos) {
      return this.completedChunkSnapshots.remove(new ChunkKey(chunkPos.x, chunkPos.y, chunkPos.z));
   }

   private void captureRequestedChunkSnapshots(
      net.minecraft.client.multiplayer.ClientLevel level,
      long gameTime,
      Set<PChunkPos> inboundChunks
   ) {
      this.completedChunkSnapshots.keySet().removeIf(key -> !inboundChunks.contains(key.toChunkPos()));
      this.requestedChunkSnapshots.removeIf(key -> !inboundChunks.contains(key.toChunkPos()));

      int captured = 0;
      while (captured < CHUNK_SNAPSHOT_BUDGET_PER_FRAME) {
         ChunkKey key = this.pendingChunkSnapshots.poll();
         if (key == null) {
            break;
         }
         if (!this.requestedChunkSnapshots.remove(key) || !inboundChunks.contains(key.toChunkPos())) {
            continue;
         }

         int sectionIndex = key.y - level.getMinBuildHeight() / 16;
         if (level.isOutsideBuildHeight(key.y * 16)) {
            continue;
         }

         LevelChunk chunk = level.getChunkSource().getChunk(key.x, key.z, false);
         if (chunk == null) {
            continue;
         }
         LevelChunkSection[] sections = chunk.getSections();
         if (sectionIndex < 0 || sectionIndex >= sections.length || sections[sectionIndex] == null || sections[sectionIndex].hasOnlyAir()) {
            continue;
         }

         LevelChunkSection section = sections[sectionIndex];
         LayerLightEventListener skyLight = level.getLightEngine().getLayerListener(LightLayer.SKY);
         BlockState[] blockStates = new BlockState[4096];
         int[] skyBrightness = new int[4096];
         for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
               for (int x = 0; x < 16; x++) {
                  int index = (y << 8) | (z << 4) | x;
                  BlockState state = section.getBlockState(x, y, z);
                  blockStates[index] = state;
                  if (state.isAir()) {
                     skyBrightness[index] = -1;
                     continue;
                  }

                  BlockPos blockPos = new BlockPos(key.x * 16 + x, key.y * 16 + y, key.z * 16 + z);
                  int brightness = skyLight.getLightValue(blockPos) / 2;
                  int packedBrightness = 0;
                  for (int face = 5; face >= 0; face--) {
                     int neighborBrightness = skyLight.getLightValue(blockPos.relative(SNAPSHOT_FACES[face])) / 2;
                     packedBrightness = packedBrightness << 3 | Math.max(neighborBrightness, brightness);
                  }
                  skyBrightness[index] = packedBrightness;
               }
            }
         }

         this.completedChunkSnapshots.put(
            key, new WorldChunkSnapshot(key.x, key.y, key.z, gameTime, blockStates, skyBrightness)
         );
         captured++;
      }

      if (captured > 0 && Raytracer.INSTANCE != null && Raytracer.INSTANCE.getRenderDispatcher() == this) {
         Raytracer.INSTANCE.getWorldRegistry().wakeUpWorldBuilder();
      }
   }

   private void clearChunkSnapshotQueues() {
      this.pendingChunkSnapshots.clear();
      this.requestedChunkSnapshots.clear();
      this.completedChunkSnapshots.clear();
   }

   private void clearPendingLightEvents() {
      Raytracer raytracer = Raytracer.INSTANCE;
      if (raytracer != null && raytracer.getRenderDispatcher() == this) {
         raytracer.getWorldRegistry().getLightRegistry().clearPendingBlockLoads();
      }
   }

   private record ChunkKey(int x, int y, int z) {
      private PChunkPos toChunkPos() {
         return new PChunkPos(this.x, this.y, this.z);
      }
   }

   @Override
   public Set<PChunkPos> getInboundChunks() {
      WorldSnapshot snapshot = this.worldSnapshot;
      if (snapshot == null) {
         return Set.of();
      }

      Set<PChunkPos> copy = new HashSet<>(snapshot.inboundNonEmptyChunks().size());
      for (PChunkPos pos : snapshot.inboundNonEmptyChunks()) {
         copy.add(new PChunkPos(pos.x, pos.y, pos.z));
      }
      return copy;
   }

   @Override
   public boolean isChunkEmpty(PChunkPos pos) {
      WorldSnapshot snapshot = this.worldSnapshot;
      return snapshot == null || !snapshot.nonEmptyChunks().contains(pos);
   }

   @Override
   public Vector3d getCameraPosition() {
      WorldSnapshot snapshot = this.worldSnapshot;
      return snapshot == null ? null : new Vector3d(snapshot.cameraX(), snapshot.cameraY(), snapshot.cameraZ());
   }

   private record WorldSnapshot(
      net.minecraft.client.multiplayer.ClientLevel level,
      long gameTime,
      int renderRadius,
      Set<PChunkPos> inboundNonEmptyChunks,
      Set<PChunkPos> nonEmptyChunks,
      double cameraX,
      double cameraY,
      double cameraZ
   ) {
   }

   public Matrix4f getModelViewMatrix(Vector3f cameraPosition) {
      Matrix4f matrix4f = new Matrix4f(CapturedRenderingState.INSTANCE.getGbufferModelView());
      return matrix4f.translate(-cameraPosition.x, -cameraPosition.y, -cameraPosition.z);
   }

   @Override
   public Matrix4f getModelViewProjectionMatrix(Vector3f cameraPosition) {
      return new Matrix4f(CapturedRenderingState.INSTANCE.getGbufferProjection()).mul(this.getModelViewMatrix(cameraPosition));
   }

   @Override
   public boolean isLeftHanded() {
      return Minecraft.getInstance().options.mainHand().get() == HumanoidArm.LEFT;
   }

   public Object getValueUniform(String uniformName) {
      WorldRenderingPipeline worldRenderingPipeline = Iris.getPipelineManager().getPipelineNullable();
      if (!(worldRenderingPipeline instanceof IrisRenderingPipeline)) {
         return null;
      } else {
         CustomUniforms customUniforms = ((IrisRenderingPipeline)worldRenderingPipeline).getCustomUniforms();

         CachedUniform cachedUniform;
         try {
            cachedUniform = (CachedUniform)customUniforms.getVariable(uniformName);
         } catch (RuntimeException var7) {
            return null;
         }

         if (cachedUniform == null) {
            return null;
         } else {
            cachedUniform.update();
            FunctionReturn functionReturn = new FunctionReturn();
            cachedUniform.writeTo(functionReturn);
            if (cachedUniform.getType() == Type.Float) {
               return functionReturn.floatReturn;
            } else if (cachedUniform.getType() == Type.Int) {
               return functionReturn.intReturn;
            } else if (cachedUniform.getType() == VectorType.VEC3) {
               Vector3f vector3f = (Vector3f)functionReturn.objectReturn;
               return new Vector3f(vector3f.x, vector3f.y, vector3f.z);
            } else if (cachedUniform.getType() == MatrixType.MAT4) {
               return functionReturn.objectReturn;
            } else {
               throw new IllegalArgumentException();
            }
         }
      }
   }

   private static Vector3f getCameraPos() {
      return WorldRegistry.toVec3f(MinecraftAccessor.getCameraPosition());
   }

   private Vector4f[] createEmptyLight() {
      return new Vector4f[]{
         new Vector4f(getCameraPos(), Float.intBitsToFloat(-1)), new Vector4f(new Vector3f(0.0F), 1.0F), new Vector4f(0.9F, 0.9F, 1.0F, 0.0F)
      };
   }

   private Vector4f[] createEnchantedItemLight(ItemStack itemStack) {
      return !itemStack.isEnchanted()
         ? this.createEmptyLight()
         : new Vector4f[]{
            new Vector4f(getCameraPos(), Float.intBitsToFloat(-1)),
            new Vector4f(this.enchantmentGlintColor, this.enchantmentGlintStrength),
            new Vector4f(ENCHANTMENT_GLINT_ATTENUATION, 0.75F, this.enchantmentGlintRadius)
         };
   }

   private Vector4f[] createLightFromItem(ItemStack stack) {
      if (stack == null) {
         return this.createEmptyLight();
      } else {
         ResourceKey<Item> itemRegistryKey = (ResourceKey<Item>)BuiltInRegistries.ITEM.getResourceKey(stack.getItem()).orElse(null);
         if (itemRegistryKey == null) {
            return this.createEnchantedItemLight(stack);
         } else {
            Block block = (Block)BuiltInRegistries.BLOCK.getOptional(itemRegistryKey.location()).orElse(null);
            if (block == null) {
               return this.createEnchantedItemLight(stack);
            } else {
               BlockLightInfo light = PhotonicsConfig.getLightList().getDefault(block);
               return light == null
                  ? this.createEnchantedItemLight(stack)
                  : light.toVector4Array(getCameraPos(), IrisUtil.getBlockId(block.defaultBlockState()));
            }
         }
      }
   }

   @Override
   public boolean hasMainHandLight() {
      this.mainHand.updateFromSlot(EquipmentSlot.MAINHAND);
      return !this.mainHand.isEmpty();
   }

   @Override
   public Vector4f[] getMainHandLight() {
      this.mainHand.updateFromSlot(EquipmentSlot.MAINHAND);
      return this.mainHand.getLight();
   }

   @Override
   public boolean hasOffhandLight() {
      this.offHand.updateFromSlot(EquipmentSlot.OFFHAND);
      return !this.offHand.isEmpty();
   }

   @Override
   public Vector4f[] getOffHandLight() {
      this.offHand.updateFromSlot(EquipmentSlot.OFFHAND);
      return this.offHand.getLight();
   }

   @Override
   public void free() {
      this.clearChunkSnapshotQueues();
      this.worldSnapshot = null;
      this.snapshotLevel = null;
      for (AtomicIntegerImage image : this.gi) {
         image.free();
      }
   }

   private class HandheldLightCache {
      private ItemStack stack;
      private Vector4f[] light = new Vector4f[]{new Vector4f(0.0F), new Vector4f(0.0F), new Vector4f(0.0F)};

      public HandheldLightCache() {
      }

      public boolean isEmpty() {
         return this.stack == null || this.light[1].x == 0.0F && this.light[1].y == 0.0F && this.light[1].z == 0.0F;
      }

      public Vector4f[] getLight() {
         return this.light;
      }

      private void updatePosition() {
         if (!this.isEmpty()) {
            Vector3f cameraPos = RenderDispatcher.getCameraPos();
            this.light[0].x = cameraPos.x;
            this.light[0].y = cameraPos.y;
            this.light[0].z = cameraPos.z;
         }
      }

      public void updateWith(ItemStack item) {
         if (item == this.stack) {
            this.updatePosition();
         } else {
            this.stack = item;
            this.light = RenderDispatcher.this.createLightFromItem(item);
            this.updatePosition();
         }
      }

      public void updateFromSlot(EquipmentSlot slot) {
         LocalPlayer player = RenderDispatcher.MC_INSTANCE.player;
         if (player == null) {
            this.updateWith(null);
         } else {
            Inventory inventory = player.getInventory();
            this.updateWith(Compat.slotItem(inventory, slot));
         }
      }
   }
}
