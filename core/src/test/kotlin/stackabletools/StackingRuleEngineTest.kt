package stackabletools

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import stackabletools.config.StackableToolsConfig
import stackabletools.config.StackingCategory

class StackingRuleEngineTest {

    private val defaults = StackableToolsConfig.StackingConfig()

    @Test
    fun `disabled config disables stacking`() {
        val decision = StackingRuleEngine.evaluate(
            "minecraft:diamond_pickaxe",
            "diamond_pickaxe",
            StackingCategory.TOOLS,
            manual = false,
            isInTag = { false },
            config = defaults.copy(enable = false)
        )

        assertFalse(decision.stackable)
        assertEquals(StackingRuleSource.DISABLED, decision.source)
    }

    @Test
    fun `excluded item wins over category`() {
        val decision = StackingRuleEngine.evaluate(
            "minecraft:diamond_pickaxe",
            "diamond_pickaxe",
            StackingCategory.TOOLS,
            manual = false,
            isInTag = { false },
            config = defaults.copy(excludedItemIds = listOf("minecraft:diamond_pickaxe"))
        )

        assertFalse(decision.stackable)
        assertEquals(StackingRuleSource.EXCLUDED, decision.source)
    }

    @Test
    fun `item override wins over tag and category`() {
        val decision = StackingRuleEngine.evaluate(
            "minecraft:diamond_pickaxe",
            "diamond_pickaxe",
            StackingCategory.TOOLS,
            manual = false,
            isInTag = { true },
            config = defaults.copy(overrides = mapOf(
                "#minecraft:tools" to 12L,
                "minecraft:diamond_pickaxe" to 3L
            ))
        )

        assertTrue(decision.stackable)
        assertEquals(3, decision.maxStackSize)
        assertEquals(StackingRuleSource.ITEM_OVERRIDE, decision.source)
    }

    @Test
    fun `matching tag override applies when no item override exists`() {
        val decision = StackingRuleEngine.evaluate(
            "minecraft:iron_axe",
            "iron_axe",
            StackingCategory.TOOLS,
            manual = false,
            isInTag = { it == "#minecraft:tools" },
            config = defaults.copy(overrides = mapOf("#minecraft:tools" to 12L))
        )

        assertTrue(decision.stackable)
        assertEquals(12, decision.maxStackSize)
        assertEquals(StackingRuleSource.TAG_OVERRIDE, decision.source)
    }

    @Test
    fun `category uses category specific limit`() {
        val decision = StackingRuleEngine.evaluate(
            "minecraft:potion",
            "potion",
            StackingCategory.POTIONS,
            manual = false,
            isInTag = { false },
            config = defaults
        )

        assertTrue(decision.stackable)
        assertEquals(defaults.maxPotionStackSize.toInt(), decision.maxStackSize)
        assertEquals(StackingRuleSource.CATEGORY, decision.source)
    }

    @Test
    fun `manual entry can stack an uncategorized item`() {
        val decision = StackingRuleEngine.evaluate(
            "minecraft:stick",
            "stick",
            category = null,
            manual = true,
            isInTag = { false },
            config = defaults
        )

        assertTrue(decision.stackable)
        assertEquals(defaults.maxStackSize.toInt(), decision.maxStackSize)
        assertEquals(StackingRuleSource.MANUAL, decision.source)
    }
}
