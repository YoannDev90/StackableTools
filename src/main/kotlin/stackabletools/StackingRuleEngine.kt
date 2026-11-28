package stackabletools

import stackabletools.config.StackableToolsConfig
import stackabletools.config.StackingCategory

enum class StackingRuleSource {
    DISABLED,
    EXCLUDED,
    ITEM_OVERRIDE,
    TAG_OVERRIDE,
    CATEGORY,
    MANUAL,
    DEFAULT
}

data class StackingDecision(
    val stackable: Boolean,
    val maxStackSize: Int,
    val source: StackingRuleSource,
    val matchedRule: String?,
    val category: StackingCategory?
)

/**
 * Evaluates item/tag overrides before category rules.
 * Priority: excluded > exact item override > matching tag override > category > manual > default.
 */
object StackingRuleEngine {

    fun evaluate(
        itemId: String,
        shortItemId: String,
        category: StackingCategory?,
        manual: Boolean,
        isInTag: (String) -> Boolean,
        config: StackableToolsConfig.StackingConfig
    ): StackingDecision {
        if (!config.enable) {
            return StackingDecision(false, maxFor(category, config), StackingRuleSource.DISABLED, null, category)
        }

        if (itemId in config.excludedItemIds || shortItemId in config.excludedItemIds) {
            return StackingDecision(false, maxFor(category, config), StackingRuleSource.EXCLUDED, itemId, category)
        }

        val itemOverride = config.overrides[itemId] ?: config.overrides[shortItemId]
        if (itemOverride != null) {
            return overrideDecision(itemOverride, StackingRuleSource.ITEM_OVERRIDE, itemId, category)
        }

        val matchingTag = config.overrides.entries
            .asSequence()
            .filter { it.key.startsWith("#") && isInTag(it.key) }
            .minByOrNull { it.value }
        if (matchingTag != null) {
            return overrideDecision(
                matchingTag.value,
                StackingRuleSource.TAG_OVERRIDE,
                matchingTag.key,
                category
            )
        }

        val active = config.activeCategories
        if (category != null && (StackingCategory.ALL in active || category in active)) {
            return StackingDecision(true, maxFor(category, config), StackingRuleSource.CATEGORY, category.key, category)
        }

        if (manual) {
            return StackingDecision(
                true,
                config.maxStackSize.toInt().coerceAtLeast(1),
                StackingRuleSource.MANUAL,
                null,
                category
            )
        }

        return StackingDecision(false, maxFor(category, config), StackingRuleSource.DEFAULT, null, category)
    }

    private fun overrideDecision(
        value: Long,
        source: StackingRuleSource,
        matched: String,
        category: StackingCategory?
    ): StackingDecision {
        val max = value.toInt().coerceIn(0, 99)
        return StackingDecision(max > 0, max.coerceAtLeast(1), source, matched, category)
    }

    private fun maxFor(category: StackingCategory?, config: StackableToolsConfig.StackingConfig): Int {
        val value = when (category) {
            StackingCategory.TOOLS -> config.maxToolStackSize
            StackingCategory.POTIONS -> config.maxPotionStackSize
            StackingCategory.ENCHANTED_BOOKS -> config.maxEnchantedBooksStackSize
            StackingCategory.WEAPONS -> config.maxWeaponsStackSize
            StackingCategory.ELYTRA -> config.maxElytraStackSize
            StackingCategory.ARMORS -> config.maxArmorPieceStackSize
            StackingCategory.ALL, null -> config.maxStackSize
        }
        return value.toInt().coerceAtLeast(1)
    }
}
