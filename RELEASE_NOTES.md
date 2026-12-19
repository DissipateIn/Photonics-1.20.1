# Photonics 0.3.4 - Forge 1.20.1 port (experimental)

Unofficial port of Photonics 0.3.4 (NeoForge 1.21.1, ReSTIR build) to Forge 1.20.1.

**Requires:** Minecraft 1.20.1, Forge 47.4.10+, Oculus 1.8.0, Embeddium 0.3.31. Client-side only.

**Status: untested in-game.** It compiles and builds in CI, but has not been launched. Expect mixin or shader problems; please report the log or crash report.

**Known limitations**
- The voxel terrain pass uses Oculus' standard terrain framebuffer instead of per-program draw buffers.
- Oculus 1.8 is older than the Iris version Photonics targeted, so some shader packs may fail to compile.
- Settings screens use plain 1.20.1 widgets.

**Licence:** the original mod is All Rights Reserved (Redi2Go). This port is for personal use under the author's permission to the porter and must not be redistributed.
