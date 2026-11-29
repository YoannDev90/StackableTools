package stackabletools.mixin

import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
import stackabletools.StackableToolsUtils

@Mixin(ItemStack::class)
abstract class TooltipMixin {

    @Inject(method = ["getTooltipLines"], at = [At("RETURN")])
    private fun addStackingTooltip(cir: CallbackInfoReturnable<List<Component>>) {
        val stack = this as Any as ItemStack
        if (stack.isEmpty) return
        val decision = StackableToolsUtils.stackingDecision(stack)
        if (!decision.stackable) return
        val lines = cir.returnValue.toMutableList()
        lines.add(
            Component.translatable(
                "stackabletools.tooltip.stack",
                decision.maxStackSize,
                decision.category?.key ?: "none"
            ).withStyle(ChatFormatting.GRAY)
        )
        cir.returnValue = lines
    }
}
