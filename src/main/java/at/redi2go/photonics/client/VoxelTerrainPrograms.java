package at.redi2go.photonics.client;

import at.redi2go.photonics.client.mixin.SodiumTerrainPipelineAccessor;
import com.google.common.primitives.Ints;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import me.jellysquid.mods.sodium.client.gl.GlObject;
import me.jellysquid.mods.sodium.client.gl.shader.GlProgram;
import me.jellysquid.mods.sodium.client.gl.shader.GlShader;
import me.jellysquid.mods.sodium.client.gl.shader.ShaderType;
import me.jellysquid.mods.sodium.client.render.chunk.shader.ChunkFogMode;
import me.jellysquid.mods.sodium.client.render.chunk.shader.ChunkShaderOptions;
import me.jellysquid.mods.sodium.client.render.chunk.vertex.format.ChunkVertexType;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.compat.sodium.impl.shader_overrides.IrisChunkShaderInterface;
import net.irisshaders.iris.compat.sodium.impl.shader_overrides.IrisShaderTypes;
import net.irisshaders.iris.compat.sodium.impl.shader_overrides.ShaderBindingContextExt;
import net.irisshaders.iris.gl.blending.AlphaTest;
import net.irisshaders.iris.gl.blending.AlphaTests;
import net.irisshaders.iris.gl.blending.BlendModeOverride;
import net.irisshaders.iris.gl.blending.BufferBlendOverride;
import net.irisshaders.iris.gl.state.ShaderAttributeInputs;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.pipeline.SodiumTerrainPipeline;
import net.irisshaders.iris.pipeline.WorldRenderingPipeline;
import net.irisshaders.iris.pipeline.transform.PatchShaderType;
import net.irisshaders.iris.pipeline.transform.TransformPatcher;
import net.irisshaders.iris.shaderpack.loading.ProgramId;
import net.irisshaders.iris.shaderpack.programs.ProgramSet;
import net.irisshaders.iris.shaderpack.programs.ProgramSource;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Builds and caches the shader pack's "voxels" / "shadow voxels" terrain programs.
 * On 1.21.1 Photonics added these through Iris' SodiumPrograms.Pass; Oculus 1.8 (Iris 1.6 era) has no such class,
 * so we replicate IrisChunkProgramOverrides#createShader for the extra ProgramIds ourselves.
 */
public final class VoxelTerrainPrograms {
   private static GlProgram<IrisChunkShaderInterface> voxel;
   private static GlProgram<IrisChunkShaderInterface> shadowVoxel;
   private static boolean voxelBuilt;
   private static boolean shadowBuilt;

   private VoxelTerrainPrograms() {
   }

   @Nullable
   public static GlProgram<IrisChunkShaderInterface> get(boolean shadow, ChunkVertexType vertexType) {
      if (shadow ? !shadowBuilt : !voxelBuilt) {
         GlProgram<IrisChunkShaderInterface> program = build(shadow, vertexType);
         if (shadow) {
            shadowVoxel = program;
            shadowBuilt = true;
         } else {
            voxel = program;
            voxelBuilt = true;
         }
      }

      return shadow ? shadowVoxel : voxel;
   }

   public static void delete() {
      if (voxel != null) {
         voxel.delete();
      }

      if (shadowVoxel != null) {
         shadowVoxel.delete();
      }

      voxel = null;
      shadowVoxel = null;
      voxelBuilt = false;
      shadowBuilt = false;
   }

   @Nullable
   private static GlProgram<IrisChunkShaderInterface> build(boolean shadow, ChunkVertexType vertexType) {
      WorldRenderingPipeline world = Iris.getPipelineManager().getPipelineNullable();
      if (!(world instanceof IrisRenderingPipeline irisPipeline)) {
         return null;
      }

      SodiumTerrainPipeline pipeline = irisPipeline.getSodiumTerrainPipeline();
      if (pipeline == null) {
         return null;
      }

      ProgramSet set = ((SodiumTerrainPipelineAccessor)pipeline).photonics$getProgramSet();
      Optional<ProgramSource> optionalSource = set.get(ProgramId.valueOf(shadow ? "ShadowVoxels" : "Voxels"));
      if (optionalSource.isEmpty() || !optionalSource.get().isValid()) {
         return null;
      }

      ProgramSource source = optionalSource.get();
      AlphaTest alphaTest = source.getDirectives().getAlphaTestOverride().orElse(AlphaTests.ONE_TENTH_ALPHA);
      Map<PatchShaderType, String> patched = TransformPatcher.patchSodium(
         source.getName(),
         source.getVertexSource().orElse(null),
         source.getGeometrySource().orElse(null),
         source.getTessControlSource().orElse(null),
         source.getTessEvalSource().orElse(null),
         source.getFragmentSource().orElse(null),
         alphaTest,
         new ShaderAttributeInputs(true, true, false, true, true),
         irisPipeline.getTextureMap()
      );

      String name = shadow ? "shadow-voxels" : "voxels";
      GlShader vert = shader(ShaderType.VERTEX, name + ".vsh", patched.get(PatchShaderType.VERTEX));
      GlShader geom = shader(IrisShaderTypes.GEOMETRY, name + ".gsh", patched.get(PatchShaderType.GEOMETRY));
      GlShader tessC = shader(IrisShaderTypes.TESS_CONTROL, name + ".tcs", patched.get(PatchShaderType.TESS_CONTROL));
      GlShader tessE = shader(IrisShaderTypes.TESS_EVAL, name + ".tes", patched.get(PatchShaderType.TESS_EVAL));
      GlShader frag = shader(ShaderType.FRAGMENT, name + ".fsh", patched.get(PatchShaderType.FRAGMENT));
      if (vert == null || frag == null) {
         for (GlShader s : new GlShader[]{vert, geom, tessC, tessE, frag}) {
            if (s != null) {
               s.delete();
            }
         }

         return null;
      }

      BlendModeOverride blendOverride = source.getDirectives().getBlendModeOverride().orElse(ProgramId.Terrain.getBlendModeOverride());
      List<BufferBlendOverride> bufferOverrides = new ArrayList<>();
      source.getDirectives().getBufferBlendOverrides().forEach(info -> {
         int index = Ints.indexOf(source.getDirectives().getDrawBuffers(), info.index());
         if (index > -1) {
            bufferOverrides.add(new BufferBlendOverride(index, info.blendMode()));
         }
      });
      float alpha = alphaTest.reference();
      boolean tess = tessC != null || tessE != null;

      try {
         GlProgram.Builder builder = GlProgram.builder(new ResourceLocation("photonics", "chunk_shader_for_" + name));
         if (geom != null) {
            builder.attachShader(geom);
         }

         if (tessC != null) {
            builder.attachShader(tessC);
         }

         if (tessE != null) {
            builder.attachShader(tessE);
         }

         return builder.attachShader(vert)
            .attachShader(frag)
            .bindAttribute("a_PosId", 1)
            .bindAttribute("a_Color", 2)
            .bindAttribute("a_TexCoord", 3)
            .bindAttribute("a_LightCoord", 4)
            .bindAttribute("mc_Entity", 11)
            .bindAttribute("mc_midTexCoord", 12)
            .bindAttribute("at_tangent", 13)
            .bindAttribute("iris_Normal", 10)
            .bindAttribute("at_midBlock", 14)
            .link(
               shaderProgram -> new IrisChunkShaderInterface(
                  ((GlObject)shaderProgram).handle(),
                  (ShaderBindingContextExt)shaderProgram,
                  pipeline,
                  new ChunkShaderOptions(ChunkFogMode.SMOOTH, Raytracer.VOXEL, vertexType),
                  tess,
                  shadow,
                  blendOverride,
                  bufferOverrides,
                  alpha,
                  pipeline.getCustomUniforms()
               )
            );
      } finally {
         vert.delete();
         frag.delete();
         if (geom != null) {
            geom.delete();
         }

         if (tessC != null) {
            tessC.delete();
         }

         if (tessE != null) {
            tessE.delete();
         }
      }
   }

   @Nullable
   private static GlShader shader(ShaderType type, String file, @Nullable String src) {
      return src == null ? null : new GlShader(type, new ResourceLocation("photonics", "sodium-terrain-" + file), src);
   }
}
