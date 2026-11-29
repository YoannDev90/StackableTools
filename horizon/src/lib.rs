//! StackableTools for Horizon (Minecraft 26.3, Rust).
//!
//! The item table is changed through Horizon's `modify_default_components` hook,
//! which is NeoForge's `ModifyDefaultComponentsEvent`. The same rule engine and
//! TOML configuration as the Fabric implementation decide each item's limit.

pub mod category;
pub mod config;
pub mod horizon;
pub mod rules;

use mod_api::{self, DataLoadContext, Hooks, ModifyDefaultComponentsEvent};

/// The native mixin calls this from `ItemStack.validateComponents`: the vanilla
/// rule still applies while StackableTools is disabled.
pub fn allow_damageable_stack(has_max_damage: bool, max_stack_size: i64) -> bool {
    !has_max_damage || max_stack_size <= 1 || config::get().stacking.enable
}

#[derive(Default)]
struct Mod;

#[mod_api::horizon_mod]
impl Hooks for Mod {
    fn modify_default_components(
        &self,
        _context: &dyn DataLoadContext,
        event: &mut ModifyDefaultComponentsEvent<'_>,
    ) {
        let config = config::get();
        if !config.stacking.enable {
            return;
        }
        horizon::apply_to_components(event.item, event.components, &config.stacking);
    }
}
