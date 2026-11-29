package stackabletools

import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.common.Mod
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.RegisterCommandsEvent
import net.neoforged.neoforge.event.RegisterGameTestsEvent
import net.neoforged.neoforge.gametest.GameTestHooks

@Mod("stackabletools")
class StackableToolsNeoForge(
    modEventBus: IEventBus,
    modContainer: ModContainer
) {
    init {
        StackableToolsBootstrap.initialize(modContainer.modInfo.version.toString())
        NeoForge.EVENT_BUS.addListener { event: RegisterCommandsEvent ->
            StackableToolsCommands.register(event.dispatcher)
        }
        if (GameTestHooks.isGametestEnabled()) {
            modEventBus.addListener { event: RegisterGameTestsEvent ->
                StackableToolsNeoForgeGameTests.register(event)
            }
        }
    }
}
