package stackabletools.mixin

import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.AnvilMenu
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.EnchantmentMenu
import net.minecraft.world.inventory.GrindstoneMenu
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import stackabletools.StackableToolsUtils

/**
 * Keeps anvil, enchanting and grindstone input slots at one item.
 * The rest of the stack is returned to the player, so vanilla logic never
 * consumes or transforms the whole stack.
 */
@Mixin(AbstractContainerMenu::class)
abstract class InputSlotSplitMixin {

    @Inject(method = ["clicked"], at = [At("TAIL")])
    private fun splitInputStacks(
        slotId: Int,
        button: Int,
        input: ContainerInput,
        player: Player,
        ci: CallbackInfo
    ) {
        if (player !is ServerPlayer) return
        val menu = this as Any as AbstractContainerMenu
        val inputSlots = when (menu) {
            is AnvilMenu -> intArrayOf(0)
            is EnchantmentMenu -> intArrayOf(0)
            is GrindstoneMenu -> intArrayOf(0, 1)
            else -> return
        }
        for (index in inputSlots) {
            val slot = menu.slots.getOrNull(index) ?: continue
            StackableToolsUtils.splitOne(slot, player)
        }
        menu.broadcastChanges()
    }
}
