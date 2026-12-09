# Photonics 0.3.4 -> Forge 1.20.1 Porting Template

## 1. Add Dependencies & Source
1. Create a `libs/` folder in the project root and place:
   - `embeddium-0.3.31+mc1.20.1.jar`
   - `oculus-mc1.20.1-1.8.0.jar`
2. Decompile `Photonics-0.3.4-neoforge-1.21.1-fixed-with-restir.jar` (using Vineflower or CFR) into `src/main/java/`.
3. Copy `assets/` from `Photonics-0.3.4-neoforge-1.21.1-fixed-with-restir.jar` into `src/main/resources/assets/`.
4. Remove the placeholder `com.example.examplemod` files from `src/main/java/`.

## 2. Key Package & API Changes
- **Mod Loader (`net.neoforged.*` -> `net.minecraftforge.*`)**:
  - Replace NeoForge `@Mod` constructor / `IEventBus` / `NeoForge.EVENT_BUS` / `ClientTickEvent` / `RegisterKeyMappingsEvent` imports with their Forge 1.20.1 equivalents (`FMLJavaModLoadingContext.get().getModEventBus()`, `MinecraftForge.EVENT_BUS`, `TickEvent.ClientTickEvent`).
- **Embeddium 0.3.31 (`net.caffeinemc.mods.sodium.*` -> `me.jellysquid.mods.sodium.*`)**:
  - `GlProgram` -> `me.jellysquid.mods.sodium.client.gl.shader.GlProgram`
  - `SodiumWorldRenderer` -> `me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer`
  - `RenderSectionManager` -> `me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager`
  - `ChunkBuilderMeshingTask` -> `me.jellysquid.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask`
- **Oculus 1.8.0**:
  - Iris classes in `oculus-mc1.20.1-1.8.0.jar` already use `net.irisshaders.iris.*` (matching Photonics 0.3.4's Iris package names, though method signatures should be checked against Oculus 1.8.0).
- **Minecraft 1.21.1 -> 1.20.1**:
  - `ResourceLocation.fromNamespaceAndPath(ns, path)` -> `new ResourceLocation(ns, path)`
  - Update `BufferBuilder` / `Tesselator` / `VertexFormat` calls if any 1.21.1-only methods are used.

## 3. Building
- **Local PC**: Install JDK 17 and run `./gradlew build` (`gradlew.bat build` on Windows).
- **GitHub Actions**: Push this folder (including `libs/`, `src/`, and `.github/workflows/build.yml`) to a GitHub repository and run the **Build Forge 1.20.1 Mod** workflow; download the compiled JAR from the workflow artifacts.
