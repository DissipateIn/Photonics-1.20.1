package at.redi2go.photonics.client.mixin;

import at.redi2go.photonics.client.BlockRendererExt;
import at.redi2go.photonics.client.Raytracer;
import at.redi2go.photonics.client.config.PhotonicsConfig;
import at.redi2go.photonics.client.rendering.world.LightRegistry;
import at.redi2go.photonics.client.rendering.world.PBlock;
import at.redi2go.photonics.client.rendering.world.position.PChunkPos;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.concurrent.locks.Lock;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildContext;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildOutput;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderCache;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderContext;
import me.jellysquid.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask;
import me.jellysquid.mods.sodium.client.util.task.CancellationToken;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ChunkBuilderMeshingTask.class})
public class ChunkBuilderMeshingTaskMixin {
   @Inject(
      method = {"execute(Lme/jellysquid/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lme/jellysquid/mods/sodium/client/util/task/CancellationToken;)Lme/jellysquid/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;"},
      at = {@At("TAIL")},
      remap = false
   )
   public void execute(
      ChunkBuildContext buildContext,
      CancellationToken cancellationToken,
      CallbackInfoReturnable<ChunkBuildOutput> cir,
      @Local(ordinal = 0) int minX,
      @Local(ordinal = 1) int minY,
      @Local(ordinal = 2) int minZ,
      @Local(ordinal = 3) int maxX,
      @Local(ordinal = 4) int maxY,
      @Local(ordinal = 5) int maxZ
   ) {
      BlockPos lowerCorner = new BlockPos(minX, minY, minZ);
      BlockPos upperCorner = new BlockPos(maxX, maxY, maxZ);
      LightRegistry lightRegistry;
      Lock lock;

      // Capture the active registry and enqueue against that same instance. The
      // global lifecycle lock prevents shader reload/free from racing this handoff.
      synchronized (Raytracer.LOCK) {
         Raytracer raytracer = Raytracer.INSTANCE;
         if (raytracer == null) {
            return;
         }

         at.redi2go.photonics.client.rendering.world.WorldRegistry worldRegistry = raytracer.getWorldRegistry();
         PChunkPos chunkPos = new PChunkPos(lowerCorner.getX() / 16, lowerCorner.getY() / 16, lowerCorner.getZ() / 16);
         worldRegistry.queueBuildJob(() -> worldRegistry.loadChunk(chunkPos));
         worldRegistry.wakeUpWorldBuilder();

         lightRegistry = worldRegistry.getLightRegistry();
         lock = lightRegistry.writeLock();
         // Acquire while still holding the lifecycle lock so free() cannot
         // dispose the registry between capture and the update.
         lock.lock();
      }

      try {
         for (BlockPos blockPos : BlockPos.betweenClosed(lowerCorner, upperCorner)) {
            lightRegistry.onBlockLoad(new Vector3f((float)blockPos.getX(), (float)blockPos.getY(), (float)blockPos.getZ()));
         }
      } finally {
         lock.unlock();
      }
   }

   @Redirect(
      method = {"execute(Lme/jellysquid/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lme/jellysquid/mods/sodium/client/util/task/CancellationToken;)Lme/jellysquid/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/state/BlockState;hasBlockEntity()Z",
         remap = true
      ),
      remap = false
   )
   public boolean hasBlockEntity(BlockState instance) {
      return !Raytracer.isDisabled() && PhotonicsConfig.isVoxelizedBlocksEnabled() && PhotonicsConfig.isVoxelized(instance.getBlock())
         ? false
         : instance.hasBlockEntity();
   }

   @Redirect(
      method = {"execute(Lme/jellysquid/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lme/jellysquid/mods/sodium/client/util/task/CancellationToken;)Lme/jellysquid/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/state/BlockState;getRenderShape()Lnet/minecraft/world/level/block/RenderShape;",
         ordinal = 1,
         remap = true
      ),
      remap = false
   )
   public RenderShape getRenderShape(
      BlockState instance,
      @Local BlockRenderCache cache,
      @Local BlockRenderContext context,
      @Local ChunkBuildBuffers buffers,
      @Local(ordinal = 0) MutableBlockPos blockPos,
      @Local(ordinal = 1) MutableBlockPos modelOffset
   ) {
      if (!Raytracer.isDisabled() && PhotonicsConfig.isVoxelizedBlocksEnabled() && PhotonicsConfig.isVoxelized(instance.getBlock())) {
         PBlock block = Raytracer.INSTANCE.getBlockRegistry().getBlock(instance);
         BlockState blockState = block != null && block.canOcclude ? Blocks.STONE.defaultBlockState() : Blocks.OAK_LEAVES.defaultBlockState();
         BakedModel model = cache.getBlockModels().getModelManager().getMissingModel();
         // Embeddium 0.3.x renders through a BlockRenderContext instead of (model, state, pos, offset)
         context.update(
            blockPos, modelOffset, blockState, model, blockState.getSeed(blockPos), ModelData.EMPTY, ItemBlockRenderTypes.getChunkRenderType(blockState)
         );
         ((BlockRendererExt)cache.getBlockRenderer()).photonics$setRenderingVoxelBlock(true);
         cache.getBlockRenderer().renderModel(context, buffers);
         ((BlockRendererExt)cache.getBlockRenderer()).photonics$setRenderingVoxelBlock(false);
         return RenderShape.INVISIBLE;
      } else {
         return instance.getRenderShape();
      }
   }
}
