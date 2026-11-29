package stackabletools.mixin

import net.minecraft.item.ItemStack
import net.minecraft.text.Text
import net.minecraft.util.Formatting
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
import stackabletools.StackableToolsUtils

@Mixin(ItemStack::class)
abstract class TooltipMixin {

    @Inject(method = ["getTooltip"], at = [At("RETURN")])
    private fun addStackingTooltip(cir: CallbackInfoReturnable<List<Text>>) {
        val stack = this as Any as ItemStack
        if (stack.isEmpty) return
        val decision = StackableToolsUtils.stackingDecision(stack)
        if (!decision.stackable) return
        val lines = cir.returnValue.toMutableList()
        lines.add(
            Text.translatable(
                "stackabletools.tooltip.stack",
                decision.maxStackSize,
                decision.category?.key ?: "none"
            ).formatted(Formatting.GRAY)
        )
        cir.returnValue = lines
    }
}
