package stackabletools.config

import com.moandjiezana.toml.Toml
import com.moandjiezana.toml.TomlWriter
import java.io.File
import java.nio.charset.StandardCharsets
import stackabletools.CustomLogger

/**
 * TOML configuration manager.
 */
object ConfigManager {
    private const val CONFIG_FILE_PATH = "config/stackabletools.toml"
    const val MAX_STACK_SIZE = 99L
    private var cachedConfig: StackableToolsConfig? = null

    private fun sanitizeSize(value: Long): Long = value.coerceIn(1L, MAX_STACK_SIZE)
    private fun sanitizeOverride(value: Long): Long = value.coerceIn(0L, MAX_STACK_SIZE)

    /**
     * Retrieves the current configuration (loads if necessary).
     * @return The current configuration.
     */
    fun getConfig(): StackableToolsConfig {
        if (cachedConfig == null) {
            cachedConfig = loadConfig()
        }
        return cachedConfig!!
    }

    /**
     * Returns the cached configuration without triggering a load.
     * Used by the logger so error reporting during a failed load cannot recurse.
     */
    internal fun getCachedConfigOrNull(): StackableToolsConfig? = cachedConfig

    private val overrideKeyPattern = Regex("^#?[a-z0-9_.-]+:[a-z0-9_./-]+$")

    private fun parseOverrides(toml: Toml): Map<String, Long> {
        val table = toml.getTable("stacking.overrides") ?: return emptyMap()
        return table.toMap().entries.mapNotNull { (key, raw) ->
            val normalized = key.trim()
            if (!overrideKeyPattern.matches(normalized)) return@mapNotNull null
            val value = when (raw) {
                is Number -> raw.toLong()
                is String -> raw.toLongOrNull()
                else -> null
            }
            value?.let { normalized to sanitizeOverride(it) }
        }.toMap()
    }

    /**
     * Loads the configuration from the file (or creates it by default).
     * @return The loaded configuration.
     */
    fun loadConfig(): StackableToolsConfig {
        val configFile = File(CONFIG_FILE_PATH)
        
        if (!configFile.exists()) {
            createDefaultConfig(configFile)
        }
        
        return try {
            val toml = Toml().read(configFile)
            
            val logging = StackableToolsConfig.LoggingConfig(
                enable = toml.getBoolean("logging.enable", true),
                level = toml.getString("logging.level", "INFO")
            )

            val categoriesRaw = toml.getList<String>("stacking.active_categories") ?: listOf()
            val categories = categoriesRaw.mapNotNull { StackingCategory.fromString(it) }
                .ifEmpty { StackableToolsConfig.getDefault().stacking.activeCategories }

            val stacking = StackableToolsConfig.StackingConfig(
                enable = toml.getBoolean("stacking.enable", true),
                maxStackSize = sanitizeSize(toml.getLong("stacking.max_stack_size", 64L)),
                maxToolStackSize = sanitizeSize(toml.getLong("stacking.max_tool_stack_size", 8L)),
                maxPotionStackSize = sanitizeSize(toml.getLong("stacking.max_potion_stack_size", 16L)),
                maxEnchantedBooksStackSize = sanitizeSize(toml.getLong("stacking.max_enchanted_book_stack_size", 4L)),
                maxWeaponsStackSize = sanitizeSize(toml.getLong("stacking.max_weapon_stack_size", 1L)),
                maxElytraStackSize = sanitizeSize(toml.getLong("stacking.max_elytra_stack_size", 1L)),
                maxArmorPieceStackSize = sanitizeSize(toml.getLong("stacking.max_armor_piece_stack_size", 1L)),
                activeCategories = categories,
                excludedItemIds = toml.getList<String>("stacking.excluded_item_ids")?.filterNotNull() ?: listOf(),
                manualStackableItemIds = toml.getList<String>("stacking.manual_item_ids")?.filterNotNull() ?: listOf(),
                overrides = parseOverrides(toml)
            )

            val config = StackableToolsConfig(logging, stacking, true)
            cachedConfig = config
            CustomLogger.info("Configuration successfully loaded from $CONFIG_FILE_PATH")
            config
        } catch (e: Exception) {
            val defaultConfig = StackableToolsConfig(isLoaded = true)
            cachedConfig = defaultConfig
            CustomLogger.error("CRITICAL: Fatal error while loading configuration: ${e.message}")
            CustomLogger.error("Default configuration will be used.")
            defaultConfig
        }
    }

    /**
     * Saves the configuration to the TOML file.
     * @param config The configuration to save.
     */
    fun saveConfig(config: StackableToolsConfig) {
        val configFile = File(CONFIG_FILE_PATH)
        val writer = TomlWriter()

        try {
            configFile.parentFile?.mkdirs()
            
            val data = mapOf(
                "logging" to mapOf(
                    "enable" to config.logging.enable,
                    "level" to config.logging.level
                ),
                "stacking" to mapOf(
                    "enable" to config.stacking.enable,
                    "max_stack_size" to config.stacking.maxStackSize,
                    "max_tool_stack_size" to config.stacking.maxToolStackSize,
                    "max_potion_stack_size" to config.stacking.maxPotionStackSize,
                    "max_enchanted_book_stack_size" to config.stacking.maxEnchantedBooksStackSize,
                    "max_weapon_stack_size" to config.stacking.maxWeaponsStackSize,
                    "max_elytra_stack_size" to config.stacking.maxElytraStackSize,
                    "max_armor_piece_stack_size" to config.stacking.maxArmorPieceStackSize,
                    "active_categories" to config.stacking.activeCategories.map { it.key },
                    "excluded_item_ids" to config.stacking.excludedItemIds,
                    "manual_item_ids" to config.stacking.manualStackableItemIds,
                    "overrides" to config.stacking.overrides
                )
            )
            
            writer.write(data, configFile)
            cachedConfig = config
        } catch (e: Exception) {
            CustomLogger.error("Error while saving config: ${e.message}")
        }
    }

    private val configSetters: Map<String, (StackableToolsConfig, Any) -> StackableToolsConfig> = mapOf(
        "logging.enable" to { c, v -> c.copy(logging = c.logging.copy(enable = v as Boolean)) },
        "logging.level" to { c, v -> c.copy(logging = c.logging.copy(level = v as String)) },
        "stacking.enable" to { c, v -> c.copy(stacking = c.stacking.copy(enable = v as Boolean)) },
        "stacking.max_stack_size" to { c, v -> c.copy(stacking = c.stacking.copy(maxStackSize = v as Long)) },
        "stacking.max_tool_stack_size" to { c, v -> c.copy(stacking = c.stacking.copy(maxToolStackSize = v as Long)) },
        "stacking.max_potion_stack_size" to { c, v -> c.copy(stacking = c.stacking.copy(maxPotionStackSize = v as Long)) },
        "stacking.max_enchanted_book_stack_size" to { c, v -> c.copy(stacking = c.stacking.copy(maxEnchantedBooksStackSize = v as Long)) },
        "stacking.max_weapon_stack_size" to { c, v -> c.copy(stacking = c.stacking.copy(maxWeaponsStackSize = v as Long)) },
        "stacking.max_elytra_stack_size" to { c, v -> c.copy(stacking = c.stacking.copy(maxElytraStackSize = v as Long)) },
        "stacking.max_armor_piece_stack_size" to { c, v -> c.copy(stacking = c.stacking.copy(maxArmorPieceStackSize = v as Long)) },
        "stacking.active_categories" to { c, v ->
            val list = (v as? List<*>)?.mapNotNull { it?.toString()?.let(StackingCategory::fromString) } ?: c.stacking.activeCategories
            c.copy(stacking = c.stacking.copy(activeCategories = list))
        },
        "stacking.excluded_item_ids" to { c, v ->
            c.copy(stacking = c.stacking.copy(excludedItemIds = (v as? List<*>)?.mapNotNull { it?.toString() } ?: c.stacking.excludedItemIds))
        },
        "stacking.manual_item_ids" to { c, v ->
            c.copy(stacking = c.stacking.copy(manualStackableItemIds = (v as? List<*>)?.mapNotNull { it?.toString() } ?: c.stacking.manualStackableItemIds))
        }
    )

    fun updateValue(path: String, value: Any) {
        val current = getConfig()
        val updater = configSetters[path] ?: return
        val updated = updater(current, value)
        if (updated != current) {
            saveConfig(updated)
        }
    }

    fun setStackingEnabled(enabled: Boolean): StackableToolsConfig {
        val current = getConfig()
        val updated = current.copy(stacking = current.stacking.copy(enable = enabled))
        saveConfig(updated)
        return updated
    }

    fun setCategorySize(category: StackingCategory, value: Long): StackableToolsConfig {
        val current = getConfig()
        val size = sanitizeSize(value)
        val stacking = when (category) {
            StackingCategory.TOOLS -> current.stacking.copy(maxToolStackSize = size)
            StackingCategory.POTIONS -> current.stacking.copy(maxPotionStackSize = size)
            StackingCategory.ENCHANTED_BOOKS -> current.stacking.copy(maxEnchantedBooksStackSize = size)
            StackingCategory.WEAPONS -> current.stacking.copy(maxWeaponsStackSize = size)
            StackingCategory.ELYTRA -> current.stacking.copy(maxElytraStackSize = size)
            StackingCategory.ARMORS -> current.stacking.copy(maxArmorPieceStackSize = size)
            StackingCategory.ALL -> current.stacking.copy(maxStackSize = size)
        }
        val updated = current.copy(stacking = stacking)
        saveConfig(updated)
        return updated
    }

    fun setOverride(key: String, value: Long): StackableToolsConfig {
        val current = getConfig()
        val normalized = key.trim()
        if (normalized.isEmpty()) return current
        val overrides = current.stacking.overrides.toMutableMap()
        val size = sanitizeOverride(value)
        if (size <= 0) overrides.remove(normalized) else overrides[normalized] = size
        val updated = current.copy(stacking = current.stacking.copy(overrides = overrides))
        saveConfig(updated)
        return updated
    }

    fun removeOverride(key: String): StackableToolsConfig {
        val current = getConfig()
        val overrides = current.stacking.overrides.toMutableMap()
        overrides.remove(key.trim())
        val updated = current.copy(stacking = current.stacking.copy(overrides = overrides))
        saveConfig(updated)
        return updated
    }

    /**
     * Creates a default configuration file based on internal default values.
     * @param configFile The target file where the default configuration will be saved.
     */
    private fun createDefaultConfig(configFile: File) {
        try {
            configFile.parentFile?.mkdirs()
            
            // Use default object structure to guarantee consistency
            val defaultConfig = StackableToolsConfig.getDefault()
            saveConfig(defaultConfig)
            
            CustomLogger.info("Default config generated from internal values.")
        } catch (e: Exception) {
            CustomLogger.error("Error creating default config: ${e.message}")
        }
    }
}
