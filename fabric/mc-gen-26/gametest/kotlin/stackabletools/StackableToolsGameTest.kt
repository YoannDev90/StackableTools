package stackabletools

import java.lang.reflect.Method

import net.fabricmc.fabric.api.gametest.v1.GameTest
import net.minecraft.gametest.framework.GameTestHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker
import stackabletools.StackableToolsUtils
import stackabletools.config.ConfigManager
import stackabletools.config.StackableToolsConfig
import stackabletools.config.StackingCategory

public class StackableToolsGameTest : CustomTestMethodInvoker {

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testIdenticalToolsCanStack(context: GameTestHelper) {
		val pickaxe1 = ItemStack(Items.DIAMOND_PICKAXE, 1)
		val pickaxe2 = ItemStack(Items.DIAMOND_PICKAXE, 1)

		if (StackableToolsUtils.canStackItems(pickaxe1, pickaxe2)) {
			context.succeed()
		} else {
			context.fail("Identical diamond pickaxes should be stackable")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testDamagedToolsCannotStack(context: GameTestHelper) {
		val pickaxe1 = ItemStack(Items.DIAMOND_PICKAXE, 1)
		val pickaxe2 = ItemStack(Items.DIAMOND_PICKAXE, 1)
		val pickaxe3 = ItemStack(Items.DIAMOND_PICKAXE, 1)

		// Damage two pickaxes to the same durability value
		pickaxe2.damageValue = 5
		pickaxe3.damageValue = 5

		val freshVsDamaged = !StackableToolsUtils.canStackItems(pickaxe1, pickaxe2)
		val sameDamage = !StackableToolsUtils.canStackItems(pickaxe2, pickaxe3)

		if (freshVsDamaged && sameDamage) {
			context.succeed()
		} else {
			context.fail("Damaged tools must never stack, including equal-damage stacks")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testDifferentItemsCannotStack(context: GameTestHelper) {
		val pickaxe = ItemStack(Items.DIAMOND_PICKAXE, 1)
		val axe = ItemStack(Items.DIAMOND_AXE, 1)

		if (!StackableToolsUtils.canStackItems(pickaxe, axe)) {
			context.succeed()
		} else {
			context.fail("Different tool types should not be stackable")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testEmptyStacksCannotStack(context: GameTestHelper) {
		val pickaxe = ItemStack(Items.DIAMOND_PICKAXE, 1)
		val empty = ItemStack.EMPTY

		if (!StackableToolsUtils.canStackItems(pickaxe, empty)) {
			context.succeed()
		} else {
			context.fail("Empty stacks should not be stackable")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testToolsAreStackableWhenCategoryActive(context: GameTestHelper) {
		val pickaxe = ItemStack(Items.DIAMOND_PICKAXE, 1)

		if (StackableToolsUtils.isStackableItem(pickaxe)) {
			context.succeed()
		} else {
			context.fail("Diamond pickaxe should be stackable when tools category is active")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testPotionsAreStackableWhenCategoryActive(context: GameTestHelper) {
		val potion = ItemStack(Items.POTION, 1)

		if (StackableToolsUtils.isStackableItem(potion)) {
			context.succeed()
		} else {
			context.fail("Potion should be stackable when potions category is active")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testEnchantedBooksAreStackable(context: GameTestHelper) {
		val enchantedBook = ItemStack(Items.ENCHANTED_BOOK, 1)

		if (StackableToolsUtils.isStackableItem(enchantedBook)) {
			context.succeed()
		} else {
			context.fail("Enchanted book should be stackable")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testWeaponsAreStackableWhenCategoryActive(context: GameTestHelper) {
		val sword = ItemStack(Items.DIAMOND_SWORD, 1)

		if (StackableToolsUtils.isStackableItem(sword)) {
			context.succeed()
		} else {
			context.fail("Diamond sword should be stackable when weapons category is active")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testArmorIsStackableWhenCategoryActive(context: GameTestHelper) {
		val helmet = ItemStack(Items.DIAMOND_HELMET, 1)

		if (StackableToolsUtils.isStackableItem(helmet)) {
			context.succeed()
		} else {
			context.fail("Diamond helmet should be stackable when armors category is active")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testElytraIsStackableWhenCategoryActive(context: GameTestHelper) {
		val elytra = ItemStack(Items.ELYTRA, 1)

		if (StackableToolsUtils.isStackableItem(elytra)) {
			context.succeed()
		} else {
			context.fail("Elytra should be stackable when elytra category is active")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testRegularItemsNotStackable(context: GameTestHelper) {
		val dirt = ItemStack(Items.DIRT, 1)

		if (!StackableToolsUtils.isStackableItem(dirt)) {
			context.succeed()
		} else {
			context.fail("Dirt should not be stackable by default")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testEmptyStackNotStackable(context: GameTestHelper) {
		val empty = ItemStack.EMPTY

		if (!StackableToolsUtils.isStackableItem(empty)) {
			context.succeed()
		} else {
			context.fail("Empty stack should not be stackable")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testIdenticalSwordsCanStack(context: GameTestHelper) {
		val sword1 = ItemStack(Items.DIAMOND_SWORD, 1)
		val sword2 = ItemStack(Items.DIAMOND_SWORD, 1)

		if (StackableToolsUtils.canStackItems(sword1, sword2)) {
			context.succeed()
		} else {
			context.fail("Identical swords without damage should be stackable")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testDifferentlyDamagedArmorCannotStack(context: GameTestHelper) {
		val helmet1 = ItemStack(Items.DIAMOND_HELMET, 1)
		val helmet2 = ItemStack(Items.DIAMOND_HELMET, 1)

		helmet2.damageValue = 10

		if (!StackableToolsUtils.canStackItems(helmet1, helmet2)) {
			context.succeed()
		} else {
			context.fail("Armor with different damage levels should not be stackable")
		}
	}

        @GameTest(structure = "fabric-gametest-api-v1:empty")
        public fun testItemOverrideWinsOverTagAndCategory(context: GameTestHelper) {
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
                        context.succeed()
                } else {
                        context.fail("Exact item override must win over tags and categories")
                }
        }

        @GameTest(structure = "fabric-gametest-api-v1:empty")
        public fun testTagOverrideUsesLowestMatchingMax(context: GameTestHelper) {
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
                        context.succeed()
                } else {
                        context.fail("The lowest matching tag override must be selected")
                }
        }

        @GameTest(structure = "fabric-gametest-api-v1:empty")
        public fun testExcludedWinsOverOverride(context: GameTestHelper) {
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
                        context.succeed()
                } else {
                        context.fail("Excluded items must ignore overrides")
                }
        }

        @GameTest(structure = "fabric-gametest-api-v1:empty")
        public fun testManualFallbackUsesGlobalMax(context: GameTestHelper) {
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
                        context.succeed()
                } else {
                        context.fail("Manual items must fall back to the global stack size")
                }
        }

        @GameTest(structure = "fabric-gametest-api-v1:empty")
        public fun testDisabledConfigRejectsStacking(context: GameTestHelper) {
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
                        context.succeed()
                } else {
                        context.fail("Disabled stacking must reject all items")
                }
        }

        @GameTest(structure = "fabric-gametest-api-v1:empty")
        public fun testZeroOverrideDisablesItem(context: GameTestHelper) {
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
                        context.succeed()
                } else {
                        context.fail("A zero item override must disable the item")
                }
        }

	override fun invokeTestMethod(context: GameTestHelper, method: Method) {
		try {
			ConfigManager.loadConfig()
			method.invoke(this, context)
		} catch (e: java.lang.reflect.InvocationTargetException) {
			context.fail("Test failed: ${e.cause?.message ?: e.cause?.javaClass?.simpleName ?: "Unknown error"}")
		} catch (e: Exception) {
			context.fail("Test failed: ${e.message ?: e.javaClass.simpleName}")
		}
	}
}
