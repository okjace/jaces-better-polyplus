package dev.jace.betterpolyplus

import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import org.apache.logging.log4j.LogManager

object BetterPolyPlus : ClientModInitializer {
    @JvmField
    val LOGGER = LogManager.getLogger("Jace's Better PolyPlus")

    override fun onInitializeClient() {
        // Loads the config, which registers its page in OneConfig
        BetterPolyPlusConfig
        LobbyPicture.load()
        ClientTickEvents.START_CLIENT_TICK.register {
            Menus.tick(it)
            LobbyBar.tick(it)
            Calls.tick()
            HostedWorld.tick()
        }
    }
}
