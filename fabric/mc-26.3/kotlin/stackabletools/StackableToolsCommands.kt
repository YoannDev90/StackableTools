package stackabletools

import com.mojang.brigadier.arguments.BoolArgumentType
import com.mojang.brigadier.arguments.LongArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.suggestion.SuggestionProvider
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.server.permissions.Permissions
import stackabletools.config.ConfigManager
import stackabletools.config.StackingCategory
import java.awt.Desktop
import java.io.File

object StackableToolsCommands {

    private val categorySuggestions = SuggestionProvider<CommandSourceStack> { _, builder ->
        StackingCategory.values().forEach { builder.suggest(it.key) }
        builder.buildFuture()
    }

    private val itemSuggestions = SuggestionProvider<CommandSourceStack> { _, builder ->
        BuiltInRegistries.ITEM.keySet().forEach { builder.suggest(it.toString()) }
        builder.buildFuture()
    }

    private fun success(source: CommandSourceStack, key: String, vararg args: Any) {
        source.sendSuccess({ Component.translatable(key, *args) }, false)
    }

    private fun failure(source: CommandSourceStack, key: String, vararg args: Any): Int {
        source.sendFailure(Component.translatable(key, *args))
        return 0
    }

    private fun label(key: String): Component = Component.translatable(key)
    private fun stateLabel(enabled: Boolean): Component =
        label(if (enabled) "stackabletools.state.enabled" else "stackabletools.state.disabled")

    fun register() {
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ ->
            dispatcher.register(
                Commands.literal("stackabletools")
                    .then(
                        Commands.literal("reload")
                            .requires { it.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER) }
                            .executes { context ->
                                val config = ConfigManager.loadConfig()
                                if (config.isLoaded) {
                                    success(context.source, "stackabletools.command.reload.success")
                                    1
                                } else {
                                    failure(context.source, "stackabletools.command.reload.failed")
                                }
                            }
                    )
                    .then(
                        Commands.literal("info")
                            .executes { context ->
                                val player = context.source.player
                                    ?: return@executes failure(context.source, "stackabletools.command.player_only")
                                val stack = player.mainHandItem
                                if (stack.isEmpty) {
                                    return@executes failure(context.source, "stackabletools.command.info.empty")
                                }
                                val decision = StackableToolsUtils.stackingDecision(stack)
                                val itemId = StackableToolsUtils.itemIdOf(stack)
                                success(context.source, "stackabletools.command.info.item", itemId)
                                success(
                                    context.source,
                                    "stackabletools.command.info.stackable",
                                    if (decision.stackable) label("stackabletools.state.yes") else label("stackabletools.state.no")
                                )
                                success(context.source, "stackabletools.command.info.max", decision.maxStackSize)
                                success(
                                    context.source,
                                    "stackabletools.command.info.category",
                                    decision.category?.let { label("stackabletools.category.${it.key}") } ?: label("stackabletools.state.none")
                                )
                                success(
                                    context.source,
                                    "stackabletools.command.info.rule",
                                    label("stackabletools.rule.${decision.source.name.lowercase()}"),
                                    decision.matchedRule ?: label("stackabletools.state.none")
                                )
                                1
                            }
                    )
                    .then(
                        Commands.literal("list")
                            .executes { context ->
                                val stacking = ConfigManager.getConfig().stacking
                                success(
                                    context.source,
                                    "stackabletools.command.list.header",
                                    stateLabel(stacking.enable)
                                )
                                StackingCategory.values().forEach { category ->
                                    val size = when (category) {
                                        StackingCategory.TOOLS -> stacking.maxToolStackSize
                                        StackingCategory.POTIONS -> stacking.maxPotionStackSize
                                        StackingCategory.ENCHANTED_BOOKS -> stacking.maxEnchantedBooksStackSize
                                        StackingCategory.WEAPONS -> stacking.maxWeaponsStackSize
                                        StackingCategory.ELYTRA -> stacking.maxElytraStackSize
                                        StackingCategory.ARMORS -> stacking.maxArmorPieceStackSize
                                        StackingCategory.ALL -> stacking.maxStackSize
                                    }
                                    success(context.source, "stackabletools.command.list.category", label("stackabletools.category.${category.key}"), size)
                                }
                                stacking.overrides.toSortedMap().forEach { (key, value) ->
                                    success(context.source, "stackabletools.command.list.override", key, value)
                                }
                                1
                            }
                    )
                    .then(
                        Commands.literal("enable")
                            .requires { it.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER) }
                            .then(
                                Commands.argument("enabled", BoolArgumentType.bool())
                                    .executes { context ->
                                        val enabled = BoolArgumentType.getBool(context, "enabled")
                                        ConfigManager.setStackingEnabled(enabled)
                                        success(
                                            context.source,
                                            "stackabletools.command.enable.success",
                                            stateLabel(enabled)
                                        )
                                        1
                                    }
                            )
                    )
                    .then(
                        Commands.literal("set")
                            .requires { it.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER) }
                            .then(
                                Commands.argument("category", StringArgumentType.word())
                                    .suggests(categorySuggestions)
                                    .then(
                                        Commands.argument("size", LongArgumentType.longArg(1, ConfigManager.MAX_STACK_SIZE))
                                            .executes { context ->
                                                val category = StackingCategory.fromString(
                                                    StringArgumentType.getString(context, "category")
                                                ) ?: return@executes failure(
                                                    context.source,
                                                    "stackabletools.command.set.invalid_category"
                                                )
                                                val size = LongArgumentType.getLong(context, "size")
                                                ConfigManager.setCategorySize(category, size)
                                                success(
                                                    context.source,
                                                    "stackabletools.command.set.success",
                                                    label("stackabletools.category.${category.key}"),
                                                    size
                                                )
                                                1
                                            }
                                    )
                            )
                    )
                    .then(
                        Commands.literal("override")
                            .requires { it.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER) }
                            .then(
                                Commands.argument("id", StringArgumentType.string())
                                    .suggests(itemSuggestions)
                                    .then(
                                        Commands.argument("size", LongArgumentType.longArg(0, ConfigManager.MAX_STACK_SIZE))
                                            .executes { context ->
                                                val rawId = StringArgumentType.getString(context, "id")
                                                val id = rawId.trim()
                                                val identifier = Identifier.tryParse(id.removePrefix("#"))
                                                    ?: return@executes failure(
                                                        context.source,
                                                        "stackabletools.command.override.invalid_id",
                                                        id
                                                    )
                                                if (!id.startsWith("#") && !BuiltInRegistries.ITEM.containsKey(identifier)) {
                                                    return@executes failure(
                                                        context.source,
                                                        "stackabletools.command.override.unknown_item",
                                                        id
                                                    )
                                                }
                                                val size = LongArgumentType.getLong(context, "size")
                                                ConfigManager.setOverride(id, size)
                                                success(
                                                    context.source,
                                                    "stackabletools.command.override.success",
                                                    id,
                                                    size
                                                )
                                                1
                                            }
                                    )
                            )
                    )
                    .then(
                        Commands.literal("unset")
                            .requires { it.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER) }
                            .then(
                                Commands.argument("id", StringArgumentType.string())
                                    .suggests(itemSuggestions)
                                    .executes { context ->
                                        val id = StringArgumentType.getString(context, "id").trim()
                                        ConfigManager.removeOverride(id)
                                        success(context.source, "stackabletools.command.unset.success", id)
                                        1
                                    }
                            )
                    )
            )

            dispatcher.register(
                Commands.literal("config-mod")
                    .requires { it.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER) }
                    .executes { context ->
                        try {
                            val configFile = File("config/stackabletools.toml").absoluteFile
                            if (!configFile.exists()) {
                                return@executes failure(
                                    context.source,
                                    "stackabletools.command.config.missing",
                                    configFile.path
                                )
                            }

                            var opened = false
                            if (Desktop.isDesktopSupported()) {
                                try {
                                    Desktop.getDesktop().open(configFile)
                                    opened = true
                                } catch (_: Exception) {}
                            }
                            if (!opened) {
                                try {
                                    Runtime.getRuntime().exec(arrayOf("xdg-open", configFile.path))
                                    opened = true
                                } catch (_: Exception) {}
                            }
                            if (!opened) {
                                try {
                                    Runtime.getRuntime().exec(arrayOf("gio", "open", configFile.path))
                                    opened = true
                                } catch (_: Exception) {}
                            }

                            if (opened) {
                                success(context.source, "stackabletools.command.config.opened")
                            } else {
                                success(context.source, "stackabletools.command.config.manual", configFile.path)
                            }
                            1
                        } catch (e: Exception) {
                            failure(context.source, "stackabletools.command.config.error", e.message ?: "unknown")
                        }
                    }
            )
        }
    }
}
