package stackabletools

import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

object DamageSeparation {
    private val processing = ThreadLocal.withInitial { false }

    fun handle(stack: ItemStack, entity: LivingEntity, amount: Int) {
        if (processing.get()) return
        if (entity !is Player || entity.level().isClientSide) return
        if (stack.count <= 1 || !StackableToolsUtils.isStackableItem(stack)) return
        if (GenerationCompat.damageOf(stack) != 0 || amount <= 0) return

        processing.set(true)
        try {
            GenerationCompat.setDamage(stack, 1)

            val leftover = stack.copy()
            leftover.count = stack.count - 1
            GenerationCompat.setDamage(leftover, 0)

            stack.count = 1

            CustomLogger.info("Forced separation: 1 tool used, ${leftover.count} fresh tools protected.")
            if (!entity.inventory.add(leftover)) {
                entity.drop(leftover, false)
            }

            GenerationCompat.setDamage(stack, 0)
        } finally {
            processing.set(false)
        }
    }
}
