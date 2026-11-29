package stackabletools.mixin

import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.ArmorItem
import net.minecraft.item.ItemStack
import net.minecraft.item.Items
import net.minecraft.item.PotionItem
import net.minecraft.item.SwordItem
import net.minecraft.item.TridentItem
import net.minecraft.component.DataComponentTypes
import net.minecraft.screen.AnvilScreenHandler
import net.minecraft.screen.EnchantmentScreenHandler
import net.minecraft.screen.GrindstoneScreenHandler
import net.minecraft.screen.ScreenHandler
import net.minecraft.screen.slot.SlotActionType
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import stackabletools.StackableToolsUtils
import stackabletools.config.ConfigManager

/**
 * Mixin for ScreenHandler to handle inventory interactions within graphical interfaces.
 * Allows items that normally do not stack to be managed neatly by the player (moving, merging, etc.)
 */
@Mixin(ScreenHandler::class)
abstract class ScreenHandlerMixin {

    /**
     * Injected into the onSlotClick function to monitor and modify player mouse clicks within inventories.
     * We manually handle the PICKUP action when the item is marked as stackable by the mod.
     */

    private fun isWorkstationInput(handler: ScreenHandler, slotIndex: Int): Boolean = when (handler) {
        is AnvilScreenHandler -> slotIndex == 0
        is EnchantmentScreenHandler -> slotIndex == 0
        is GrindstoneScreenHandler -> slotIndex in 0..1
        else -> false
    }

    private fun tryMerge(handler: ScreenHandler, slotIndex: Int, button: Int): Boolean {
        if (slotIndex < 0 || slotIndex >= handler.slots.size) return false
        val slot = handler.getSlot(slotIndex)
        val cursorStack = handler.cursorStack
        val slotStack = slot.stack
        if (cursorStack.isEmpty || slotStack.isEmpty) return false
        if (!slot.canInsert(cursorStack)) return false
        if (!StackableToolsUtils.isStackableItem(cursorStack) || !StackableToolsUtils.canStackItems(cursorStack, slotStack)) return false

        val cfg = ConfigManager.getConfig().stacking
        val maxStack = minOf(StackableToolsUtils.maxStackFor(cursorStack, cfg), slot.getMaxItemCount(cursorStack))

        val canTransfer = (maxStack - slotStack.count).coerceAtLeast(0)
        if (canTransfer <= 0) return false
        val requested = when (button) {
            0 -> cursorStack.count
            1 -> 1
            else -> return false
        }
        val toTransfer = minOf(requested, canTransfer)
        slotStack.count += toTransfer
        cursorStack.count -= toTransfer
        if (cursorStack.isEmpty) handler.cursorStack = ItemStack.EMPTY
        slot.markDirty()
        handler.syncState()
        return true
    }

    @Inject(method = ["onSlotClick"], at = [At("HEAD")], cancellable = true)
    private fun onSlotClick(slotIndex: Int, button: Int, actionType: SlotActionType, player: PlayerEntity, ci: CallbackInfo) {
        if (player.getWorld().isClient) return
        val handler = this as Any as ScreenHandler
        if (isWorkstationInput(handler, slotIndex)) return
        if (actionType == SlotActionType.PICKUP && tryMerge(handler, slotIndex, button)) ci.cancel()
    }
}
