package stackabletools

import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

/**
 * 26.3 added the Prediction parameter to Player.drop; 26.1 and 26.2 only
 * have the two-argument overload. Reflection keeps one artifact usable on all
 * three releases.
 */
object GenerationCompat {
    fun drop(player: Player, stack: ItemStack, dropAround: Boolean) {
        try {
            val prediction = Class.forName("net.minecraft.util.Prediction")
            val serverOnly = prediction.getField("SERVER_ONLY").get(null)
            val method = player.javaClass.methods.firstOrNull {
                it.name == "drop" && it.parameterCount == 3
            }
            if (method != null) {
                method.invoke(player, stack, dropAround, serverOnly)
                return
            }
        } catch (_: ReflectiveOperationException) {
            // Fall through to the pre-26.3 signature.
        }

        val legacy = player.javaClass.methods.firstOrNull {
            it.name == "drop" && it.parameterCount == 2
        }
        legacy?.invoke(player, stack, dropAround)
    }
}
