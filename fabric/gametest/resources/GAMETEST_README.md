# StackableTools Game Tests

This directory contains the shared test mod metadata and documentation for the server-side Fabric game tests.

## Status

- Server game tests are implemented for every entry in `versions.json`.
- 1.20–1.21.4: 29 tests per version.
- 1.21.5–1.21.11 and 26.1–26.3: 30 tests per version.
- `./gradlew build` does **not** run game tests. Use `./gradlew runGameTest` with `-PenableGameTests=true`.

## Layout

- `fabric/mc-<mcVersion>/gametest/kotlin/stackabletools/` — version-specific test sources.
- `fabric/gametest/resources/fabric.mod.json` — shared test mod metadata.
- `StackableToolsGameTest.kt` — stacking and configuration logic (14 tests).
- `StackableToolsMixinGameTest.kt` — mixin behavior (15 tests).

## Running

Example for 1.21.11:

```bash
./gradlew runGameTest \
  -PmcVersion=1.21.11 \
  -Pminecraft_version=1.21.11 \
  -Pyarn_mappings=1.21.11+build.6 \
  -Pfabric_api_version=0.141.4+1.21.11 \
  -PenableGameTests=true
```

Example for 1.20.1:

```bash
./gradlew runGameTest \
  -PmcVersion=1.20-1.20.3 \
  -Pminecraft_version=1.20.1 \
  -Pyarn_mappings=1.20.1+build.10 \
  -Pfabric_api_version=0.92.9+1.20.1 \
  -Ploader_version=0.18.5 \
  -PenableGameTests=true
```

Example for 26.3:

```bash
./gradlew runGameTest \
  -PmcVersion=26.3 \
  -Pminecraft_version=26.3 \
  -Pfabric_api_version=0.167.0+26.3 \
  -Ploader_version=0.20.1 \
  -PenableGameTests=true
```

The version values come from `versions.json`.

## CI

- `.github/workflows/gametest.yml` runs every matrix entry on push and pull request.
- `.github/workflows/release.yml` can run the same tests with `run-tests: true`.

## API differences

- **1.20–1.21.4**: `net.fabricmc.fabric.api.gametest.v1.FabricGameTest` with `net.minecraft.test.GameTest` and `templateName`.
- **1.21.5–1.21.8**: Fabric GameTest 3.x (`net.fabricmc.fabric.api.gametest.v1.GameTest`, `CustomTestMethodInvoker`, `structure`). `throwGameTestException` only accepts `Text`, so `GameTestSupport.kt` adds a `String` adapter using `Text.literal`.
- **1.21.9+**: same 3.x API, but `throwGameTestException(String)` is available directly.
- **26.1–26.3**: Mojang mappings. Use `net.minecraft.gametest.framework.GameTestHelper`, `context.succeed()` / `context.fail(String)`, and `ItemStack.damageValue` / `ItemStack.maxStackSize`.

## Adding tests

- Add the test to the version group's `StackableToolsGameTest.kt` or `StackableToolsMixinGameTest.kt`.
- Use `@GameTest(structure = "fabric-gametest-api-v1:empty")` for 3.x, or `@GameTest(templateName = ...)` for older versions.
- Call `context.complete()` on success and `context.throwGameTestException(...)` on failure.
- `invokeTestMethod` loads the configuration before each test.

## Troubleshooting

- **`runGameTest` task not found**: pass `-PenableGameTests=true`.
- **Test mod rejected because of the loader**: the version's `loader_version` must satisfy `fabricloader` in `fabric/gametest/resources/fabric.mod.json` (currently `>=0.18.5`; 1.20–1.20.3 use `0.18.5`).
- **1.21.5 error about `Text`**: use the existing `GameTestSupport.kt` adapter or wrap messages with `Text.literal`.
- **26.x tests do not load**: use Java 25 and the loader version from `versions.json` (`0.19.3` for 26.1, `0.20.1` for 26.2–26.3).
