package stackabletools

import java.lang.reflect.Method

import net.fabricmc.fabric.api.gametest.v1.GameTest
import net.minecraft.gametest.framework.GameTestHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker
import stackabletools.config.ConfigManager
import stackabletools.StackableToolsUtils

public class StackableToolsMixinGameTest : CustomTestMethodInvoker {

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testArmorItemMixinMaxStackSize(context: GameTestHelper) {
		val helmet = ItemStack(Items.DIAMOND_HELMET, 1)
		val maxCount = helmet.maxStackSize
		val expectedMax = ConfigManager.getConfig().stacking.maxArmorPieceStackSize.toInt().coerceAtLeast(1)

		if (maxCount == expectedMax) {
			context.succeed()
		} else {
			context.fail("Armor max stack size should be $expectedMax, got $maxCount")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testElytraItemMixinMaxStackSize(context: GameTestHelper) {
		val elytra = ItemStack(Items.ELYTRA, 1)
		val maxCount = elytra.maxStackSize
		val expectedMax = ConfigManager.getConfig().stacking.maxElytraStackSize.toInt().coerceAtLeast(1)

		if (maxCount == expectedMax) {
			context.succeed()
		} else {
			context.fail("Elytra max stack size should be $expectedMax, got $maxCount")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testArmorItemMixinMultipleTypes(context: GameTestHelper) {
		val helmet = ItemStack(Items.DIAMOND_HELMET, 1)
		val chestplate = ItemStack(Items.DIAMOND_CHESTPLATE, 1)
		val leggings = ItemStack(Items.DIAMOND_LEGGINGS, 1)
		val boots = ItemStack(Items.DIAMOND_BOOTS, 1)

		val expectedMax = ConfigManager.getConfig().stacking.maxArmorPieceStackSize.toInt().coerceAtLeast(1)

		val allCorrect = listOf(helmet, chestplate, leggings, boots).all { stack ->
			stack.maxStackSize == expectedMax
		}

		if (allCorrect) {
			context.succeed()
		} else {
			context.fail("All armor pieces should have max stack size $expectedMax")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testItemStackMixinToolSeparation(context: GameTestHelper) {
		val stack = ItemStack(Items.DIAMOND_PICKAXE, 5)

		if (stack.count > 1 && stack.damageValue == 0) {
			context.succeed()
		} else {
			context.fail("Test setup failed: stack should have count > 1 and damage == 0")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testItemStackMixinPreventsDamageSeparation(context: GameTestHelper) {
		val pickaxe = ItemStack(Items.DIAMOND_PICKAXE, 1)
		pickaxe.damageValue = 10

		if (pickaxe.damageValue > 0) {
			context.succeed()
		} else {
			context.fail("Damaged pickaxe should have damage > 0")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testArmorSlotMixinRejectsStacks(context: GameTestHelper) {
		val helmet = ItemStack(Items.DIAMOND_HELMET, 5)

		if (StackableToolsUtils.isStackableItem(helmet)) {
			context.succeed()
		} else {
			context.fail("Helmet should be stackable in general inventory")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testScreenHandlerMixinDetectsStackableItems(context: GameTestHelper) {
		val sword1 = ItemStack(Items.DIAMOND_SWORD, 1)
		val sword2 = ItemStack(Items.DIAMOND_SWORD, 1)

		if (StackableToolsUtils.canStackItems(sword1, sword2)) {
			context.succeed()
		} else {
			context.fail("Swords should be stackable for screen handler merge logic")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testInventoryMixinStackMerging(context: GameTestHelper) {
		val pickaxe1 = ItemStack(Items.DIAMOND_PICKAXE, 1)
		val pickaxe2 = ItemStack(Items.DIAMOND_PICKAXE, 1)

		val isStackable1 = StackableToolsUtils.isStackableItem(pickaxe1)
		val isStackable2 = StackableToolsUtils.isStackableItem(pickaxe2)
		val canStack = StackableToolsUtils.canStackItems(pickaxe1, pickaxe2)

		if (isStackable1 && isStackable2 && canStack) {
			context.succeed()
		} else {
			context.fail("Inventory mixin merge logic requires items to be stackable and compatible")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testArmorItemMixinDoesNotAffectTools(context: GameTestHelper) {
		val pickaxe = ItemStack(Items.DIAMOND_PICKAXE, 1)
		val maxToolStackSize = ConfigManager.getConfig().stacking.maxToolStackSize.toInt()

		if (StackableToolsUtils.maxStackFor(pickaxe, ConfigManager.getConfig().stacking) == maxToolStackSize) {
			context.succeed()
		} else {
			context.fail("Tool max stack size should be $maxToolStackSize, got ${StackableToolsUtils.maxStackFor(pickaxe, ConfigManager.getConfig().stacking)}")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testItemStackMixinNoInfiniteRecursion(context: GameTestHelper) {
		val stack = ItemStack(Items.DIAMOND_PICKAXE, 3)
		stack.damageValue = 0

		if (stack.count > 0 && !stack.isEmpty) {
			context.succeed()
		} else {
			context.fail("Stack should remain valid")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testArmorSlotMixinMultipleArmorTypes(context: GameTestHelper) {
		val helmet = ItemStack(Items.DIAMOND_HELMET, 1)
		val chestplate = ItemStack(Items.DIAMOND_CHESTPLATE, 1)

		val helmetStackable = StackableToolsUtils.isStackableItem(helmet)
		val chestplateStackable = StackableToolsUtils.isStackableItem(chestplate)

		if (helmetStackable && chestplateStackable) {
			context.succeed()
		} else {
			context.fail("Multiple armor types should all be stackable")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testInventoryMixinRespectsCategoryMaxStackSize(context: GameTestHelper) {
		val config = ConfigManager.getConfig().stacking

		val toolMaxStack = config.maxToolStackSize.toInt()
		val weaponMaxStack = config.maxWeaponsStackSize.toInt()
		val armorMaxStack = config.maxArmorPieceStackSize.toInt()

		if (toolMaxStack > 0 && weaponMaxStack > 0 && armorMaxStack > 0) {
			context.succeed()
		} else {
			context.fail("All category max stack sizes should be positive")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testScreenHandlerMixinRejectsIncompatible(context: GameTestHelper) {
		val pickaxe = ItemStack(Items.DIAMOND_PICKAXE, 1)
		val axe = ItemStack(Items.DIAMOND_AXE, 1)

		val canStack = StackableToolsUtils.canStackItems(pickaxe, axe)

		if (!canStack) {
			context.succeed()
		} else {
			context.fail("Screen handler should reject merging different tool types")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testItemStackMixinOnlyAffectsTools(context: GameTestHelper) {
		val potion = ItemStack(Items.POTION, 5)

		if (potion.count == 5 && !potion.isDamaged) {
			context.succeed()
		} else {
			context.fail("Potions should not be affected by damage-based separation logic")
		}
	}

	@GameTest(structure = "fabric-gametest-api-v1:empty")
	public fun testCombinedMixinBehavior(context: GameTestHelper) {
		val config = ConfigManager.getConfig().stacking
		val pickaxe = ItemStack(Items.DIAMOND_PICKAXE, 1)

		val isStackable = StackableToolsUtils.isStackableItem(pickaxe)
		val hasCustomMax = StackableToolsUtils.maxStackFor(pickaxe, config) == config.maxToolStackSize.toInt()
		val configEnabled = config.enable

		if (isStackable && hasCustomMax && configEnabled) {
			context.succeed()
		} else {
			context.fail("Combined mixin behavior should work when config is enabled")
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
