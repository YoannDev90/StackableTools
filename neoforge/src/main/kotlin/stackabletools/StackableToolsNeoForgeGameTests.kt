package stackabletools

import com.mojang.serialization.MapCodec
import net.minecraft.core.Holder
import net.minecraft.gametest.framework.GameTestHelper
import net.minecraft.gametest.framework.GameTestInstance
import net.minecraft.gametest.framework.TestData
import net.minecraft.gametest.framework.TestEnvironmentDefinition
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.neoforged.neoforge.event.RegisterGameTestsEvent
import stackabletools.config.ConfigManager
import stackabletools.config.StackableToolsConfig
import stackabletools.config.StackingCategory

internal object StackableToolsNeoForgeGameTests {
    private const val MOD_ID = "stackabletools"
    private val emptyStructure = Identifier.withDefaultNamespace("empty")

    fun register(event: RegisterGameTestsEvent) {
        val environment = event.registerEnvironment(
            Identifier.fromNamespaceAndPath(MOD_ID, "default"),
            TestEnvironmentDefinition.AllOf()
        )

        fun add(name: String, test: (GameTestHelper) -> Unit) {
            val data = TestData(environment, emptyStructure, 20, 1, true)
            event.registerTest(
                Identifier.fromNamespaceAndPath(MOD_ID, name),
                ConsumerGameTest(test, data)
            )
        }

        add("identical_tools_can_stack") { context ->
            val first = ItemStack(Items.DIAMOND_PICKAXE, 1)
            val second = ItemStack(Items.DIAMOND_PICKAXE, 1)
            check(context, StackableToolsUtils.canStackItems(first, second), "Identical diamond pickaxes should be stackable")
        }

        add("damaged_tools_cannot_stack") { context ->
            val fresh = ItemStack(Items.DIAMOND_PICKAXE, 1)
            val damaged = ItemStack(Items.DIAMOND_PICKAXE, 1)
            val sameDamage = ItemStack(Items.DIAMOND_PICKAXE, 1)
            damaged.damageValue = 5
            sameDamage.damageValue = 5
            check(
                context,
                !StackableToolsUtils.canStackItems(fresh, damaged) &&
                    !StackableToolsUtils.canStackItems(damaged, sameDamage),
                "Damaged tools must never stack, including equal-damage stacks"
            )
        }

        add("different_items_cannot_stack") { context ->
            val pickaxe = ItemStack(Items.DIAMOND_PICKAXE, 1)
            val axe = ItemStack(Items.DIAMOND_AXE, 1)
            check(context, !StackableToolsUtils.canStackItems(pickaxe, axe), "Different tool types should not be stackable")
        }

        add("empty_stacks_cannot_stack") { context ->
            val pickaxe = ItemStack(Items.DIAMOND_PICKAXE, 1)
            check(context, !StackableToolsUtils.canStackItems(pickaxe, ItemStack.EMPTY), "Empty stacks should not be stackable")
        }

        add("tools_are_stackable") { context ->
            check(context, StackableToolsUtils.isStackableItem(ItemStack(Items.DIAMOND_PICKAXE, 1)), "Diamond pickaxe should be stackable")
        }

        add("potions_are_stackable") { context ->
            check(context, StackableToolsUtils.isStackableItem(ItemStack(Items.POTION, 1)), "Potion should be stackable")
        }

        add("enchanted_books_are_stackable") { context ->
            check(context, StackableToolsUtils.isStackableItem(ItemStack(Items.ENCHANTED_BOOK, 1)), "Enchanted book should be stackable")
        }

        add("weapons_are_stackable") { context ->
            check(context, StackableToolsUtils.isStackableItem(ItemStack(Items.DIAMOND_SWORD, 1)), "Diamond sword should be stackable")
        }

        add("armor_is_stackable") { context ->
            check(context, StackableToolsUtils.isStackableItem(ItemStack(Items.DIAMOND_HELMET, 1)), "Diamond helmet should be stackable")
        }

        add("elytra_is_stackable") { context ->
            check(context, StackableToolsUtils.isStackableItem(ItemStack(Items.ELYTRA, 1)), "Elytra should be stackable")
        }

        add("regular_items_are_not_stackable") { context ->
            check(context, !StackableToolsUtils.isStackableItem(ItemStack(Items.DIRT, 1)), "Dirt should not be stackable by default")
        }

        add("armor_mixin_sets_max_stack_size") { context ->
            val helmet = ItemStack(Items.DIAMOND_HELMET, 1)
            val expected = ConfigManager.getConfig().stacking.maxArmorPieceStackSize.toInt().coerceAtLeast(1)
            check(context, helmet.maxStackSize == expected, "Armor max stack size should be $expected, got ${helmet.maxStackSize}")
        }

        add("elytra_mixin_sets_max_stack_size") { context ->
            val elytra = ItemStack(Items.ELYTRA, 1)
            val expected = ConfigManager.getConfig().stacking.maxElytraStackSize.toInt().coerceAtLeast(1)
            check(context, elytra.maxStackSize == expected, "Elytra max stack size should be $expected, got ${elytra.maxStackSize}")
        }

        add("armor_mixin_covers_all_slots") { context ->
            val expected = ConfigManager.getConfig().stacking.maxArmorPieceStackSize.toInt().coerceAtLeast(1)
            val stacks = listOf(
                ItemStack(Items.DIAMOND_HELMET, 1),
                ItemStack(Items.DIAMOND_CHESTPLATE, 1),
                ItemStack(Items.DIAMOND_LEGGINGS, 1),
                ItemStack(Items.DIAMOND_BOOTS, 1)
            )
            check(context, stacks.all { it.maxStackSize == expected }, "All armor pieces should have max stack size $expected")
        }

        add("tool_mixin_uses_configured_max") { context ->
            val pickaxe = ItemStack(Items.DIAMOND_PICKAXE, 1)
            val expected = ConfigManager.getConfig().stacking.maxToolStackSize.toInt()
            check(
                context,
                StackableToolsUtils.maxStackFor(pickaxe, ConfigManager.getConfig().stacking) == expected,
                "Tool max stack size should be $expected"
            )
        }

        add("inventory_merge_accepts_compatible_tools") { context ->
            val first = ItemStack(Items.DIAMOND_PICKAXE, 1)
            val second = ItemStack(Items.DIAMOND_PICKAXE, 1)
            check(
                context,
                StackableToolsUtils.isStackableItem(first) &&
                    StackableToolsUtils.isStackableItem(second) &&
                    StackableToolsUtils.canStackItems(first, second),
                "Inventory merge should accept compatible tools"
            )
        }

        add("inventory_merge_rejects_incompatible_tools") { context ->
            val pickaxe = ItemStack(Items.DIAMOND_PICKAXE, 1)
            val axe = ItemStack(Items.DIAMOND_AXE, 1)
            check(context, !StackableToolsUtils.canStackItems(pickaxe, axe), "Inventory merge should reject different tools")
        }

        add("item_override_wins_over_tag_and_category") { context ->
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
            check(
                context,
                decision.source == StackingRuleSource.ITEM_OVERRIDE && decision.maxStackSize == 2,
                "Exact item override must win over tags and categories"
            )
        }

        add("tag_override_uses_lowest_matching_max") { context ->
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
            check(
                context,
                decision.source == StackingRuleSource.TAG_OVERRIDE &&
                    decision.maxStackSize == 4 &&
                    decision.matchedRule == "#minecraft:swords",
                "The lowest matching tag override must be selected"
            )
        }

        add("excluded_wins_over_override") { context ->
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
            check(
                context,
                decision.source == StackingRuleSource.EXCLUDED && !decision.stackable,
                "Excluded items must ignore overrides"
            )
        }

        add("manual_items_use_global_max") { context ->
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
            check(
                context,
                decision.source == StackingRuleSource.MANUAL && decision.maxStackSize == 12,
                "Manual items must fall back to the global stack size"
            )
        }

        add("disabled_config_rejects_stacking") { context ->
            val cfg = StackableToolsConfig.getDefault().stacking.copy(enable = false)
            val decision = StackingRuleEngine.evaluate(
                "minecraft:diamond_pickaxe",
                "diamond_pickaxe",
                StackingCategory.TOOLS,
                false,
                { true },
                cfg
            )
            check(
                context,
                decision.source == StackingRuleSource.DISABLED && !decision.stackable,
                "Disabled stacking must reject all items"
            )
        }

        add("zero_override_disables_item") { context ->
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
            check(
                context,
                decision.source == StackingRuleSource.ITEM_OVERRIDE && !decision.stackable,
                "A zero item override must disable the item"
            )
        }

        add("stack_remains_valid_after_mixin") { context ->
            val stack = ItemStack(Items.DIAMOND_PICKAXE, 3)
            stack.damageValue = 0
            check(context, stack.count > 0 && !stack.isEmpty, "Stack should remain valid")
        }
    }

    private fun check(context: GameTestHelper, condition: Boolean, message: String) {
        if (condition) context.succeed() else context.fail(message)
    }

    private class ConsumerGameTest(
        private val test: (GameTestHelper) -> Unit,
        info: TestData<Holder<TestEnvironmentDefinition<*>>>
    ) : GameTestInstance(info) {
        override fun run(helper: GameTestHelper) {
            ConfigManager.loadConfig()
            test(helper)
        }

        override fun codec(): MapCodec<out GameTestInstance> = MapCodec.unit(this)

        override fun typeDescription(): MutableComponent = Component.literal("stackabletools")
    }
}
