package stackabletools

import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.PotionItem
import net.minecraft.world.item.TridentItem
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.tags.TagKey
import net.minecraft.util.Prediction
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.Slot
import java.util.concurrent.ConcurrentHashMap
import net.minecraft.core.component.DataComponents
import net.minecraft.core.component.DataComponentType
import stackabletools.config.ConfigManager
import stackabletools.config.StackingCategory
import net.minecraft.world.item.Items

object StackableToolsUtils {

    private val stackableCache = ConcurrentHashMap<Item, Boolean>()
    private var lastConfigHash = 0

    fun itemIdOf(stack: ItemStack): String = BuiltInRegistries.ITEM.getKey(stack.item).toString()

    private fun isInTag(stack: ItemStack, tagId: String): Boolean {
        val identifier = Identifier.tryParse(tagId.removePrefix("#")) ?: return false
        return stack.typeHolder().`is`(TagKey.create(Registries.ITEM, identifier))
    }

    private fun categoryFor(stack: ItemStack): StackingCategory? {
        val hasToolComponent = stack.get(DataComponents.TOOL) != null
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

    fun splitOne(slot: Slot, player: Player) {
        val stack = slot.item
        if (stack.isEmpty || stack.count <= 1) return
        val one = stack.copy()
        one.count = 1
        val remainder = stack.copy()
        remainder.count = stack.count - 1
        slot.set(one)
        player.inventory.add(remainder)
        if (!remainder.isEmpty) {
            player.drop(remainder, false, Prediction.SERVER_ONLY)
        }
    }

    private val cosmetics = setOf(
        DataComponents.CUSTOM_NAME,
        DataComponents.ITEM_NAME,
        DataComponents.LORE,
        DataComponents.CUSTOM_MODEL_DATA,
    )

    private fun areComponentsEquivalent(a: ItemStack, b: ItemStack): Boolean {
        val aComponents = a.components
        val bComponents = b.components

        for (component in aComponents) {
            val type = component.type()
            if (type !in cosmetics) {
                @Suppress("UNCHECKED_CAST")
                val ct = type as DataComponentType<Any>
                if (aComponents.get(ct) != bComponents.get(ct)) return false
            }
        }
        for (component in bComponents) {
            val type = component.type()
            if (type !in cosmetics) {
                @Suppress("UNCHECKED_CAST")
                val ct = type as DataComponentType<Any>
                if (aComponents.get(ct) != bComponents.get(ct)) return false
            }
        }

        return true
    }

    fun canStackItems(a: ItemStack, b: ItemStack): Boolean {
        if (a.isEmpty || b.isEmpty) return false
        if (a.item !== b.item) return false

        if (a.get(DataComponents.DAMAGE) != null || a.get(DataComponents.MAX_DAMAGE) != null) {
            if (a.damageValue > 0 || b.damageValue > 0) return false
        }

        if (a.damageValue != b.damageValue) return false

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
        val path = BuiltInRegistries.ITEM.getKey(item).path
        return path.endsWith("_sword")
    }

    private fun isArmorItem(stack: ItemStack): Boolean {
        val equippable = stack.get(DataComponents.EQUIPPABLE) ?: return false
        if (stack.item === Items.ELYTRA) return false
        return true
    }
}
