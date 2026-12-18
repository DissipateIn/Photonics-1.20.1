package at.redi2go.photonics.client;

import at.redi2go.photonics.client.rendering.opengl.objects.GlTarget;
import at.redi2go.photonics.client.rendering.schematics.Schematic;
import at.redi2go.photonics.client.rendering.world.PBlock;
import at.redi2go.photonics.client.rendering.world.buffer.GlMemoryManager;
import at.redi2go.photonics.client.rendering.world.buffer.MemoryOwner;
import at.redi2go.photonics.client.rendering.world.buffer.SimpleMemoryOwner;
import com.mojang.blaze3d.platform.GlStateManager.Viewport;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import java.util.HashMap;
import java.util.Map;
import net.irisshaders.iris.uniforms.CapturedRenderingState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL42;

public class BlockBuilder {
   private static final Map<VertexFormat, String> SCHEMATIC_SHADER_BY_FORMAT = new HashMap<>(
      Map.of(DefaultVertexFormat.BLOCK, "schematic6", DefaultVertexFormat.NEW_ENTITY, "schematic7")
   );
   private static final GlMemoryManager SCHEMATIC_MEMORY_MANAGER = new GlMemoryManager(GlTarget.SSBO, "world_array_block", 16384, false);
   private static final MemoryOwner SCHEMATIC_MEMORY = new SimpleMemoryOwner(SCHEMATIC_MEMORY_MANAGER, SCHEMATIC_MEMORY_MANAGER.getCapacity());
   public static int RENDER_INDEX = 0;
   public static boolean IS_BUILDING_BLOCK_BUFFER = false;
   private static final Map<RenderType, BufferBuilder> RENDER_TYPE_BUFFER_BUILDERS = new HashMap<>();
   private static VertexBuffer BLOCK_RENDERER = null;
   private static final MultiBufferSource MULTI_BUFFER_BUILDER = renderType -> {
      BufferBuilder bufferBuilder = RENDER_TYPE_BUFFER_BUILDERS.get(renderType);
      if (bufferBuilder != null) {
         return bufferBuilder;
      } else {
         RENDER_TYPE_BUFFER_BUILDERS.put(renderType, bufferBuilder = new BufferBuilder(new ByteBufferBuilder(4096), renderType.mode(), renderType.format()));
         return bufferBuilder;
      }
   };

   public static void streamBlockBuild(BlockState blockState, PBlock block) {
      if (blockState.getBlock() != Blocks.LAVA && blockState.getBlock() != Blocks.LIGHT && blockState.getBlock() != Blocks.END_PORTAL) {
         Raytracer.INSTANCE.queueOpenGLJob(() -> {
            Schematic schematic = buildBlockSchematic(blockState);
            schematic.initialize();
            Raytracer.INSTANCE.queueUrgentBuildJob(() -> {
               block.setCompiledSchematicSupplier(() -> schematic);
               block.update(Raytracer.INSTANCE.getWorldRegistry().getCbMemoryManager());
            });
            schematic.optimizeThreaded().thenRun(() -> Raytracer.INSTANCE.queueUrgentBuildJob(() -> {
                  block.setCompiledSchematicSupplier(() -> schematic);
                  block.update(Raytracer.INSTANCE.getWorldRegistry().getCbMemoryManager());
               }));
         });
      }
   }

   public static Schematic buildBlockSchematic(BlockState blockState) {
      if (BLOCK_RENDERER == null) {
         BLOCK_RENDERER = new VertexBuffer(Usage.DYNAMIC);
      }

      Minecraft minecraft = Minecraft.getInstance();
      IS_BUILDING_BLOCK_BUFFER = true;
      if (blockState.hasBlockEntity()) {
         EntityBlock entityBlock = (EntityBlock)blockState.getBlock();
         BlockEntity blockEntity = entityBlock.newBlockEntity(new BlockPos(0, 0, 0), blockState);
         if (blockEntity != null) {
            blockEntity.setLevel(minecraft.level);
            float partialTick = CapturedRenderingState.INSTANCE.getTickDelta();
            BlockEntityRenderer<BlockEntity> blockEntityRenderer = minecraft.getBlockEntityRenderDispatcher().getRenderer(blockEntity);
            PoseStack poseStack = new PoseStack();
            poseStack.pushPose();
            if (blockEntityRenderer != null) {
               blockEntityRenderer.render(blockEntity, partialTick, poseStack, MULTI_BUFFER_BUILDER, 240, OverlayTexture.NO_OVERLAY);
            }
         }
      }

      BakedModel model = minecraft.getBlockRenderer().getBlockModel(blockState);
      if (model != minecraft.getModelManager().getMissingModel()) {
         minecraft.getBlockRenderer()
            .getModelRenderer()
            .tesselateBlock(
               Minecraft.getInstance().level,
               model,
               blockState,
               new BlockPos(0, 0, 0),
               new PoseStack(),
               MULTI_BUFFER_BUILDER.getBuffer(ItemBlockRenderTypes.getChunkRenderType(blockState)),
               false,
               RandomSource.create(0L),
               blockState.getSeed(new BlockPos(0, 0, 0)),
               OverlayTexture.NO_OVERLAY
            );
      }

      IS_BUILDING_BLOCK_BUFFER = false;
      BLOCK_RENDERER.bind();
      Matrix4f modelViewMatrix = new Matrix4f();
      modelViewMatrix.identity();
      Matrix4f identityMatrix = new Matrix4f();
      identityMatrix.identity();
      GL11.glViewport(0, 0, 16, 16);
      SCHEMATIC_MEMORY_MANAGER.queueUpload(SCHEMATIC_MEMORY);
      SCHEMATIC_MEMORY_MANAGER.upload();
      RENDER_TYPE_BUFFER_BUILDERS.forEach((renderType, bufferBuilder) -> {
         MeshData meshData = bufferBuilder.build();

         label53: {
            try {
               if (meshData == null) {
                  break label53;
               }

               BLOCK_RENDERER.upload(meshData);
               ShaderInstance shader = minecraft.gameRenderer.getShader(SCHEMATIC_SHADER_BY_FORMAT.get(renderType.format()));
               if (shader == null) {
                  throw new IllegalStateException("There is no shader for vertex format " + renderType.format());
               }

               renderType.setupRenderState();
               RenderSystem.setShader(() -> shader);
               RenderSystem.disableCull();
               int blockIndex = SCHEMATIC_MEMORY_MANAGER.findInProgramIndex(shader.getId());
               SCHEMATIC_MEMORY_MANAGER.bind(shader.getId(), blockIndex, 0);

               for (RENDER_INDEX = 0; RENDER_INDEX < 3; RENDER_INDEX++) {
                  BLOCK_RENDERER.drawWithShader(modelViewMatrix, identityMatrix, RenderSystem.getShader());
               }

               renderType.clearRenderState();
            } catch (Throwable var9x) {
               if (meshData != null) {
                  try {
                     meshData.close();
                  } catch (Throwable var8x) {
                     var9x.addSuppressed(var8x);
                  }
               }

               throw var9x;
            }

            if (meshData != null) {
               meshData.close();
            }

            return;
         }

         if (meshData != null) {
            meshData.close();
         }
      });
      RENDER_TYPE_BUFFER_BUILDERS.clear();
      RenderSystem.enableCull();
      RenderSystem.enableDepthTest();
      GL11.glViewport(Viewport.x(), Viewport.y(), Viewport.width(), Viewport.height());
      GL11.glFinish();
      GL42.glMemoryBarrier(512);
      GL42.glMemoryBarrier(8192);
      int[] schematicData = new int[SCHEMATIC_MEMORY.getSize() >> 2];
      SCHEMATIC_MEMORY_MANAGER.download(byteBuffer -> byteBuffer.asIntBuffer().get(schematicData));
      return new Schematic(schematicData, 16, 16, 16);
   }
}
