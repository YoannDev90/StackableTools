use crate::{category::StackingCategory, config::StackingConfig};

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum StackingRuleSource {
    Disabled,
    Excluded,
    ItemOverride,
    TagOverride,
    Category,
    Manual,
    Default,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct StackingDecision {
    pub stackable: bool,
    pub max_stack_size: u32,
    pub source: StackingRuleSource,
    pub matched_rule: Option<String>,
    pub category: Option<StackingCategory>,
}

pub fn evaluate(
    item_id: &str,
    short_item_id: &str,
    category: Option<StackingCategory>,
    manual: bool,
    is_in_tag: impl Fn(&str) -> bool,
    config: &StackingConfig,
) -> StackingDecision {
    if !config.enable {
        return StackingDecision {
            stackable: false,
            max_stack_size: max_for(category, config),
            source: StackingRuleSource::Disabled,
            matched_rule: None,
            category,
        };
    }

    if config
        .excluded_item_ids
        .iter()
        .any(|id| id == item_id || id == short_item_id)
    {
        return StackingDecision {
            stackable: false,
            max_stack_size: max_for(category, config),
            source: StackingRuleSource::Excluded,
            matched_rule: Some(item_id.to_owned()),
            category,
        };
    }

    if let Some(value) = config
        .overrides
        .get(item_id)
        .or_else(|| config.overrides.get(short_item_id))
    {
        return override_decision(*value, StackingRuleSource::ItemOverride, item_id, category);
    }

    let matching_tag = config
        .overrides
        .iter()
        .filter(|(key, _)| key.starts_with('#') && is_in_tag(key))
        .min_by_key(|(_, value)| **value);

    if let Some((key, value)) = matching_tag {
        return override_decision(*value, StackingRuleSource::TagOverride, key, category);
    }

    if let Some(category) = category
        && (config.active_categories.contains(&StackingCategory::All)
            || config.active_categories.contains(&category))
    {
        return StackingDecision {
            stackable: true,
            max_stack_size: max_for(Some(category), config),
            source: StackingRuleSource::Category,
            matched_rule: Some(category.key().to_owned()),
            category: Some(category),
        };
    }

    if manual {
        return StackingDecision {
            stackable: true,
            max_stack_size: config.max_stack_size.max(1) as u32,
            source: StackingRuleSource::Manual,
            matched_rule: None,
            category,
        };
    }

    StackingDecision {
        stackable: false,
        max_stack_size: max_for(category, config),
        source: StackingRuleSource::Default,
        matched_rule: None,
        category,
    }
}

fn override_decision(
    value: i64,
    source: StackingRuleSource,
    matched: &str,
    category: Option<StackingCategory>,
) -> StackingDecision {
    let max = value.clamp(0, 99) as u32;
    StackingDecision {
        stackable: max > 0,
        max_stack_size: max.max(1),
        source,
        matched_rule: Some(matched.to_owned()),
        category,
    }
}

fn max_for(category: Option<StackingCategory>, config: &StackingConfig) -> u32 {
    let value = match category {
        Some(StackingCategory::Tools) => config.max_tool_stack_size,
        Some(StackingCategory::Potions) => config.max_potion_stack_size,
        Some(StackingCategory::EnchantedBooks) => config.max_enchanted_book_stack_size,
        Some(StackingCategory::Weapons) => config.max_weapon_stack_size,
        Some(StackingCategory::Elytra) => config.max_elytra_stack_size,
        Some(StackingCategory::Armors) => config.max_armor_piece_stack_size,
        Some(StackingCategory::All) | None => config.max_stack_size,
    };
    value.clamp(1, 99) as u32
}

#[cfg(test)]
mod tests {
    use super::*;

    fn evaluate_with(
        config: &StackingConfig,
        category: Option<StackingCategory>,
        tags: &[&str],
    ) -> StackingDecision {
        evaluate(
            "minecraft:test",
            "test",
            category,
            false,
            |tag| tags.contains(&tag),
            config,
        )
    }

    #[test]
    fn priority_is_excluded_override_tag_category_manual_default() {
        let mut config = StackingConfig::default();
        config.excluded_item_ids.push("minecraft:test".into());
        config.overrides.insert("minecraft:test".into(), 12);
        config.overrides.insert("#minecraft:swords".into(), 3);
        let excluded = evaluate_with(
            &config,
            Some(StackingCategory::Tools),
            &["#minecraft:swords"],
        );
        assert_eq!(excluded.source, StackingRuleSource::Excluded);
        assert!(!excluded.stackable);

        config.excluded_item_ids.clear();
        let exact = evaluate_with(
            &config,
            Some(StackingCategory::Tools),
            &["#minecraft:swords"],
        );
        assert_eq!(exact.source, StackingRuleSource::ItemOverride);
        assert_eq!(exact.max_stack_size, 12);

        config.overrides.remove("minecraft:test");
        let tag = evaluate_with(
            &config,
            Some(StackingCategory::Tools),
            &["#minecraft:swords"],
        );
        assert_eq!(tag.source, StackingRuleSource::TagOverride);
        assert_eq!(tag.max_stack_size, 3);

        config.overrides.clear();
        let category = evaluate_with(&config, Some(StackingCategory::Tools), &[]);
        assert_eq!(category.source, StackingRuleSource::Category);
        assert_eq!(category.max_stack_size, 8);
    }

    #[test]
    fn a_zero_override_disables_stacking() {
        let mut config = StackingConfig::default();
        config.overrides.insert("minecraft:test".into(), 0);
        let decision = evaluate_with(&config, Some(StackingCategory::Tools), &[]);
        assert!(!decision.stackable);
        assert_eq!(decision.max_stack_size, 1);
    }

    #[test]
    fn inactive_categories_fall_through_to_manual_and_default() {
        let config = StackingConfig {
            active_categories: vec![StackingCategory::Potions],
            ..StackingConfig::default()
        };
        let inactive = evaluate_with(&config, Some(StackingCategory::Tools), &[]);
        assert_eq!(inactive.source, StackingRuleSource::Default);
        assert!(!inactive.stackable);

        let manual = evaluate(
            "minecraft:test",
            "test",
            Some(StackingCategory::Tools),
            true,
            |_| false,
            &config,
        );
        assert_eq!(manual.source, StackingRuleSource::Manual);
        assert_eq!(manual.max_stack_size, 64);
    }

    #[test]
    fn all_enables_every_category() {
        let config = StackingConfig {
            active_categories: vec![StackingCategory::All],
            ..StackingConfig::default()
        };
        let decision = evaluate_with(&config, Some(StackingCategory::Armors), &[]);
        assert_eq!(decision.source, StackingRuleSource::Category);
        assert_eq!(decision.max_stack_size, 1);
    }

    #[test]
    fn a_disabled_config_reports_disabled() {
        let config = StackingConfig {
            enable: false,
            ..StackingConfig::default()
        };
        let decision = evaluate_with(&config, Some(StackingCategory::Tools), &[]);
        assert_eq!(decision.source, StackingRuleSource::Disabled);
        assert!(!decision.stackable);
    }
}
