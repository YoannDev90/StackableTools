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
import stackabletools.config.ConfigManager
import stackabletools.config.StackingCategory
import net.minecraft.nbt.NbtCompound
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
     * Compares two ItemStack NBT tags, ignoring cosmetic differences like custom names.
     * Enchantments are compared as sets (order-insensitive).
     */
    private fun areNBTsEquivalent(nbt1: NbtCompound?, nbt2: NbtCompound?): Boolean {
        // Both null = equivalent
        if (nbt1 == null && nbt2 == null) return true
        // One null, one not = not equivalent
        if (nbt1 == null || nbt2 == null) return false
        
        // Extract enchantment lists
        val enc1 = nbt1.getList("Enchantments", 10) // 10 = NbtElement.COMPOUND_TYPE
        val enc2 = nbt2.getList("Enchantments", 10)
        
        // Compare enchantments as sets (order-insensitive)
        if (enc1.size != enc2.size) return false
        
        val enc1Set = mutableSetOf<String>()
        for (i in 0 until enc1.size) {
            enc1Set.add(enc1.getCompound(i).toString())
        }
        
        val enc2Set = mutableSetOf<String>()
        for (i in 0 until enc2.size) {
            enc2Set.add(enc2.getCompound(i).toString())
        }
        
        if (enc1Set != enc2Set) return false
        
        // Check that there are no other conflicting NBT tags (ignore display/cosmetic ones)
        val cosmetics = setOf("display", "HideFlags", "CustomModelData", "Damage")
        
        val relevantKeys1 = nbt1.keys.filter { it !in cosmetics }
        val relevantKeys2 = nbt2.keys.filter { it !in cosmetics }
        
        if (relevantKeys1.toSet() != relevantKeys2.toSet()) return false
        
        // Compare non-cosmetic keys
        for (key in relevantKeys1) {
            val v1 = nbt1.get(key)?.toString()
            val v2 = nbt2.get(key)?.toString()
            if (v1 != v2) return false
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
        if (!areNBTsEquivalent(a.nbt, b.nbt)) return false
        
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
