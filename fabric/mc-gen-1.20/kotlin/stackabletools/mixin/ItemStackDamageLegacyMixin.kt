package stackabletools.mixin

import net.minecraft.entity.LivingEntity
import net.minecraft.item.ItemStack
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import stackabletools.DamageSeparation
import java.util.function.Consumer

@Mixin(ItemStack::class, priority = 900)
abstract class ItemStackDamageLegacyMixin {
    @Inject(
        method = ["damage(ILnet/minecraft/entity/LivingEntity;Ljava/util/function/Consumer;)V"],
        at = [At("HEAD")],
        require = 0,
    )
    private fun onDamage(
        amount: Int,
        entity: LivingEntity,
        breakCallback: Consumer<LivingEntity>,
        ci: CallbackInfo,
    ) = DamageSeparation.handle(this as ItemStack, entity, amount)
}
