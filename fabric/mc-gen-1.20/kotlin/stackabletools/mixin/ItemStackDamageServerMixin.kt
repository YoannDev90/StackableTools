package stackabletools.mixin

import net.minecraft.item.ItemStack
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.util.math.random.Random
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import stackabletools.DamageSeparation

@Mixin(ItemStack::class, priority = 900)
abstract class ItemStackDamageServerMixin {
    @Inject(
        method = ["damage(ILnet/minecraft/util/math/random/Random;Lnet/minecraft/server/network/ServerPlayerEntity;Ljava/lang/Runnable;)V"],
        at = [At("HEAD")],
        require = 0,
    )
    private fun onDamage(
        amount: Int,
        random: Random,
        player: ServerPlayerEntity,
        breakCallback: Runnable,
        ci: CallbackInfo,
    ) = DamageSeparation.handle(this as ItemStack, player, amount)
}
