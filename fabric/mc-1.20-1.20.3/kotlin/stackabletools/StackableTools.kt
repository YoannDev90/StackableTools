
package stackabletools

import java.nio.charset.StandardCharsets

import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.minecraft.item.ItemStack
import net.minecraft.item.Items
import net.minecraft.server.command.CommandManager
import net.minecraft.text.Text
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

	/**
	 * Retrieves the current version of the mod from fabric.mod.json.
	 * @return The version string or "unknown" if not found.
	 */
	private fun getModVersion(): String {
		// Attempts to read version from fabric.mod.json in the JAR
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

	/**
	 * Main mod initialization. Register commands and start configuration monitoring.
	 */
	override fun onInitialize() {
		val version = getModVersion()
		CustomLogger.info("StackableTools version $version initializing")

		// Force configuration loading and creation on startup if missing
		val config = ConfigManager.getConfig()
		if (!config.isLoaded) {
			CustomLogger.info("StackableTools configuration loaded by default via ConfigManager")
		}

		registerCommands()
		startConfigWatcher()
	}

	/**
	 * Starts an asynchronous thread that polls the configuration file for changes.
	 */
	private fun startConfigWatcher() {
		watchThread = thread(isDaemon = true, name = "StackableTools-ConfigWatcher") {
			try {
				val configPath = Paths.get("config/stackabletools.toml")
				var lastModified = if (Files.exists(configPath)) Files.getLastModifiedTime(configPath).toMillis() else 0L
				
				CustomLogger.info("Config watcher service enabled (Polling mode).")

				while (true) {
					Thread.sleep(2000) // Poll every 2 seconds even when game is paused
					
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
