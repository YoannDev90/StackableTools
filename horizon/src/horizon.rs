use mod_api::serde_json::{Map, Value};

use crate::{
    category::StackingCategory,
    config::StackingConfig,
    rules::{self, StackingDecision},
};

pub const MAX_STACK_SIZE_COMPONENT: &str = "minecraft:max_stack_size";

pub fn short_id(item_id: &str) -> &str {
    item_id.split_once(':').map_or(item_id, |(_, path)| path)
}

pub fn category_for(item_id: &str, components: &Map<String, Value>) -> Option<StackingCategory> {
    let path = short_id(item_id);
    if path == "elytra" {
        Some(StackingCategory::Elytra)
    } else if path.ends_with("_sword") || path == "trident" {
        Some(StackingCategory::Weapons)
    } else if components.contains_key("minecraft:tool") {
        Some(StackingCategory::Tools)
    } else if components.contains_key("minecraft:equippable") {
        Some(StackingCategory::Armors)
    } else if path.ends_with("potion") || components.contains_key("minecraft:potion_contents") {
        Some(StackingCategory::Potions)
    } else if path == "enchanted_book" {
        Some(StackingCategory::EnchantedBooks)
    } else {
        None
    }
}

fn in_known_tag(item_id: &str, tag: &str, category: Option<StackingCategory>) -> bool {
    let path = short_id(item_id);
    match tag.trim_start_matches('#') {
        "minecraft:tools" => matches!(
            category,
            Some(StackingCategory::Tools | StackingCategory::Weapons)
        ),
        "minecraft:swords" => path.ends_with("_sword"),
        "minecraft:axes" => path.ends_with("_axe"),
        "minecraft:pickaxes" => path.ends_with("_pickaxe"),
        "minecraft:shovels" => path.ends_with("_shovel"),
        "minecraft:hoes" => path.ends_with("_hoe"),
        "minecraft:trimmable_armor" | "minecraft:enchantable/armor" => {
            category == Some(StackingCategory::Armors)
        }
        "minecraft:enchantable/weapon" => category == Some(StackingCategory::Weapons),
        "minecraft:enchantable/mining" => category == Some(StackingCategory::Tools),
        "minecraft:enchantable/durability" => matches!(
            category,
            Some(
                StackingCategory::Tools
                    | StackingCategory::Weapons
                    | StackingCategory::Armors
                    | StackingCategory::Elytra
            )
        ),
        _ => false,
    }
}

pub fn decision_for(
    item_id: &str,
    components: &Map<String, Value>,
    config: &StackingConfig,
) -> StackingDecision {
    let category = category_for(item_id, components);
    let short = short_id(item_id);
    let manual = config
        .manual_item_ids
        .iter()
        .any(|id| id == item_id || id == short);
    rules::evaluate(
        item_id,
        short,
        category,
        manual,
        |tag| in_known_tag(item_id, tag, category),
        config,
    )
}

pub fn apply_to_components(
    item_id: &str,
    components: &mut Map<String, Value>,
    config: &StackingConfig,
) -> Option<u32> {
    let decision = decision_for(item_id, components, config);
    if !decision.stackable {
        return None;
    }

    let max = decision.max_stack_size;
    components.insert(MAX_STACK_SIZE_COMPONENT.to_owned(), Value::from(max));
    Some(max)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn components(json: &str) -> Map<String, Value> {
        mod_api::serde_json::from_str(json).unwrap()
    }

    #[test]
    fn categories_are_derived_from_components_and_ids() {
        assert_eq!(
            category_for(
                "minecraft:diamond_sword",
                &components(r#"{"minecraft:tool":{}}"#)
            ),
            Some(StackingCategory::Weapons)
        );
        assert_eq!(
            category_for(
                "minecraft:diamond_pickaxe",
                &components(r#"{"minecraft:tool":{}}"#)
            ),
            Some(StackingCategory::Tools)
        );
        assert_eq!(
            category_for(
                "minecraft:diamond_chestplate",
                &components(r#"{"minecraft:equippable":{}}"#)
            ),
            Some(StackingCategory::Armors)
        );
        assert_eq!(
            category_for(
                "minecraft:elytra",
                &components(r#"{"minecraft:equippable":{}}"#)
            ),
            Some(StackingCategory::Elytra)
        );
        assert_eq!(
            category_for(
                "minecraft:potion",
                &components(r#"{"minecraft:potion_contents":{}}"#)
            ),
            Some(StackingCategory::Potions)
        );
        assert_eq!(
            category_for("minecraft:enchanted_book", &components("{}")),
            Some(StackingCategory::EnchantedBooks)
        );
    }

    #[test]
    fn category_limits_are_written_as_default_components() {
        let config = StackingConfig::default();
        let mut tool = components(r#"{"minecraft:tool":{}}"#);
        assert_eq!(
            apply_to_components("minecraft:diamond_pickaxe", &mut tool, &config),
            Some(8)
        );
        assert_eq!(tool[MAX_STACK_SIZE_COMPONENT], Value::from(8));

        let mut sword = components(r#"{"minecraft:tool":{}}"#);
        assert_eq!(
            apply_to_components("minecraft:diamond_sword", &mut sword, &config),
            Some(1)
        );
        assert_eq!(sword[MAX_STACK_SIZE_COMPONENT], Value::from(1));
    }

    #[test]
    fn overrides_win_over_category_limits() {
        let mut config = StackingConfig::default();
        config
            .overrides
            .insert("minecraft:diamond_pickaxe".to_owned(), 32);
        config.overrides.insert("#minecraft:swords".to_owned(), 3);
        let mut pickaxe = components(r#"{"minecraft:tool":{}}"#);
        assert_eq!(
            apply_to_components("minecraft:diamond_pickaxe", &mut pickaxe, &config),
            Some(32)
        );
        let mut sword = components(r#"{"minecraft:tool":{}}"#);
        assert_eq!(
            apply_to_components("minecraft:diamond_sword", &mut sword, &config),
            Some(3)
        );
    }

    #[test]
    fn excluded_items_keep_their_defaults() {
        let mut config = StackingConfig::default();
        config
            .excluded_item_ids
            .push("minecraft:diamond_pickaxe".to_owned());
        let mut tool = components(r#"{"minecraft:tool":{}}"#);
        assert_eq!(
            apply_to_components("minecraft:diamond_pickaxe", &mut tool, &config),
            None
        );
        assert!(!tool.contains_key(MAX_STACK_SIZE_COMPONENT));
    }

    #[test]
    fn manual_items_use_the_general_limit() {
        let mut config = StackingConfig::default();
        config
            .manual_item_ids
            .push("minecraft:ender_pearl".to_owned());
        let mut pearl = components("{}");
        assert_eq!(
            apply_to_components("minecraft:ender_pearl", &mut pearl, &config),
            Some(64)
        );
    }
}
