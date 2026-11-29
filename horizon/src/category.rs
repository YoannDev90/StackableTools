use serde::{Deserialize, Deserializer, Serialize, Serializer};

#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash)]
pub enum StackingCategory {
    Tools,
    Potions,
    Armors,
    EnchantedBooks,
    Weapons,
    Elytra,
    All,
}

impl StackingCategory {
    pub const fn key(self) -> &'static str {
        match self {
            Self::Tools => "tools",
            Self::Potions => "potions",
            Self::Armors => "armors",
            Self::EnchantedBooks => "ench_book",
            Self::Weapons => "weapons",
            Self::Elytra => "elytra",
            Self::All => "all",
        }
    }

    pub fn parse(value: &str) -> Option<Self> {
        let normalized = value.trim().to_ascii_lowercase();
        match normalized.as_str() {
            "tools" | "tool" => Some(Self::Tools),
            "potions" | "potion" => Some(Self::Potions),
            "armors" | "armor" | "armours" | "armour" => Some(Self::Armors),
            "ench_book" | "enchant_book" | "enchanted_book" | "enchanted_books" => {
                Some(Self::EnchantedBooks)
            }
            "weapons" | "weapon" => Some(Self::Weapons),
            "elytra" => Some(Self::Elytra),
            "all" => Some(Self::All),
            _ => None,
        }
    }
}

impl Serialize for StackingCategory {
    fn serialize<S: Serializer>(&self, serializer: S) -> Result<S::Ok, S::Error> {
        serializer.serialize_str(self.key())
    }
}

impl<'de> Deserialize<'de> for StackingCategory {
    fn deserialize<D: Deserializer<'de>>(deserializer: D) -> Result<Self, D::Error> {
        let value = String::deserialize(deserializer)?;
        Self::parse(&value)
            .ok_or_else(|| serde::de::Error::custom(format!("unknown category {value:?}")))
    }
}
