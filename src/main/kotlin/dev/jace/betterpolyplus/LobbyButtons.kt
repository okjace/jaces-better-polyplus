package dev.jace.betterpolyplus

import org.polyfrost.polyplus.client.gui.lobbyshell.LobbyPage
import dev.jace.betterpolyplus.BetterPolyPlusConfig as Config

/** Which of the lobby's buttons are switched off. */
object LobbyButtons {
    @JvmStatic
    fun hidesIcon(label: String): Boolean {
        Config.observe()
        return when (label) {
            "Join our Discord" -> !Config.showDiscord
            "Mods" -> !Config.showOneConfig
            "Minecraft settings" -> !Config.showSettings
            "Toggle fullscreen" -> !Config.showFullscreen
            else -> false
        }
    }

    @JvmStatic
    fun hidesDockTile(label: String): Boolean {
        Config.observe()
        return label == "Customize lobby" && !Config.showCustomize
    }

    @JvmStatic
    fun hidesPage(page: Any): Boolean {
        Config.observe()
        return when (page) {
            LobbyPage.Marketplace -> !Config.showMarketplace
            LobbyPage.Stats -> !Config.showStats
            LobbyPage.News -> !Config.showNews
            else -> false
        }
    }

    @JvmStatic
    fun hides(shown: Boolean): Boolean {
        Config.observe()
        return !shown
    }
}
