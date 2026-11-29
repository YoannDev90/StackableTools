package stackabletools

import net.minecraft.SharedConstants
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack

/**
 * Bridges the pre-component 1.20.x API and the 1.20.5+ component API.
 * The version-specific surface is reflective so one 1.20 artifact can cover
 * every NeoForge release from 1.20.2 through 1.20.6.
 */
object GenerationCompat {
    private val minecraftVersion: String by lazy {
        val version = SharedConstants.getCurrentVersion()
        val method = version.javaClass.methods.firstOrNull {
            (it.name == "getName" || it.name == "name") && it.parameterCount == 0
        }
        method?.invoke(version)?.toString() ?: "0"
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

    fun damageOf(stack: ItemStack): Int {
        val method = stack.javaClass.methods.firstOrNull {
            (it.name == "getDamageValue" || it.name == "getDamage") && it.parameterCount == 0
        } ?: return 0
        return try {
            (method.invoke(stack) as Number).toInt()
        } catch (_: ReflectiveOperationException) {
            0
        }
    }

    fun setDamage(stack: ItemStack, value: Int) {
        val method = stack.javaClass.methods.firstOrNull {
            (it.name == "setDamageValue" || it.name == "setDamage") && it.parameterCount == 1
        } ?: return
        try {
            method.invoke(stack, value)
        } catch (_: ReflectiveOperationException) {
        }
    }

    fun isDamageable(stack: ItemStack): Boolean {
        val direct = stack.javaClass.methods.firstOrNull {
            it.name == "isDamageableItem" && it.parameterCount == 0
        }
        if (direct != null) {
            return try {
                direct.invoke(stack) as Boolean
            } catch (_: ReflectiveOperationException) {
                false
            }
        }
        val maxDamage = stack.javaClass.methods.firstOrNull {
            it.name == "getMaxDamage" && it.parameterCount == 0
        } ?: return false
        return try {
            (maxDamage.invoke(stack) as Number).toInt() > 0
        } catch (_: ReflectiveOperationException) {
            false
        }
    }

    fun areStacksEquivalent(a: ItemStack, b: ItemStack): Boolean =
        if (atLeast("1.20.5")) componentsEquivalent(a, b) else nbtEquivalent(nbtOf(a), nbtOf(b))

    private fun nbtOf(stack: ItemStack): Any? {
        val method = stack.javaClass.methods.firstOrNull {
            (it.name == "getTag" || it.name == "getNbt") && it.parameterCount == 0
        } ?: return null
        return try {
            method.invoke(stack)
        } catch (_: ReflectiveOperationException) {
            null
        }
    }

    private fun call(target: Any, name: String, vararg args: Any?): Any? {
        val method = target.javaClass.methods.firstOrNull {
            it.name == name && it.parameterCount == args.size
        } ?: return null
        return try {
            method.invoke(target, *args)
        } catch (_: ReflectiveOperationException) {
            null
        }
    }

    private fun nbtEquivalent(nbt1: Any?, nbt2: Any?): Boolean {
        if (nbt1 == null && nbt2 == null) return true
        if (nbt1 == null || nbt2 == null) return false

        val enc1 = call(nbt1, "getList", "Enchantments", 10) as? Iterable<*> ?: emptyList<Any>()
        val enc2 = call(nbt2, "getList", "Enchantments", 10) as? Iterable<*> ?: emptyList<Any>()
        val enc1Set = enc1.mapNotNull { it?.toString() }.toSet()
        val enc2Set = enc2.mapNotNull { it?.toString() }.toSet()
        if (enc1Set != enc2Set) return false

        val keys1 = (call(nbt1, "getAllKeys") ?: call(nbt1, "getKeys")) as? Iterable<*>
        val keys2 = (call(nbt2, "getAllKeys") ?: call(nbt2, "getKeys")) as? Iterable<*>
        val cosmetics = setOf("display", "HideFlags", "CustomModelData", "Damage")
        val relevant1 = (keys1?.mapNotNull { it?.toString() }?.toSet() ?: emptySet()) - cosmetics
        val relevant2 = (keys2?.mapNotNull { it?.toString() }?.toSet() ?: emptySet()) - cosmetics
        if (relevant1 != relevant2) return false

        return relevant1.all { key ->
            call(nbt1, "get", key)?.toString() == call(nbt2, "get", key)?.toString()
        }
    }

    private fun componentsEquivalent(a: ItemStack, b: ItemStack): Boolean {
        return try {
            val typesClass = Class.forName("net.minecraft.core.component.DataComponents")
            val cosmeticFields = listOf(
                "CUSTOM_NAME", "ITEM_NAME", "LORE", "CUSTOM_MODEL_DATA",
                "HIDE_TOOLTIP", "HIDE_ADDITIONAL_TOOLTIP",
            )
            val cosmetics = cosmeticFields.mapNotNull { name ->
                try { typesClass.getField(name).get(null) } catch (_: ReflectiveOperationException) { null }
            }.toSet()

            val componentsA = ItemStack::class.java.getMethod("getComponents").invoke(a)
            val componentsB = ItemStack::class.java.getMethod("getComponents").invoke(b)
            val typesA = componentTypes(componentsA) - cosmetics
            val typesB = componentTypes(componentsB) - cosmetics
            if (typesA != typesB) return false

            val getMethod = ItemStack::class.java.methods.firstOrNull {
                it.name == "get" && it.parameterCount == 1
            } ?: return false
            typesA.all { type ->
                getMethod.invoke(a, type) == getMethod.invoke(b, type)
            }
        } catch (_: ReflectiveOperationException) {
            false
        }
    }

    private fun componentTypes(components: Any): Set<Any> {
        val method = components.javaClass.methods.firstOrNull {
            (it.name == "types" || it.name == "getTypes") && it.parameterCount == 0
        } ?: return emptySet()
        return (method.invoke(components) as? Iterable<*>)?.filterNotNull()?.toSet() ?: emptySet()
    }

    fun hasComponent(stack: ItemStack, name: String): Boolean {
        if (!atLeast("1.20.5")) return false
        val type = try {
            Class.forName("net.minecraft.core.component.DataComponents").getField(name).get(null)
        } catch (_: ReflectiveOperationException) {
            return false
        }
        val method = stack.javaClass.methods.firstOrNull {
            it.name == "get" && it.parameterCount == 1
        } ?: return false
        return try {
            method.invoke(stack, type) != null
        } catch (_: ReflectiveOperationException) {
            false
        }
    }

    fun isArmor(stack: ItemStack): Boolean {
        if (stack.item === net.minecraft.world.item.Items.ELYTRA) return false
        return isArmor(stack.item)
    }

    fun isArmor(item: Item): Boolean {
        if (!atLeast("1.20.5")) return item.javaClass.name.endsWith(".ArmorItem")
        val type = try {
            Class.forName("net.minecraft.core.component.DataComponents").getField("EQUIPPABLE").get(null)
        } catch (_: ReflectiveOperationException) {
            return item.javaClass.name.endsWith(".ArmorItem")
        }
        val components = item.javaClass.methods.firstOrNull {
            (it.name == "components" || it.name == "getComponents") && it.parameterCount == 0
        } ?: return item.javaClass.name.endsWith(".ArmorItem")
        val componentMap = try { components.invoke(item) } catch (_: ReflectiveOperationException) { return false }
        val get = componentMap.javaClass.methods.firstOrNull { it.name == "get" && it.parameterCount == 1 } ?: return false
        return try { get.invoke(componentMap, type) != null } catch (_: ReflectiveOperationException) { false }
    }
}
