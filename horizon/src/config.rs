use std::{
    collections::BTreeMap,
    fs,
    path::{Path, PathBuf},
    sync::OnceLock,
};

use serde::{Deserialize, Deserializer, Serialize, Serializer};
use toml::Value;

use crate::category::StackingCategory;

pub const CONFIG_PATH: &str = "config/stackabletools.toml";
pub const MAX_STACK_SIZE: i64 = 99;

#[derive(Debug, Clone, Default, PartialEq, Serialize, Deserialize)]
#[serde(default)]
pub struct StackableToolsConfig {
    pub logging: LoggingConfig,
    pub stacking: StackingConfig,
    #[serde(skip)]
    pub is_loaded: bool,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
#[serde(default)]
pub struct LoggingConfig {
    pub enable: bool,
    pub level: String,
}

impl Default for LoggingConfig {
    fn default() -> Self {
        Self {
            enable: true,
            level: "INFO".to_owned(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
#[serde(default)]
pub struct StackingConfig {
    pub enable: bool,
    pub max_stack_size: i64,
    pub max_tool_stack_size: i64,
    pub max_potion_stack_size: i64,
    pub max_enchanted_book_stack_size: i64,
    pub max_weapon_stack_size: i64,
    pub max_elytra_stack_size: i64,
    pub max_armor_piece_stack_size: i64,
    #[serde(
        default = "default_categories",
        deserialize_with = "deserialize_categories",
        serialize_with = "serialize_categories"
    )]
    pub active_categories: Vec<StackingCategory>,
    pub excluded_item_ids: Vec<String>,
    pub manual_item_ids: Vec<String>,
    #[serde(
        default,
        deserialize_with = "deserialize_overrides",
        serialize_with = "serialize_overrides"
    )]
    pub overrides: BTreeMap<String, i64>,
}

impl Default for StackingConfig {
    fn default() -> Self {
        Self {
            enable: true,
            max_stack_size: 64,
            max_tool_stack_size: 8,
            max_potion_stack_size: 16,
            max_enchanted_book_stack_size: 4,
            max_weapon_stack_size: 1,
            max_elytra_stack_size: 1,
            max_armor_piece_stack_size: 1,
            active_categories: default_categories(),
            excluded_item_ids: Vec::new(),
            manual_item_ids: Vec::new(),
            overrides: BTreeMap::new(),
        }
    }
}

fn default_categories() -> Vec<StackingCategory> {
    vec![
        StackingCategory::Tools,
        StackingCategory::Potions,
        StackingCategory::EnchantedBooks,
        StackingCategory::Weapons,
        StackingCategory::Armors,
        StackingCategory::Elytra,
    ]
}

fn deserialize_categories<'de, D>(deserializer: D) -> Result<Vec<StackingCategory>, D::Error>
where
    D: Deserializer<'de>,
{
    let raw = Vec::<String>::deserialize(deserializer)?;
    Ok(raw
        .iter()
        .filter_map(|value| StackingCategory::parse(value))
        .collect())
}

fn serialize_categories<S>(
    categories: &[StackingCategory],
    serializer: S,
) -> Result<S::Ok, S::Error>
where
    S: Serializer,
{
    let raw: Vec<&str> = categories.iter().map(|category| category.key()).collect();
    raw.serialize(serializer)
}

fn is_valid_override_key(key: &str) -> bool {
    let (tag, id) = match key.strip_prefix('#') {
        Some(id) => (true, id),
        None => (false, key),
    };
    let (namespace, path) = match id.split_once(':') {
        Some(parts) => parts,
        None => return false,
    };
    let valid_namespace = !namespace.is_empty()
        && namespace
            .bytes()
            .all(|b| b.is_ascii_lowercase() || b.is_ascii_digit() || b"_.-".contains(&b));
    let valid_path = !path.is_empty()
        && path
            .bytes()
            .all(|b| b.is_ascii_lowercase() || b.is_ascii_digit() || b"_./-".contains(&b));
    valid_namespace && valid_path && (!tag || key.starts_with('#'))
}

fn deserialize_overrides<'de, D>(deserializer: D) -> Result<BTreeMap<String, i64>, D::Error>
where
    D: Deserializer<'de>,
{
    let raw = BTreeMap::<String, Value>::deserialize(deserializer)?;
    let mut overrides = BTreeMap::new();
    for (key, value) in raw {
        let key = key.trim();
        if !is_valid_override_key(key) {
            continue;
        }
        let parsed = match value {
            Value::Integer(value) => Some(value),
            Value::String(value) => value.trim().parse::<i64>().ok(),
            _ => None,
        };
        if let Some(value) = parsed {
            overrides.insert(key.to_owned(), value.clamp(0, MAX_STACK_SIZE));
        }
    }
    Ok(overrides)
}

fn serialize_overrides<S>(
    overrides: &BTreeMap<String, i64>,
    serializer: S,
) -> Result<S::Ok, S::Error>
where
    S: Serializer,
{
    overrides.serialize(serializer)
}

fn sanitize_size(value: i64) -> i64 {
    value.clamp(1, MAX_STACK_SIZE)
}

impl StackingConfig {
    fn sanitize(&mut self) {
        self.max_stack_size = sanitize_size(self.max_stack_size);
        self.max_tool_stack_size = sanitize_size(self.max_tool_stack_size);
        self.max_potion_stack_size = sanitize_size(self.max_potion_stack_size);
        self.max_enchanted_book_stack_size = sanitize_size(self.max_enchanted_book_stack_size);
        self.max_weapon_stack_size = sanitize_size(self.max_weapon_stack_size);
        self.max_elytra_stack_size = sanitize_size(self.max_elytra_stack_size);
        self.max_armor_piece_stack_size = sanitize_size(self.max_armor_piece_stack_size);
        if self.active_categories.is_empty() {
            self.active_categories = default_categories();
        }
        self.excluded_item_ids.retain(|id| !id.trim().is_empty());
        self.manual_item_ids.retain(|id| !id.trim().is_empty());
        self.overrides.retain(|key, _| is_valid_override_key(key));
        for value in self.overrides.values_mut() {
            *value = (*value).clamp(0, MAX_STACK_SIZE);
        }
    }
}

impl StackableToolsConfig {
    fn sanitize(&mut self) {
        self.stacking.sanitize();
        self.logging.level = self.logging.level.trim().to_ascii_uppercase();
    }

    pub fn from_toml(text: &str) -> Result<Self, toml::de::Error> {
        let mut config: Self = toml::from_str(text)?;
        config.sanitize();
        config.is_loaded = true;
        Ok(config)
    }

    pub fn to_toml(&self) -> Result<String, toml::ser::Error> {
        toml::to_string_pretty(self)
    }

    pub fn load(path: &Path) -> Result<Self, String> {
        let text = fs::read_to_string(path).map_err(|error| error.to_string())?;
        Self::from_toml(&text).map_err(|error| error.to_string())
    }

    pub fn save(&self, path: &Path) -> Result<(), String> {
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent).map_err(|error| error.to_string())?;
        }
        let text = self.to_toml().map_err(|error| error.to_string())?;
        fs::write(path, text).map_err(|error| error.to_string())
    }
}

fn load_or_default(path: &Path) -> StackableToolsConfig {
    if path.is_file() {
        match StackableToolsConfig::load(path) {
            Ok(config) => {
                log::info!("Configuration loaded from {}", path.display());
                return config;
            }
            Err(error) => {
                log::error!("Could not load {}: {error}", path.display());
            }
        }
    }

    let config = StackableToolsConfig {
        is_loaded: true,
        ..StackableToolsConfig::default()
    };
    if let Err(error) = config.save(path) {
        log::warn!("Could not write default configuration: {error}");
    }
    config
}

static CACHE: OnceLock<StackableToolsConfig> = OnceLock::new();

pub fn get() -> &'static StackableToolsConfig {
    CACHE.get_or_init(|| load_or_default(Path::new(CONFIG_PATH)))
}

pub fn path() -> PathBuf {
    PathBuf::from(CONFIG_PATH)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn defaults_match_the_fabric_contract() {
        let config = StackableToolsConfig::default();
        assert_eq!(config.stacking.max_stack_size, 64);
        assert_eq!(config.stacking.max_tool_stack_size, 8);
        assert_eq!(config.stacking.max_potion_stack_size, 16);
        assert_eq!(config.stacking.max_enchanted_book_stack_size, 4);
        assert_eq!(config.stacking.active_categories.len(), 6);
    }

    #[test]
    fn toml_keys_and_aliases_are_read() {
        let config = StackableToolsConfig::from_toml(
            r##"
            [stacking]
            enable = true
            max_tool_stack_size = 12
            active_categories = ["tools", "enchanted_books", "armour", "weapons"]

            [stacking.overrides]
            "minecraft:stick" = 32
            "#minecraft:swords" = "2"
            "#minecraft:axes" = 3
            "bad key" = 4
            "##,
        )
        .unwrap();
        assert_eq!(config.stacking.max_tool_stack_size, 12);
        assert_eq!(config.stacking.active_categories.len(), 4);
        assert_eq!(config.stacking.overrides["minecraft:stick"], 32);
        assert_eq!(config.stacking.overrides["#minecraft:swords"], 2);
        assert_eq!(config.stacking.overrides["#minecraft:axes"], 3);
        assert!(!config.stacking.overrides.contains_key("bad key"));
    }

    #[test]
    fn values_are_sanitized() {
        let config = StackableToolsConfig::from_toml(
            r##"
            [stacking]
            max_stack_size = 500
            max_weapon_stack_size = 0
            active_categories = []

            [stacking.overrides]
            "minecraft:stick" = 500
            "#minecraft:swords" = -4
            "##,
        )
        .unwrap();
        assert_eq!(config.stacking.max_stack_size, 99);
        assert_eq!(config.stacking.max_weapon_stack_size, 1);
        assert_eq!(config.stacking.active_categories.len(), 6);
        assert_eq!(config.stacking.overrides["minecraft:stick"], 99);
        assert_eq!(config.stacking.overrides["#minecraft:swords"], 0);
    }

    #[test]
    fn round_trip_preserves_the_user_configuration() {
        let mut config = StackableToolsConfig::default();
        config.stacking.max_tool_stack_size = 12;
        config
            .stacking
            .overrides
            .insert("minecraft:stick".to_owned(), 32);
        let text = config.to_toml().unwrap();
        let loaded = StackableToolsConfig::from_toml(&text).unwrap();
        assert_eq!(loaded.stacking, config.stacking);
    }
}
