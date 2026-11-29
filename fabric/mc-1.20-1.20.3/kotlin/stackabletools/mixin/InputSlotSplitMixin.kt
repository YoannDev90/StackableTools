package stackabletools.mixin

import net.minecraft.entity.player.PlayerEntity
import net.minecraft.screen.AnvilScreenHandler
import net.minecraft.screen.EnchantmentScreenHandler
import net.minecraft.screen.GrindstoneScreenHandler
import net.minecraft.screen.ScreenHandler
import net.minecraft.screen.slot.SlotActionType
import net.minecraft.server.network.ServerPlayerEntity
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
@Mixin(ScreenHandler::class)
abstract class InputSlotSplitMixin {

    @Inject(method = ["onSlotClick"], at = [At("TAIL")])
    private fun splitInputStacks(
        slotId: Int,
        button: Int,
        action: SlotActionType,
        player: PlayerEntity,
        ci: CallbackInfo
    ) {
        if (player !is ServerPlayerEntity) return
        val handler = this as Any as ScreenHandler
        val inputSlots = when (handler) {
            is AnvilScreenHandler -> intArrayOf(0)
            is EnchantmentScreenHandler -> intArrayOf(0)
            is GrindstoneScreenHandler -> intArrayOf(0, 1)
            else -> return
        }
        for (index in inputSlots) {
            val slot = handler.slots.getOrNull(index) ?: continue
            StackableToolsUtils.splitOne(slot, player)
        }
        handler.syncState()
    }
}
