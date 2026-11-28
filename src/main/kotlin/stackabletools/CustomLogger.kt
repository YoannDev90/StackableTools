package stackabletools

import org.slf4j.LoggerFactory
import stackabletools.config.ConfigManager

object CustomLogger {
    private val logger = LoggerFactory.getLogger("stackabletools")

    private val config get() = try { ConfigManager.getCachedConfigOrNull() } catch (_: Exception) { null }

    // Ordered from most to least verbose; messages below the configured level are dropped.
    private fun isEnabled(messageLevel: Int): Boolean {
        val cfg = config ?: return true
        if (!cfg.logging.enable) return false
        return messageLevel >= configuredLevel(cfg.logging.level)
    }

    private fun configuredLevel(level: String): Int = when (level.trim().uppercase()) {
        "DEBUG", "TRACE" -> 0
        "INFO" -> 1
        "WARN", "WARNING" -> 2
        "ERROR" -> 3
        "OFF", "NONE" -> 4
        else -> 1
    }

    fun info(message: String) {
        if (isEnabled(1)) logger.info(message)
    }

    fun warn(message: String) {
        if (isEnabled(2)) logger.warn(message)
    }

    fun error(message: String) {
        if (isEnabled(3)) logger.error(message)
    }

    fun debug(message: String) {
        if (isEnabled(0)) logger.debug(message)
    }
}
