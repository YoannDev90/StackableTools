package stackabletools

import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.PotionItem
import net.minecraft.world.item.TridentItem
import java.util.concurrent.ConcurrentHashMap
import stackabletools.config.ConfigManager
import stackabletools.config.StackingCategory

object StackableToolsUtils {

    private val stackableCache = ConcurrentHashMap<Item, Boolean>()
    private var lastConfigHash = 0

    fun itemIdOf(stack: ItemStack): String = BuiltInRegistries.ITEM.getKey(stack.item).toString()

    private fun isInTag(stack: ItemStack, tagId: String): Boolean {
        val identifier = ResourceLocation.tryParse(tagId.removePrefix("#")) ?: return false
        return stack.`is`(TagKey.create(Registries.ITEM, identifier))
    }

    private fun categoryFor(stack: ItemStack): StackingCategory? {
        val item = stack.item
        return when {
            item === Items.ELYTRA -> StackingCategory.ELYTRA
            isSwordItem(item) || item is TridentItem -> StackingCategory.WEAPONS
            isToolItem(stack) -> StackingCategory.TOOLS
            GenerationCompat.isArmor(stack) -> StackingCategory.ARMORS
            item is PotionItem -> StackingCategory.POTIONS
            item === Items.ENCHANTED_BOOK -> StackingCategory.ENCHANTED_BOOKS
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
            player.drop(remainder, false)
        }
    }

    fun canStackItems(a: ItemStack, b: ItemStack): Boolean {
        if (a.isEmpty || b.isEmpty) return false
        if (a.item !== b.item) return false

        if (GenerationCompat.isDamageable(a) && (GenerationCompat.damageOf(a) > 0 || GenerationCompat.damageOf(b) > 0)) {
            return false
        }

        if (GenerationCompat.damageOf(a) != GenerationCompat.damageOf(b)) return false

        return GenerationCompat.areStacksEquivalent(a, b)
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
        return path.endsWith("_sword") || item.javaClass.name.endsWith(".SwordItem")
    }

    private fun isToolItem(stack: ItemStack): Boolean {
        val item = stack.item
        val path = BuiltInRegistries.ITEM.getKey(item).path
        if (path.endsWith("_pickaxe") || path.endsWith("_axe") || path.endsWith("_shovel") || path.endsWith("_hoe")) {
            return true
        }
        if (item.javaClass.name.endsWith(".DiggerItem") || item.javaClass.name.endsWith(".ShearsItem")) {
            return true
        }
        return GenerationCompat.hasComponent(stack, "TOOL")
    }
}
