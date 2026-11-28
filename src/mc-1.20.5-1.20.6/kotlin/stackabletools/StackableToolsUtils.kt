package stackabletools

import net.minecraft.item.ArmorItem
import net.minecraft.item.ElytraItem
import net.minecraft.item.EnchantedBookItem
import net.minecraft.item.ItemStack
import net.minecraft.item.PotionItem
import net.minecraft.item.SwordItem
import net.minecraft.item.ToolItem
import net.minecraft.item.TridentItem
import net.minecraft.registry.Registries
import net.minecraft.registry.RegistryKeys
import net.minecraft.registry.tag.TagKey
import net.minecraft.util.Identifier
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.screen.slot.Slot
import java.util.concurrent.ConcurrentHashMap
import net.minecraft.component.DataComponentTypes
import stackabletools.config.ConfigManager
import stackabletools.config.StackingCategory
import net.minecraft.item.Items

object StackableToolsUtils {

    private val stackableCache = ConcurrentHashMap<String, Boolean>()
    private var lastConfigHash = 0

    fun itemIdOf(stack: ItemStack): String = Registries.ITEM.getId(stack.item).toString()

    private fun isInTag(stack: ItemStack, tagId: String): Boolean {
        val identifier = Identifier.tryParse(tagId.removePrefix("#")) ?: return false
        return stack.isIn(TagKey.of(RegistryKeys.ITEM, identifier))
    }

    private fun categoryFor(stack: ItemStack): StackingCategory? = when {
        stack.item === Items.ELYTRA -> StackingCategory.ELYTRA
        stack.item is SwordItem || stack.item is TridentItem -> StackingCategory.WEAPONS
        stack.item is ToolItem -> StackingCategory.TOOLS
        stack.item is ArmorItem -> StackingCategory.ARMORS
        stack.item is PotionItem -> StackingCategory.POTIONS
        stack.item is EnchantedBookItem -> StackingCategory.ENCHANTED_BOOKS
        else -> null
    }

    fun stackingDecision(stack: ItemStack): StackingDecision {
        val config = ConfigManager.getConfig()
        val itemId = itemIdOf(stack)
        val shortItemId = itemId.substringAfter(':')
        return StackingRuleEngine.evaluate(
            itemId,
            shortItemId,
            categoryFor(stack),
            itemId in config.stacking.manualStackableItemIds || shortItemId in config.stacking.manualStackableItemIds,
            { tag -> isInTag(stack, tag) },
            config.stacking
        )
    }

    fun splitOne(slot: Slot, player: PlayerEntity) {
        val stack = slot.stack
        if (stack.isEmpty || stack.count <= 1) return
        val one = stack.copy()
        one.count = 1
        val remainder = stack.copy()
        remainder.count = stack.count - 1
        slot.stack = one
        player.inventory.insertStack(remainder)
        if (!remainder.isEmpty) {
            player.dropItem(remainder, false)
        }
    }

    /**
     * Compares two ItemStack component sets, ignoring cosmetic differences like custom names.
     */
    private fun areComponentsEquivalent(a: ItemStack, b: ItemStack): Boolean {
        val cosmetics = setOf(
            DataComponentTypes.CUSTOM_NAME,
            DataComponentTypes.ITEM_NAME,
            DataComponentTypes.LORE,
            DataComponentTypes.CUSTOM_MODEL_DATA,
            DataComponentTypes.HIDE_TOOLTIP,
            DataComponentTypes.HIDE_ADDITIONAL_TOOLTIP,
        )

        val typesA = a.components.types.filter { it !in cosmetics }.toSet()
        val typesB = b.components.types.filter { it !in cosmetics }.toSet()
        if (typesA != typesB) return false

        for (type in typesA) {
            val valA = a.get(type)
            val valB = b.get(type)
            if (valA != valB) return false
        }
        return true
    }

    /**
     * Checks if two item stacks can be merged (same item, same durability, same NBT).
     * @param a First item stack.
     * @param b Second item stack.
     * @return True if the stacks can be merged.
     */
    fun canStackItems(a: ItemStack, b: ItemStack): Boolean {
        if (a.isEmpty || b.isEmpty) return false
        if (a.item !== b.item) return false
        
        // RULE: We only stack FRESH items (damage == 0).
        if (a.item is ToolItem || a.item is ArmorItem || a.item is SwordItem || a.item is TridentItem || a.item is ElytraItem) {
            if (a.damage > 0 || b.damage > 0) return false
        }

        // For other items, check exact durability
        if (a.damage != b.damage) return false
        
        // Compare NBT tags: enchantments must match (order-insensitive), 
        // but ignore cosmetic differences like custom names
        if (!areComponentsEquivalent(a, b)) return false
        
        return true
    }

    /**
     * Returns true if the item is eligible for stacking according to the configuration.
     * Uses a cache to optimize performance.
     * @param stack The item stack to check.
     * @return True if the item can be stacked.
     */
    fun isStackableItem(stack: ItemStack): Boolean {
        if (stack.isEmpty) return false

        val config = ConfigManager.getConfig()
        if (!config.stacking.enable) return false

        // Cache invalidation if config changes (simple hash check)
        val configHash = config.stacking.hashCode()
        if (configHash != lastConfigHash) {
            stackableCache.clear()
            lastConfigHash = configHash
        }

        val itemId = itemIdOf(stack)
        return stackableCache.getOrPut(itemId) {
            stackingDecision(stack).stackable
        }
    }

    /**
     * Returns the configured maximum stack size for the given item stack.
     */
    fun maxStackFor(stack: ItemStack, cfg: stackabletools.config.StackableToolsConfig.StackingConfig): Int {
        val itemId = itemIdOf(stack)
        val shortItemId = itemId.substringAfter(':')
        return StackingRuleEngine.evaluate(
            itemId,
            shortItemId,
            categoryFor(stack),
            itemId in cfg.manualStackableItemIds || shortItemId in cfg.manualStackableItemIds,
            { tag -> isInTag(stack, tag) },
            cfg
        ).maxStackSize
    }

}
