package stackabletools.mixin

import net.fabricmc.loader.api.FabricLoader
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin
import org.spongepowered.asm.mixin.extensibility.IMixinInfo

class StackableToolsMixinPlugin : IMixinConfigPlugin {
    override fun onLoad(mixinPackage: String) = Unit

    override fun getRefMapperConfig(): String? = null

    override fun getMixins(): MutableList<String>? = null

    override fun shouldApplyMixin(targetClassName: String, mixinClassName: String): Boolean {
        val simpleName = mixinClassName.substringAfterLast('.')
        if (!simpleName.startsWith("ItemStackDamage")) return true
        val version = FabricLoader.getInstance().getModContainer("minecraft")
            .map { it.metadata.version.friendlyString }
            .orElse("0")
        return when (simpleName) {
            "ItemStackDamageLegacyMixin" -> !atLeast(version, "1.20.5")
            "ItemStackDamageEquipmentSlotMixin" -> atLeast(version, "1.20.5")
            "ItemStackDamageServerMixin" -> atLeast(version, "1.20.6")
            else -> true
        }
    }

    override fun acceptTargets(
        myTargets: MutableSet<String>,
        otherTargets: MutableSet<String>,
    ) = Unit

    override fun preApply(
        targetClassName: String,
        targetClass: org.objectweb.asm.tree.ClassNode,
        mixinClassName: String,
        mixinInfo: IMixinInfo,
    ) = Unit

    override fun postApply(
        targetClassName: String,
        targetClass: org.objectweb.asm.tree.ClassNode,
        mixinClassName: String,
        mixinInfo: IMixinInfo,
    ) = Unit

    private fun atLeast(current: String, target: String): Boolean {
        val currentParts = current.split(".", "-").mapNotNull { it.toIntOrNull() }
        val targetParts = target.split(".", "-").mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(currentParts.size, targetParts.size)) {
            val a = currentParts.getOrElse(i) { 0 }
            val b = targetParts.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return true
    }
}
