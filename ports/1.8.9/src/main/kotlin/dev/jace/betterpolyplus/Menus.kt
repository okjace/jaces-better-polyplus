@file:OptIn(ExperimentalOneConfigUiApi::class)

package dev.jace.betterpolyplus

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screen.ConfirmScreen
import net.minecraft.client.gui.screen.FatalErrorScreen
import net.minecraft.client.gui.screen.OutOfMemoryScreen
import net.minecraft.client.gui.screen.ProgressScreen
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.gui.screen.game.BookEditScreen
import net.minecraft.client.gui.screen.game.ChatScreen
import net.minecraft.client.gui.screen.game.CommandBlockScreen
import net.minecraft.client.gui.screen.game.DeathScreen
import net.minecraft.client.gui.screen.game.SignEditScreen
import net.minecraft.client.gui.screen.game.inventory.InventoryMenuScreen
import net.minecraft.client.gui.screen.menu.GameMenuScreen
import net.minecraft.client.gui.screen.menu.TitleScreen
import net.minecraft.client.gui.screen.menu.multiplayer.ConnectScreen
import net.minecraft.client.gui.screen.menu.multiplayer.DownloadingTerrainScreen
import net.minecraft.client.sound.SoundCategory
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI
import org.polyfrost.oneconfig.api.ui.v1.platform.isOneConfigComposeScreen
import org.polyfrost.polyplus.client.gui.MainMenuReplacement
import org.polyfrost.polyplus.client.gui.PolyPlusLobbyScreen
import org.polyfrost.polyplus.client.gui.lobbyshell.onboardingPending
import org.polyfrost.polyplus.client.gui.pausescreen.OneClientPauseScreen
import org.polyfrost.polyplus.client.gui.screens.ScreenShell
import org.polyfrost.polyplus.client.gui.screens.ShellScreen
import org.polyfrost.polyplus.client.lobby.LobbyScene
import dev.jace.betterpolyplus.BetterPolyPlusConfig as Config

/** Decides which menus get the lobby's background, music and top bar. */
object Menus {
    private var paused = false

    private val mc get() = Minecraft.getInstance()

    fun tick() {
        val screen = Game.screen()
        paused = mc.world != null && !LobbyScene.terrainActive() && screen != null && (paused || screen is GameMenuScreen || screen is OneClientPauseScreen)
        // The lobby normally starts the scene itself; this covers menus reached without passing through it, like after a kick
        if (LobbyScene.phase == LobbyScene.Phase.IDLE && showsScene(screen)) LobbyScene.start()
        // The opening belongs to the lobby itself, other menus go straight to the scene
        if (screen != null && LobbyPicture.taken() && !LobbyPicture.ownBackdrop(screen) && wantsScene(screen) && LobbyScene.phase == LobbyScene.Phase.READY && LobbyScene.introPlaying()) LobbyScene.skipIntro()
        // A paused game stops updating sound volumes, which would leave the music stuck at the start of its fade
        if (mc.isPaused && pauseMusic()) mc.soundManager.setVolume(SoundCategory.MUSIC, mc.options.getSoundCategoryVolume(SoundCategory.MUSIC))
    }

    /** Whether [screen] is a lobby page, OneConfig, or anything else PolyPlus already draws over the scene. */
    private fun ownScene(screen: Screen): Boolean =
        screen is PolyPlusLobbyScreen || OneConfigUI.isOneConfigScreen(screen) || (screen is ShellScreen && screen.shell == ScreenShell.Lobby)

    /** Screens that come and go while a world is loading or a server is being joined. */
    @JvmStatic
    fun transitional(screen: Screen): Boolean = screen is ConnectScreen || screen is DownloadingTerrainScreen || screen is ProgressScreen

    @JvmStatic
    fun lobbyInUse(): Boolean = MainMenuReplacement.enabled() && LobbyScene.phase != LobbyScene.Phase.FAILED

    @JvmStatic
    fun showsScene(screen: Any?): Boolean = wantsScene(screen) && lobbyInUse()

    @JvmStatic
    fun wantsScene(screen: Any?): Boolean =
        Config.backgroundEverywhere && screen is Screen && !transitional(screen) && screen !is TitleScreen && mc.world == null && MainMenuReplacement.enabled()

    /** Replaces PolyPlus's own answer to whether the lobby's music should be playing. */
    @JvmStatic
    fun playsMusic(original: Boolean): Boolean {
        if (mc.world != null) return original || pauseMusic()
        val screen = Game.screen() ?: return original
        if (!lobbyInUse() || ownScene(screen)) return original
        // Joining keeps PolyPlus's own fade out
        return if (transitional(screen)) original else Config.musicEverywhere
    }

    @JvmStatic
    fun pauseMusic(): Boolean = paused && Config.musicWhilePaused && MainMenuReplacement.enabled()

    @JvmStatic
    fun lobbyStyle(): Boolean = Config.lobbyStyleMenus && mc.world == null && lobbyInUse()

    /** Whether [screen] is a vanilla or modded menu that gets moved into a lobby style panel. */
    @JvmStatic
    fun showsPanel(screen: Screen): Boolean {
        if (isOneConfigComposeScreen(screen) || transitional(screen) || screen is TitleScreen || screen is GameMenuScreen) return false
        // In a world only menus reached from the pause menu count, not inventories and the like
        if (mc.world != null) return paused && Config.styleWidgets && !partOfGame(screen) && MainMenuReplacement.enabled()
        return lobbyInUse() && !onboardingPending() && (Config.buttonsEverywhere || Config.styleWidgets)
    }

    private fun partOfGame(screen: Screen) = screen is InventoryMenuScreen || screen is SignEditScreen || screen is CommandBlockScreen ||
        screen is BookEditScreen || screen is ChatScreen || screen is DeathScreen

    /** Whether the lobby's top bar goes above that panel. */
    @JvmStatic
    fun showsBar(screen: Screen): Boolean =
        Config.buttonsEverywhere && mc.world == null && showsPanel(screen) &&
            // These wait for an answer, so leaving them through a tab would leave the game hanging
            screen !is ConfirmScreen && screen !is OutOfMemoryScreen && screen !is FatalErrorScreen
}
