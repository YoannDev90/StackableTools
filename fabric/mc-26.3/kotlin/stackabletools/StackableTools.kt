package stackabletools

import java.nio.charset.StandardCharsets

import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.commands.Commands
import net.minecraft.network.chat.Component
import net.minecraft.util.Prediction
import org.slf4j.LoggerFactory
import stackabletools.CustomLogger
import stackabletools.config.ConfigManager
import java.io.File
import java.awt.Desktop
import java.nio.file.*
import kotlin.concurrent.thread

object StackableTools : ModInitializer {
    private val logger = LoggerFactory.getLogger("stackabletools")
    private var watchThread: Thread? = null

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

    override fun onInitialize() {
        val version = getModVersion()
        CustomLogger.info("StackableTools version $version initializing")

        val config = ConfigManager.getConfig()
        if (!config.isLoaded) {
            CustomLogger.info("StackableTools configuration loaded by default via ConfigManager")
        }

        registerCommands()
        startConfigWatcher()
    }

    private fun startConfigWatcher() {
        watchThread = thread(isDaemon = true, name = "StackableTools-ConfigWatcher") {
            try {
                val configPath = Paths.get("config/stackabletools.toml")
                var lastModified = if (Files.exists(configPath)) Files.getLastModifiedTime(configPath).toMillis() else 0L

                CustomLogger.info("Config watcher service enabled (Polling mode).")

                while (true) {
                    Thread.sleep(2000)

                    if (Files.exists(configPath)) {
                        val currentModified = Files.getLastModifiedTime(configPath).toMillis()
                        if (currentModified > lastModified) {
                            lastModified = currentModified
                            ConfigManager.loadConfig()
                            CustomLogger.info("Config file changed: auto-reload performed.")
                        }
                    }
                }
            } catch (e: Exception) {
                CustomLogger.error("Error in config watcher service: ${e.message}")
            }
        }
    }

    private fun registerCommands() {
        StackableToolsCommands.register()
    }
}
