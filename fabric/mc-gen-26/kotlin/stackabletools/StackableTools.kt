package stackabletools

import java.nio.charset.StandardCharsets

import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback

object StackableTools : ModInitializer {
    override fun onInitialize() {
        StackableToolsBootstrap.initialize(getModVersion())
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ ->
            StackableToolsCommands.register(dispatcher)
        }
    }

    private fun getModVersion(): String {
        return try {
            val resource = javaClass.classLoader.getResourceAsStream("fabric.mod.json")
            if (resource != null) {
                val text = resource.reader(StandardCharsets.UTF_8).readText()
                val match = Regex("\"version\"\\s*:\\s*\"([^\"]+)\"").find(text)
                val version = match?.groupValues?.get(1) ?: "unknown"
                if (version.startsWith("$")) "unknown" else version
            } else {
                "unknown"
            }
        } catch (_: Exception) {
            "unknown"
        }
    }
}
