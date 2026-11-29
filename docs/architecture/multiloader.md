# Multi-loader architecture

Status: accepted for the `feat/multiloader-architecture` branch.

## Scope

Targets:

- Fabric (existing, 1.20 / 1.21 / 26 generations)
- NeoForge (1.20.4 through 26.3)
- Forge legacy 1.20.1 only if it is still required
- Horizon 26.3 (separate Rust implementation)
- Paper: **dropped**

There is no universal JAR. Each platform gets its own artifact and metadata.

## Decision

Use a shared, platform-neutral `core` module plus one adapter per runtime:

```text
core/                 Kotlin/JVM, no net.minecraft imports
  config/             TOML model and ConfigManager
  StackingRuleEngine  pure stacking decisions
  CustomLogger        SLF4J facade

fabric/               Fabric platform
  main/               shared entrypoint, mixins and resources
  mc-<version>/       version-specific sources and game tests
  mc-gen-<gen>/       shared generation sources

neoforge/             NeoForge adapter (ModDevGradle)
  mc-1.20/            Mojang-mapped 1.20.4 / 1.20.6 sources
  mc-1.21/            Mojang-mapped 1.21.1 / 1.21.4 / 1.21.8 sources
  mc-1.21.9/          Mojang-mapped 1.21.9+ sources
  mc-26/              26.1 / 26.2 / 26.3 sources
  StackableToolsNeoForge
  META-INF/mods.toml or META-INF/neoforge.mods.toml

horizon/              Rust native .hmod project, not part of the Gradle build
```

The `core` module is bundled into each Java mod JAR. It must never depend on
Minecraft classes, Fabric, NeoForge, or a loader-specific logger.

## Why not Architectury yet

Architectury is still the right tool for sharing Minecraft-facing code between
Fabric and NeoForge. It is not adopted in this step because:

1. the existing Fabric source trees use Yarn mappings, while Architectury common
   code uses Mojang mappings;
2. the current generation trees already isolate version-specific code;
3. Paper and Horizon cannot share an Architectury common module.

The migration path is:

1. keep `core` loader-free;
2. add NeoForge behind a thin adapter;
3. port one generation to Mojang mappings;
4. move Fabric and NeoForge to Architectury `common` only when both compile
   against the same Mojang-mapped source.

Do not create a fake `common` module that contains Fabric or NeoForge classes.

## Platform boundaries

| Concern | Fabric | NeoForge | Horizon |
| --- | --- | --- | --- |
| Entrypoint | `ModInitializer` | `@Mod` | Rust `Hooks` |
| Commands | `CommandRegistrationCallback` | `RegisterCommandsEvent` | Rust API |
| Mixins | Fabric Mixin config | NeoForge Mixin config | Horizon mixins/injections |
| Config | `core` TOML | `core` TOML | Rust config |
| Runtime | JVM + Fabric Loader | JVM + FML | Rust |
| Artifact | `-mc<gen>.jar` | `-neoforge-mc<line>.jar` | `.hmod` |

Mixins remain platform-specific. They are not moved into `core`.

## Version matrix

| Platform | 1.20.x | 1.21.x | 26.x |
| --- | --- | --- | --- |
| Fabric | 1.20–1.20.6 | 1.21.0–1.21.11 | 26.1–26.3 |
| NeoForge | 1.20.4–1.20.6 | 1.21.1–1.21.8, 1.21.9–1.21.11 | 26.1–26.3 |
| Horizon | no | no | 26.3 |

NeoForge is built as **one JAR per source line**, not one JAR per Minecraft
version:

| JAR | Source | Compile target | Minecraft range |
| --- | --- | --- | --- |
| `neoforge-mc1.20` | `mc-1.20` | 1.20.4 / NeoForge 20.4.253 | `[1.20.4,1.20.7)` |
| `neoforge-mc1.21` | `mc-1.21` | 1.21.1 / NeoForge 21.1.268 | `[1.21,1.21.9)` |
| `neoforge-mc1.21.9` | `mc-1.21.9` | 1.21.11 / NeoForge 21.11.48 | `[1.21.9,1.22)` |
| `neoforge-mc26` | `mc-26` | 26.1 / NeoForge 26.1.2.130 | `[26.1,26.4)` |

The 1.20 JAR embeds both `META-INF/mods.toml` and
`META-INF/neoforge.mods.toml`; 1.20.4 reads the former and 1.20.6 the latter.
The other lines use `META-INF/neoforge.mods.toml` only.

NeoForge 1.20.2 and 1.20.3 are not built: NeoForge 20.2/20.3 do not publish the
ModDevGradle bundle used by this build. NeoForge 1.20.1 is the legacy Forge
line (`net.minecraftforge.*` packages, `forge-1.20.1-47.1.106`) and needs a
separate ForgeGradle module; it is not part of the active NeoForge matrix.
Paper is dropped.

Unsupported combinations must be excluded from CI instead of producing empty
or misleading artifacts.

## Build commands

```bash
# Shared core tests
./gradlew :core:test

# Fabric generation build
./gradlew build -PsourceVersion=gen-26 -PmcVersion=26.1 \
  -DmcVersion=26.1 -Pminecraft_version=26.1 \
  -Pfabric_api_version=0.145.1+26.1 -Ploader_version=0.19.3

# All NeoForge source lines (writes dist/stackabletools-<version>-neoforge-mc<line>.jar)
JAVA17_HOME=/path/to/jdk17 JAVA21_HOME=/path/to/jdk21 JAVA25_HOME=/path/to/jdk25 \
  scripts/build-neoforge-matrix.sh

# One NeoForge line, for example 1.21.1 through 1.21.8
./gradlew :neoforge:build -PneoforgeSourceVersion=1.21 \
  -Pneoforge_version=21.1.268 -Pneoforge_minecraft_version=1.21.1 \
  -Pneoforge_minecraft_dependency='[1.21,1.21.9)'

# 1.20 line: embed both metadata formats
./gradlew :neoforge:build -PneoforgeSourceVersion=1.20 \
  -Pneoforge_version=20.4.253 -Pneoforge_minecraft_version=1.20.4 \
  -Pneoforge_minecraft_dependency='[1.20.4,1.20.7)' \
  -PneoforgeMetadata=both

# NeoForge development server (defaults to 26.3)
./gradlew :neoforge:runServer

# NeoForge game tests (defaults to 26.3)
./gradlew :neoforge:runGameTestServer
```

`./gradlew build` currently also configures the NeoForge subproject. Use `:build`
when only the Fabric root artifact is needed.

## Horizon

Horizon is Minecraft 26.3 rewritten in Rust. Its mods are `.hmod` packages
containing data, native Rust, or WASM; Java classes are not loaded. Horizon
therefore needs a separate Rust port.

The `horizon/` directory is a native Rust `.hmod` project. It reproduces the
configuration and rule engine and applies limits through Horizon's
`modify_default_components` hook. A native mixin allows damageable items to use
a stack size above one. It is not part of Gradle and must not be published as a
Java mod.

Remaining parity work: arbitrary data-pack tag overrides, workstation input
splitting, per-item durability isolation, and the command/tooltip surfaces.

## CI and release

Artifacts:

```text
stackabletools-<version>-mc1.20.jar
stackabletools-<version>-mc1.21.jar
stackabletools-<version>-mc26.jar
stackabletools-<version>-neoforge-mc1.20.jar
stackabletools-<version>-neoforge-mc1.21.jar
stackabletools-<version>-neoforge-mc1.21.9.jar
stackabletools-<version>-neoforge-mc26.jar
stackabletools-<version>-horizon-26.3.hmod
```

The release/publish matrix uses `platform` as an explicit dimension and one
NeoForge matrix entry per source line. A Fabric JAR must never be uploaded as a
NeoForge artifact.

## Open work

- Decide whether Forge 1.20.1 is still in scope; it needs a separate ForgeGradle module.
- Add a legacy ModDevGradle path for NeoForge 1.20.2/1.20.3 if those lines are still required.
- Finish Horizon parity: tags, workstation splitting, durability isolation and commands.
- Add platform-specific publish targets for Horizon.
