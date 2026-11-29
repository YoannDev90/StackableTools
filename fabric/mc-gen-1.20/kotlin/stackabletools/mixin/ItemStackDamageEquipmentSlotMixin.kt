package stackabletools.mixin

import net.minecraft.entity.EquipmentSlot
import net.minecraft.entity.LivingEntity
import net.minecraft.item.ItemStack
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import stackabletools.DamageSeparation

@Mixin(ItemStack::class, priority = 900)
abstract class ItemStackDamageEquipmentSlotMixin {
    @Inject(
        method = ["damage(ILnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/EquipmentSlot;)V"],
        at = [At("HEAD")],
        require = 0,
    )
    private fun onDamage(
        amount: Int,
        entity: LivingEntity,
        slot: EquipmentSlot,
        ci: CallbackInfo,
    ) = DamageSeparation.handle(this as ItemStack, entity, amount)
}
