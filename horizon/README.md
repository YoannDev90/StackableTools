# StackableTools for Horizon

Status: native Horizon port, in progress.

Horizon is Minecraft 26.3 rewritten in Rust. It does not load Java classes, so
the Fabric/NeoForge JARs cannot be reused. This folder is a native `.hmod`
project built against `horizon-mod-api` (API 0.2).

## What is ported

- The TOML configuration model and defaults:
  - `config/stackabletools.toml`
  - same `stacking.*` keys and limits as the Fabric version
  - category names accept the Fabric keys and common aliases
    (`enchanted_books`, `ench_book`, `armor`, `armour`, singular forms)
- The stacking rule engine with the same priority:
  `excluded > item override > tag override > category > manual > default`.
- Category detection from Horizon's item default components:
  tools (`minecraft:tool`), swords and tridents, armour
  (`minecraft:equippable`), potions, enchanted books and elytra.
- The item table is changed through Horizon's
  `modify_default_components` hook, which is NeoForge's
  `ModifyDefaultComponentsEvent`. It sets `minecraft:max_stack_size` for every
  item the rules make stackable.
- A native mixin lifts Horizon's vanilla validation rule that forbids
  `max_stack_size > 1` on items that also have `max_damage`. Without it,
  stackable tools, weapons and armour would be rejected.

## Build

The project is pinned to one Horizon build in `horizon-mod.toml`. Use the
Horizon toolchain so the SDK is fetched into `.horizon/sdk/`:

```sh
cargo horizon-mod check
```

Then build it through the launcher for the target instance:

```sh
horizon-launcher native-build . --instance "My Instance" --trust-native-code
```

To move to a newer Horizon build:

```sh
cargo horizon-mod update
```

`horizon-mod.toml` must keep the exact 40-character `horizon` and `mixins`
commits. The pins currently checked in are the ones this port was written
against; `cargo horizon-mod update` rewrites them for a newer build.

Registry dependencies (`serde`, `toml`, `log`) are pinned in `Cargo.lock` with
their checksums, as Horizon requires. Keep that file in the package. After
changing dependencies, regenerate it with:

```sh
horizon-launcher native-lock .
```

The checked-in lock is registry-only; the launcher adds the pinned SDK while
staging.

## Configuration

The game reads `config/stackabletools.toml` from its game directory. The first
run writes the default file:

```toml
[logging]
enable = true
level = "INFO"

[stacking]
enable = true
max_stack_size = 64
max_tool_stack_size = 8
max_potion_stack_size = 16
max_enchanted_book_stack_size = 4
max_weapon_stack_size = 1
max_elytra_stack_size = 1
max_armor_piece_stack_size = 1
active_categories = ["tools", "potions", "ench_book", "weapons", "armors", "elytra"]
excluded_item_ids = []
manual_item_ids = []

[stacking.overrides]
# "minecraft:stick" = 32
# "#minecraft:swords" = 2
```

Values are clamped to `1..=99`; an override of `0` means "not stackable".

## Known gaps

These Fabric behaviours are not in the first Horizon pass:

- Tag overrides work for the common vanilla tags the port knows how to name
  (`#minecraft:tools`, `#minecraft:swords`, `#minecraft:axes`, the mining and
  armour enchantment tags). The `modify_default_components` hook receives no
  tag registry, so arbitrary data-pack tags are not resolved at item-load time.
- Workstation input splitting (anvil, enchanting table, grindstone) is not
  ported. Horizon's station code may consume a whole input stack where the
  Fabric mixin returned the remainder.
- Tool damage isolation is not ported. Damageable stacks now pass validation,
  but Horizon's durability path still applies wear to the stack rather than
  separating one tool first.
- The Fabric command tree and tooltip mixins are not ported.

These are tracked as follow-up work, not as finished parity.
