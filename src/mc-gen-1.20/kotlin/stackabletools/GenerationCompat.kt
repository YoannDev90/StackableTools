package stackabletools

import net.fabricmc.loader.api.FabricLoader
import net.minecraft.item.ItemStack

/**
 * Bridges the 1.20.0-1.20.4 NBT model and the 1.20.5+ data component model.
 * Everything version-specific is reflective so one artifact compiles against
 * every patch version in the 1.20 generation.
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

    fun areStacksEquivalent(a: ItemStack, b: ItemStack): Boolean =
        if (atLeast("1.20.5")) componentsEquivalent(a, b) else nbtEquivalent(nbtOf(a), nbtOf(b))

    private fun nbtOf(stack: ItemStack): Any? = try {
        ItemStack::class.java.getMethod("getNbt").invoke(stack)
    } catch (_: ReflectiveOperationException) {
        null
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

        val keys1 = (call(nbt1, "getKeys") as? Iterable<*>)?.mapNotNull { it?.toString() }?.toSet() ?: emptySet()
        val keys2 = (call(nbt2, "getKeys") as? Iterable<*>)?.mapNotNull { it?.toString() }?.toSet() ?: emptySet()
        val cosmetics = setOf("display", "HideFlags", "CustomModelData", "Damage")
        val relevant1 = keys1 - cosmetics
        val relevant2 = keys2 - cosmetics
        if (relevant1 != relevant2) return false

        return relevant1.all { key ->
            call(nbt1, "get", key)?.toString() == call(nbt2, "get", key)?.toString()
        }
    }

    private fun componentsEquivalent(a: ItemStack, b: ItemStack): Boolean {
        return try {
            val typesClass = Class.forName("net.minecraft.component.DataComponentTypes")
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
}
