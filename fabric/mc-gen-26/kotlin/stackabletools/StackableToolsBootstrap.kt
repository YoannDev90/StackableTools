package stackabletools

import stackabletools.config.ConfigManager
import java.nio.file.Files
import java.nio.file.Paths
import kotlin.concurrent.thread

/**
 * Loader-neutral startup sequence. Fabric and NeoForge entrypoints only provide
 * their loader metadata and command dispatcher.
 */
object StackableToolsBootstrap {
    private var watchThread: Thread? = null

    fun initialize(version: String) {
        CustomLogger.info("StackableTools version $version initializing")

        val config = ConfigManager.getConfig()
        if (!config.isLoaded) {
            CustomLogger.info("StackableTools configuration loaded by default via ConfigManager")
        }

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
}
