package stackabletools

import net.minecraft.item.Item
import net.minecraft.item.ItemStack
import net.minecraft.item.PotionItem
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

    private val stackableCache = ConcurrentHashMap<Item, Boolean>()
    private var lastConfigHash = 0

    fun itemIdOf(stack: ItemStack): String = Registries.ITEM.getId(stack.item).toString()

    private fun isInTag(stack: ItemStack, tagId: String): Boolean {
        val identifier = Identifier.tryParse(tagId.removePrefix("#")) ?: return false
        return stack.isIn(TagKey.of(RegistryKeys.ITEM, identifier))
    }

    private fun categoryFor(stack: ItemStack): StackingCategory? {
        val hasToolComponent = stack.get(DataComponentTypes.TOOL) != null
        val isSword = isSwordItem(stack.item)
        val isArmor = isArmorItem(stack)
        return when {
            stack.item === Items.ELYTRA -> StackingCategory.ELYTRA
            isSword || stack.item is TridentItem -> StackingCategory.WEAPONS
            hasToolComponent && !isSword && stack.item !is TridentItem -> StackingCategory.TOOLS
            isArmor -> StackingCategory.ARMORS
            stack.item is PotionItem -> StackingCategory.POTIONS
            stack.item === Items.ENCHANTED_BOOK -> StackingCategory.ENCHANTED_BOOKS
            else -> null
        }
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

    private val cosmetics = setOf(
        DataComponentTypes.CUSTOM_NAME,
        DataComponentTypes.ITEM_NAME,
        DataComponentTypes.LORE,
        DataComponentTypes.CUSTOM_MODEL_DATA,
    )

    private fun areComponentsEquivalent(a: ItemStack, b: ItemStack): Boolean {
        val typesA = a.getComponents().types.filter { it !in cosmetics }.toSet()
        val typesB = b.getComponents().types.filter { it !in cosmetics }.toSet()
        if (typesA != typesB) return false

        for (type in typesA) {
            if (a.get(type) != b.get(type)) return false
        }
        return true
    }

    fun canStackItems(a: ItemStack, b: ItemStack): Boolean {
        if (a.isEmpty || b.isEmpty) return false
        if (a.item !== b.item) return false

        if (a.get(DataComponentTypes.DAMAGE) != null || a.get(DataComponentTypes.MAX_DAMAGE) != null) {
            if (a.damage > 0 || b.damage > 0) return false
        }

        if (a.damage != b.damage) return false

        if (!areComponentsEquivalent(a, b)) return false

        return true
    }

    fun isStackableItem(stack: ItemStack): Boolean {
        if (stack.isEmpty) return false

        val config = ConfigManager.getConfig()
        if (!config.stacking.enable) return false

        val configHash = config.stacking.hashCode()
        if (configHash != lastConfigHash) {
            stackableCache.clear()
            lastConfigHash = configHash
        }

        return stackableCache.getOrPut(stack.item) {
            stackingDecision(stack).stackable
        }
    }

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

    private fun isSwordItem(item: Item): Boolean {
        val path = Registries.ITEM.getId(item).path
        return path.endsWith("_sword")
    }

    private fun isArmorItem(stack: ItemStack): Boolean {
        val equippable = stack.get(DataComponentTypes.EQUIPPABLE) ?: return false
        if (stack.item === Items.ELYTRA) return false
        return true
    }
}
