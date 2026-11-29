package stackabletools

import net.fabricmc.loader.api.FabricLoader
import net.minecraft.item.Item
import net.minecraft.item.ItemStack

/**
 * Version bridges for the 1.21 generation. Components are present throughout
 * 1.21, but a few component fields and the command permission API arrived in
 * later patches.
 */
object GenerationCompat {
    private val minecraftVersion: String by lazy {
        FabricLoader.getInstance().getModContainer("minecraft")
            .map { it.metadata.version.friendlyString }
            .orElse("0")
    }

    fun atLeast(target: String): Boolean {
        val current = minecraftVersion.split(".", "-").mapNotNull { it.toIntOrNull() }
        val wanted = target.split(".", "-").mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(current.size, wanted.size)) {
            val a = current.getOrElse(i) { 0 }
            val b = wanted.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return true
    }

    private fun componentType(name: String): Any? = try {
        Class.forName("net.minecraft.component.DataComponentTypes").getField(name).get(null)
    } catch (_: ReflectiveOperationException) {
        null
    }

    fun cosmeticTypes(): Set<Any> = listOf(
        "CUSTOM_NAME", "ITEM_NAME", "LORE", "CUSTOM_MODEL_DATA",
        "HIDE_TOOLTIP", "HIDE_ADDITIONAL_TOOLTIP",
    ).mapNotNull(::componentType).toSet()

    private fun componentGet(target: Any, type: Any): Any? {
        val method = target.javaClass.methods.firstOrNull {
            it.name == "get" && it.parameterCount == 1
        } ?: return null
        return try {
            method.invoke(target, type)
        } catch (_: ReflectiveOperationException) {
            null
        }
    }

    fun hasComponent(stack: ItemStack, name: String): Boolean {
        val type = componentType(name) ?: return false
        return componentGet(stack, type) != null
    }

    fun itemHasComponent(item: Item, name: String): Boolean {
        val type = componentType(name) ?: return false
        val components = item.javaClass.methods.firstOrNull {
            (it.name == "components" || it.name == "getComponents") && it.parameterCount == 0
        }?.let {
            try { it.invoke(item) } catch (_: ReflectiveOperationException) { null }
        } ?: return false
        return componentGet(components, type) != null
    }

    fun isArmor(stack: ItemStack): Boolean {
        if (stack.item === net.minecraft.item.Items.ELYTRA) return false
        if (hasComponent(stack, "EQUIPPABLE")) return true
        return isLegacyArmor(stack.item)
    }

    fun isArmor(item: Item): Boolean =
        itemHasComponent(item, "EQUIPPABLE") || isLegacyArmor(item)

    private fun isLegacyArmor(item: Item): Boolean =
        item.javaClass.name == "net.minecraft.item.ArmorItem" ||
            item.javaClass.name.endsWith(".ArmorItem")

    fun hasPermission(source: Any, level: Int): Boolean {
        val direct = source.javaClass.methods.firstOrNull {
            it.name == "hasPermissionLevel" && it.parameterCount == 1
        }
        if (direct != null) {
            return try {
                direct.invoke(source, level) as Boolean
            } catch (_: ReflectiveOperationException) {
                false
            }
        }

        return try {
            val manager = Class.forName("net.minecraft.server.command.CommandManager")
            val check = manager.getField("GAMEMASTERS_CHECK").get(null)
            val method = manager.methods.first {
                it.name == "requirePermissionLevel" && it.parameterCount == 1
            }
            @Suppress("UNCHECKED_CAST")
            (method.invoke(null, check) as java.util.function.Predicate<Any>).test(source)
        } catch (_: ReflectiveOperationException) {
            false
        }
    }
}
