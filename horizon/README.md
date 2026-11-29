# Horizon spike

Status: research spike. No Horizon artifact is built or published yet.

## Why this is separate

Horizon is Minecraft 26.3 rewritten in Rust. Its mods are `.hmod` packages and
the game does not load Java classes. The Fabric/NeoForge JAR cannot be reused.

Horizon code mods are Rust crates compiled against the exact Horizon build an
instance runs. The build pins the game and `horizon-mixins` commits, so the
manifest cannot be written from a version number alone.

## Required tooling

```sh
cargo install cargo-horizon-mod
cargo horizon-mod new stackabletools --template native
```

The generated project contains:

```text
stackabletools/
├── horizon-mod.toml   # id, version, api, [native] pins
├── Cargo.toml         # horizon-mod-api from .horizon/sdk
├── src/lib.rs         # impl Hooks
├── assets/
└── data/
```

## Port plan

1. Reproduce the `StackableToolsConfig` model in Rust, including the same TOML
   keys and defaults.
2. Implement `Hooks` for the item-stack behavior:
   - maximum stack size per item/tag/category;
   - workstation single-item consumption;
   - tooltip and inventory slot handling.
3. Replace the Fabric/NeoForge mixins with Horizon injections or native mixins.
4. Rebuild the commands as Horizon server commands if the API exposes command
   registration; otherwise expose configuration through the Horizon mod config
   screen.
5. Package the result as `stackabletools-<version>-horizon-26.3.hmod`.

## Open questions

- Which Horizon hook changes `ItemStack` max count, if any?
- Does the API expose tag-aware item queries at load time?
- Are server commands available to native mods?
- What is the exact current `horizon` / `horizon-mixins` commit pair?

Until these are answered, the Java implementation remains the only supported
runtime for stacking behavior.
