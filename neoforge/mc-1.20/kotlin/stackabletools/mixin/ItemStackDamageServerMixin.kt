package stackabletools.mixin

import net.minecraft.server.level.ServerPlayer
import net.minecraft.util.RandomSource
import net.minecraft.world.item.ItemStack
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import stackabletools.DamageSeparation

@Mixin(ItemStack::class, priority = 900)
abstract class ItemStackDamageServerMixin {
    @Inject(
        method = ["hurtAndBreak(ILnet/minecraft/util/RandomSource;Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/Runnable;)V"],
        at = [At("HEAD")],
        require = 0,
    )
    private fun onDamage(
        amount: Int,
        random: RandomSource,
        player: ServerPlayer,
        breakCallback: Runnable,
        ci: CallbackInfo,
    ) = DamageSeparation.handle(this as Any as ItemStack, player, amount)
}
