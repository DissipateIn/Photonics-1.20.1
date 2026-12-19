package at.redi2go.photonics.client.mixin;

import net.irisshaders.iris.pipeline.SodiumTerrainPipeline;
import net.irisshaders.iris.shaderpack.programs.ProgramSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes the package-private ProgramSet of Oculus' SodiumTerrainPipeline so we can look up the "voxels" programs. */
@Mixin(value = {SodiumTerrainPipeline.class}, remap = false)
public interface SodiumTerrainPipelineAccessor {
   @Accessor("programSet")
   ProgramSet photonics$getProgramSet();
}
