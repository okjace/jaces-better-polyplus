package dev.jace.betterpolyplus

import net.fabricmc.api.ClientModInitializer
import org.apache.logging.log4j.LogManager

object BetterPolyPlus : ClientModInitializer {
    @JvmField
    val LOGGER = LogManager.getLogger("Jace's Better PolyPlus")

    override fun onInitializeClient() {
        // Loads the config, which registers its page in OneConfig
        BetterPolyPlusConfig
        LobbyPicture.load()
    }

    @JvmStatic
    fun tick() {
        Menus.tick()
        LobbyBar.tick()
        Calls.tick()
        HostedWorld.tick()
    }
}
