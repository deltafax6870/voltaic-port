# Voltaic compatibility port for Minecraft 26.1.2

[**Optimization report, benchmark data, and plots**](optimization.md) · [Reproduction and contribution guide](CONTRIBUTING.md)

A modified NeoForge compatibility build of [Voltaic](https://github.com/aurilisdev/Voltaic), originally created by Sebastian Siljuholtet Johansen (aurilisdev), with skip999 and upstream contributors. The [official download page](https://www.curseforge.com/minecraft/mc-mods/voltaic) and original license are linked in [the attribution](licenses/UPSTREAM.md). This is an unofficial modified version.

## Requirements and build

- Minecraft **26.1.2** and NeoForge **26.1.2.126 or later within 26.1.2**.
- Java **25**; a Java **21** toolchain is also needed by the NeoForge build pipeline.
- Run `./gradlew build`. Production and source artifacts are written to `build/libs`.
- JEI 29.47.0.111 is a compile dependency and optional at runtime. Add `-PwithJei` to development runs to enable it.

## Port behavior

All production sources are included. The port uses native GUI extraction and input events, managed atlases and fluid models, detached block-entity and cape render submissions, native model material flags, and the current recipe and persistence APIs. Machine recipe outputs and probabilistic byproducts retain immutable native item/fluid templates during datapack loading; mutable stacks are created only when requested at runtime.

Fluid and energy transactions preserve tentative state until commit. Inventory transfers use NeoForge's canonical per-slot transaction journals. Sided multiblock forwarding is retained. Item/fluid data components survive rollback, transfer and save/load. Charged machine item tooltips and stack limits read the current nested property format with legacy fallback.

Cable model data publishes immutable packed connection snapshots. Cached mesh-key lookups reuse those snapshots instead of allocating a list and backing array on every lookup. Atlas sprite caches are atomically replaced during reload. GUI tint state uses a per-thread mutable holder to avoid repeated integer boxing.

## Validation

The full build and regression tests pass. Optional isolated checks are separate from production output and are never packaged in the mod JAR:

```sh
./gradlew -PportNativeChecks runNativeCheckServer
./gradlew -PportNativeChecks runNativeCheckClient
```

The server check creates a disposable loopback-only world, validates nested commit/abort, shared storage views, deferred observers, tagged fluids/items, enchanted item persistence, energy transfers, and upgrade recipes, then shuts down. The client check requires a display (a virtual X display works), creates a disposable local world, checks item models and atlas sprites, submits tile/item/cape geometry, and checks GUI tint pixels. Both store their worlds and local evidence beneath ignored `.local` directories.

These checks do not establish exhaustive compatibility with every downstream mod, shader pack or multiplayer setup. The optional Mekanism bridge already parked by the upstream 1.21.8 branch remains parked; it is not included in the port's validation claim.

## License

The original [AURILISDEV LICENSE](LICENSE.txt) is preserved. This repository distributes a modified version with original creator credit and official download attribution; it does not replace the original project's license.
