package stackabletools

import net.minecraft.entity.LivingEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.ItemStack

object DamageSeparation {
    private val processing = ThreadLocal.withInitial { false }

    fun handle(stack: ItemStack, entity: LivingEntity, amount: Int) {
        if (processing.get()) return
        if (entity !is PlayerEntity || entity.getWorld().isClient || stack.count <= 1 || !StackableToolsUtils.isStackableItem(stack)) return
        if (stack.damage != 0 || amount <= 0) return

        processing.set(true)
        try {
            stack.damage = 1

            val leftover = stack.copy()
            leftover.count = stack.count - 1
            leftover.damage = 0

            stack.count = 1

            CustomLogger.info("Forced separation: 1 tool used, ${leftover.count} fresh tools protected.")
            if (!entity.inventory.insertStack(leftover)) {
                entity.dropItem(leftover, false)
            }

            stack.damage = 0
        } finally {
            processing.set(false)
        }
    }
}
