package stackabletools

import java.lang.reflect.Method

import net.minecraft.test.GameTest
import net.minecraft.test.TestContext
import net.minecraft.item.ItemStack
import net.minecraft.item.Items
import net.minecraft.block.Blocks

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest
import stackabletools.StackableToolsUtils
import stackabletools.config.ConfigManager
import stackabletools.config.StackableToolsConfig
import stackabletools.config.StackingCategory

/**
 * Server-side game tests for StackableTools mod.
 * Tests core functionality like item stacking logic and configuration.
 */
public class StackableToolsGameTest : FabricGameTest {
	
	/**
	 * Test that two identical diamond pickaxes can be stacked.
	 */
	@GameTest(templateName = "fabric-gametest-api-v1:empty")
	public fun testIdenticalToolsCanStack(context: TestContext) {
		val pickaxe1 = ItemStack(Items.DIAMOND_PICKAXE, 1)
		val pickaxe2 = ItemStack(Items.DIAMOND_PICKAXE, 1)
		
		if (StackableToolsUtils.canStackItems(pickaxe1, pickaxe2)) {
			context.complete()
		} else {
			context.throwGameTestException("Identical diamond pickaxes should be stackable")
		}
	}

	/**
	 * Test that damaged tools cannot be stacked.
	 */
	@GameTest(templateName = "fabric-gametest-api-v1:empty")
	public fun testDamagedToolsCannotStack(context: TestContext) {
		val pickaxe1 = ItemStack(Items.DIAMOND_PICKAXE, 1)
		val pickaxe2 = ItemStack(Items.DIAMOND_PICKAXE, 1)
		val pickaxe3 = ItemStack(Items.DIAMOND_PICKAXE, 1)

		// Damage two pickaxes to the same durability value
		pickaxe2.damage = 5
		pickaxe3.damage = 5

		val freshVsDamaged = !StackableToolsUtils.canStackItems(pickaxe1, pickaxe2)
		val sameDamage = !StackableToolsUtils.canStackItems(pickaxe2, pickaxe3)

		if (freshVsDamaged && sameDamage) {
			context.complete()
		} else {
			context.throwGameTestException("Damaged tools must never stack, including equal-damage stacks")
		}
	}

	/**
	 * Test that different item types cannot be stacked.
	 */
	@GameTest(templateName = "fabric-gametest-api-v1:empty")
	public fun testDifferentItemsCannotStack(context: TestContext) {
		val pickaxe = ItemStack(Items.DIAMOND_PICKAXE, 1)
		val axe = ItemStack(Items.DIAMOND_AXE, 1)
		
		if (!StackableToolsUtils.canStackItems(pickaxe, axe)) {
			context.complete()
		} else {
			context.throwGameTestException("Different tool types should not be stackable")
		}
	}

	/**
	 * Test that empty stacks cannot be stacked.
	 */
	@GameTest(templateName = "fabric-gametest-api-v1:empty")
	public fun testEmptyStacksCannotStack(context: TestContext) {
		val pickaxe = ItemStack(Items.DIAMOND_PICKAXE, 1)
		val empty = ItemStack.EMPTY
		
		if (!StackableToolsUtils.canStackItems(pickaxe, empty)) {
			context.complete()
		} else {
			context.throwGameTestException("Empty stacks should not be stackable")
		}
	}

	/**
	 * Test that diamond pickaxes are identified as stackable when tools category is active.
	 */
	@GameTest(templateName = "fabric-gametest-api-v1:empty")
	public fun testToolsAreStackableWhenCategoryActive(context: TestContext) {
		val pickaxe = ItemStack(Items.DIAMOND_PICKAXE, 1)
		
		if (StackableToolsUtils.isStackableItem(pickaxe)) {
			context.complete()
		} else {
			context.throwGameTestException("Diamond pickaxe should be stackable when tools category is active")
		}
	}

	/**
	 * Test that potions are identified as stackable when potions category is active.
	 */
	@GameTest(templateName = "fabric-gametest-api-v1:empty")
	public fun testPotionsAreStackableWhenCategoryActive(context: TestContext) {
		val potion = ItemStack(Items.POTION, 1)
		
		if (StackableToolsUtils.isStackableItem(potion)) {
			context.complete()
		} else {
			context.throwGameTestException("Potion should be stackable when potions category is active")
		}
	}

	/**
	 * Test that enchanted books are identified as stackable when enchanted books category is active.
	 */
	@GameTest(templateName = "fabric-gametest-api-v1:empty")
	public fun testEnchantedBooksAreStackable(context: TestContext) {
		val enchantedBook = ItemStack(Items.ENCHANTED_BOOK, 1)
		
		if (StackableToolsUtils.isStackableItem(enchantedBook)) {
			context.complete()
		} else {
			context.throwGameTestException("Enchanted book should be stackable")
		}
	}

	/**
	 * Test that weapons (swords) are identified as stackable when weapons category is active.
	 */
	@GameTest(templateName = "fabric-gametest-api-v1:empty")
	public fun testWeaponsAreStackableWhenCategoryActive(context: TestContext) {
		val sword = ItemStack(Items.DIAMOND_SWORD, 1)
		
		if (StackableToolsUtils.isStackableItem(sword)) {
			context.complete()
		} else {
			context.throwGameTestException("Diamond sword should be stackable when weapons category is active")
		}
	}

	/**
	 * Test that armor pieces are identified as stackable when armors category is active.
	 */
	@GameTest(templateName = "fabric-gametest-api-v1:empty")
	public fun testArmorIsStackableWhenCategoryActive(context: TestContext) {
		val helmet = ItemStack(Items.DIAMOND_HELMET, 1)
		
		if (StackableToolsUtils.isStackableItem(helmet)) {
			context.complete()
		} else {
			context.throwGameTestException("Diamond helmet should be stackable when armors category is active")
		}
	}

	/**
	 * Test that elytra is identified as stackable when elytra category is active.
	 */
	@GameTest(templateName = "fabric-gametest-api-v1:empty")
	public fun testElytraIsStackableWhenCategoryActive(context: TestContext) {
		val elytra = ItemStack(Items.ELYTRA, 1)
		
		if (StackableToolsUtils.isStackableItem(elytra)) {
			context.complete()
		} else {
			context.throwGameTestException("Elytra should be stackable when elytra category is active")
		}
	}

	/**
	 * Test that regular items (like dirt) are not stackable.
	 */
	@GameTest(templateName = "fabric-gametest-api-v1:empty")
	public fun testRegularItemsNotStackable(context: TestContext) {
		val dirt = ItemStack(Items.DIRT, 1)
		
		if (!StackableToolsUtils.isStackableItem(dirt)) {
			context.complete()
		} else {
			context.throwGameTestException("Dirt should not be stackable by default")
		}
	}

	/**
	 * Test that empty stacks are not stackable.
	 */
	@GameTest(templateName = "fabric-gametest-api-v1:empty")
	public fun testEmptyStackNotStackable(context: TestContext) {
		val empty = ItemStack.EMPTY
		
		if (!StackableToolsUtils.isStackableItem(empty)) {
			context.complete()
		} else {
			context.throwGameTestException("Empty stack should not be stackable")
		}
	}

	/**
	 * Test that two identical swords without damage can be stacked.
	 */
	@GameTest(templateName = "fabric-gametest-api-v1:empty")
	public fun testIdenticalSwordsCanStack(context: TestContext) {
		val sword1 = ItemStack(Items.DIAMOND_SWORD, 1)
		val sword2 = ItemStack(Items.DIAMOND_SWORD, 1)
		
		if (StackableToolsUtils.canStackItems(sword1, sword2)) {
			context.complete()
		} else {
			context.throwGameTestException("Identical swords without damage should be stackable")
		}
	}

	/**
	 * Test that armor pieces with different damage levels cannot be stacked.
	 */
	@GameTest(templateName = "fabric-gametest-api-v1:empty")
	public fun testDifferentlyDamagedArmorCannotStack(context: TestContext) {
		val helmet1 = ItemStack(Items.DIAMOND_HELMET, 1)
		val helmet2 = ItemStack(Items.DIAMOND_HELMET, 1)
		
		helmet2.damage = 10
		
		if (!StackableToolsUtils.canStackItems(helmet1, helmet2)) {
			context.complete()
		} else {
			context.throwGameTestException("Armor with different damage levels should not be stackable")
		}
	}

	/**
	 * Override to prepare the test environment before each test method.
	 */
        @GameTest(templateName = "fabric-gametest-api-v1:empty")
        public fun testItemOverrideWinsOverTagAndCategory(context: TestContext) {
                val cfg = StackableToolsConfig.getDefault().stacking.copy(
                        overrides = mapOf(
                                "minecraft:diamond_pickaxe" to 2L,
                                "#minecraft:tools" to 6L
                        )
                )
                val decision = StackingRuleEngine.evaluate(
                        "minecraft:diamond_pickaxe",
                        "diamond_pickaxe",
                        StackingCategory.TOOLS,
                        false,
                        { tag -> tag == "#minecraft:tools" },
                        cfg
                )
                if (decision.source == StackingRuleSource.ITEM_OVERRIDE && decision.maxStackSize == 2) {
                        context.complete()
                } else {
                        context.throwGameTestException("Exact item override must win over tags and categories")
                }
        }

        @GameTest(templateName = "fabric-gametest-api-v1:empty")
        public fun testTagOverrideUsesLowestMatchingMax(context: TestContext) {
                val cfg = StackableToolsConfig.getDefault().stacking.copy(
                        overrides = mapOf(
                                "#minecraft:tools" to 6L,
                                "#minecraft:swords" to 4L
                        )
                )
                val decision = StackingRuleEngine.evaluate(
                        "minecraft:wooden_sword",
                        "wooden_sword",
                        StackingCategory.WEAPONS,
                        false,
                        { tag -> tag == "#minecraft:tools" || tag == "#minecraft:swords" },
                        cfg
                )
                if (decision.source == StackingRuleSource.TAG_OVERRIDE &&
                        decision.maxStackSize == 4 &&
                        decision.matchedRule == "#minecraft:swords") {
                        context.complete()
                } else {
                        context.throwGameTestException("The lowest matching tag override must be selected")
                }
        }

        @GameTest(templateName = "fabric-gametest-api-v1:empty")
        public fun testExcludedWinsOverOverride(context: TestContext) {
                val cfg = StackableToolsConfig.getDefault().stacking.copy(
                        excludedItemIds = listOf("minecraft:diamond_pickaxe"),
                        overrides = mapOf("minecraft:diamond_pickaxe" to 4L)
                )
                val decision = StackingRuleEngine.evaluate(
                        "minecraft:diamond_pickaxe",
                        "diamond_pickaxe",
                        StackingCategory.TOOLS,
                        false,
                        { false },
                        cfg
                )
                if (decision.source == StackingRuleSource.EXCLUDED && !decision.stackable) {
                        context.complete()
                } else {
                        context.throwGameTestException("Excluded items must ignore overrides")
                }
        }

        @GameTest(templateName = "fabric-gametest-api-v1:empty")
        public fun testManualFallbackUsesGlobalMax(context: TestContext) {
                val cfg = StackableToolsConfig.getDefault().stacking.copy(
                        activeCategories = emptyList(),
                        manualStackableItemIds = listOf("minecraft:dirt"),
                        maxStackSize = 12L
                )
                val decision = StackingRuleEngine.evaluate(
                        "minecraft:dirt",
                        "dirt",
                        null,
                        true,
                        { false },
                        cfg
                )
                if (decision.source == StackingRuleSource.MANUAL && decision.maxStackSize == 12) {
                        context.complete()
                } else {
                        context.throwGameTestException("Manual items must fall back to the global stack size")
                }
        }

        @GameTest(templateName = "fabric-gametest-api-v1:empty")
        public fun testDisabledConfigRejectsStacking(context: TestContext) {
                val cfg = StackableToolsConfig.getDefault().stacking.copy(enable = false)
                val decision = StackingRuleEngine.evaluate(
                        "minecraft:diamond_pickaxe",
                        "diamond_pickaxe",
                        StackingCategory.TOOLS,
                        false,
                        { true },
                        cfg
                )
                if (decision.source == StackingRuleSource.DISABLED && !decision.stackable) {
                        context.complete()
                } else {
                        context.throwGameTestException("Disabled stacking must reject all items")
                }
        }

        @GameTest(templateName = "fabric-gametest-api-v1:empty")
        public fun testZeroOverrideDisablesItem(context: TestContext) {
                val cfg = StackableToolsConfig.getDefault().stacking.copy(
                        overrides = mapOf("minecraft:dirt" to 0L)
                )
                val decision = StackingRuleEngine.evaluate(
                        "minecraft:dirt",
                        "dirt",
                        null,
                        false,
                        { false },
                        cfg
                )
                if (decision.source == StackingRuleSource.ITEM_OVERRIDE && !decision.stackable) {
                        context.complete()
                } else {
                        context.throwGameTestException("A zero item override must disable the item")
                }
        }

	override fun invokeTestMethod(context: TestContext, method: Method) {
		try {
			ConfigManager.loadConfig()
			method.invoke(this, context)
		} catch (e: java.lang.reflect.InvocationTargetException) {
			context.throwGameTestException("Test failed: ${e.cause?.message ?: e.cause?.javaClass?.simpleName ?: "Unknown error"}")
		} catch (e: Exception) {
			context.throwGameTestException("Test failed: ${e.message ?: e.javaClass.simpleName}")
		}
	}
}
