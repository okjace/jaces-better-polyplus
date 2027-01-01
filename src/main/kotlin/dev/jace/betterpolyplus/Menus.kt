@file:OptIn(ExperimentalOneConfigUiApi::class)

package dev.jace.betterpolyplus

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.ConfirmScreen
import net.minecraft.client.gui.screens.ConnectScreen
import net.minecraft.client.gui.screens.GenericMessageScreen
import net.minecraft.client.gui.screens.LevelLoadingScreen
import net.minecraft.client.gui.screens.PauseScreen
import net.minecraft.client.gui.screens.ProgressScreen
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.client.gui.screens.multiplayer.ServerReconfigScreen
import net.minecraft.sounds.SoundSource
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
    /** How long a server may take before the scene is loaded for it, as most are done before it would be ready. */
    private const val RECONFIGURE_TICKS = 60

    private var paused = false
    private var reconfiguring = 0

    fun tick(mc: Minecraft) {
        val screen = Game.screen()
        paused = mc.level != null && !LobbyScene.terrainActive() && screen != null && (paused || screen is PauseScreen || screen is OneClientPauseScreen)
        // The lobby normally starts the scene itself; this covers menus reached without passing through it, like after a kick
        reconfiguring = if (screen is ServerReconfigScreen) reconfiguring + 1 else 0
        val brief = reconfiguring in 1..RECONFIGURE_TICKS && LobbyPicture.available()
        if (!brief && LobbyScene.phase == LobbyScene.Phase.IDLE && !Game.loading() && showsScene(screen)) LobbyScene.start()
        // The opening belongs to the lobby itself, other menus go straight to the scene
        if (screen != null && LobbyPicture.taken() && !LobbyPicture.ownBackdrop(screen) && wantsScene(screen) && LobbyScene.phase == LobbyScene.Phase.READY && LobbyScene.introPlaying()) LobbyScene.skipIntro()
        // A paused game stops updating sound volumes, which would leave the music stuck at the start of its fade
        if (mc.isPaused && pauseMusic()) mc.soundManager.refreshCategoryVolume(SoundSource.UI)
    }

    /** Whether [screen] is a lobby page, OneConfig, or anything else PolyPlus already draws over the scene. */
    private fun ownScene(screen: Screen): Boolean =
        screen is PolyPlusLobbyScreen || OneConfigUI.isOneConfigScreen(screen) || (screen is ShellScreen && screen.shell == ScreenShell.Lobby)

    /** Screens that come and go while a world is loading or a server is being joined. */
    @JvmStatic
    fun transitional(screen: Screen): Boolean =
        screen is ConnectScreen || screen is LevelLoadingScreen || screen is ProgressScreen || screen is GenericMessageScreen

    /** Whether the game itself has nothing to draw behind [screen]. Reconfiguring shows up a frame before the world is gone. */
    @JvmStatic
    fun needsPicture(screen: Screen): Boolean =
        if (Minecraft.getInstance().level == null) transitional(screen) else screen is ServerReconfigScreen

    @JvmStatic
    fun lobbyInUse(): Boolean = MainMenuReplacement.enabled() && LobbyScene.phase != LobbyScene.Phase.FAILED

    @JvmStatic
    fun showsScene(screen: Any?): Boolean = wantsScene(screen) && lobbyInUse()

    @JvmStatic
    fun wantsScene(screen: Any?): Boolean =
        Config.backgroundEverywhere && screen is Screen && !transitional(screen) && screen !is TitleScreen &&
            Minecraft.getInstance().level == null && MainMenuReplacement.enabled()

    @JvmStatic
    fun keepsSharp(screen: Screen): Boolean = !Config.blurBackground && !ownScene(screen) && (LobbyScene.showing() || ((Minecraft.getInstance().level == null || screen is LevelLoadingScreen || screen is ServerReconfigScreen) && LobbyPicture.available()))

    /** Replaces PolyPlus's own answer to whether the lobby's music should be playing. */
    @JvmStatic
    fun playsMusic(original: Boolean): Boolean {
        val mc = Minecraft.getInstance()
        if (mc.level != null) return original || pauseMusic()
        val screen = Game.screen() ?: return original
        if (!lobbyInUse() || ownScene(screen)) return original
        // Joining keeps PolyPlus's own fade out
        if (transitional(screen) || (screen is ServerReconfigScreen && !LobbyScene.showing())) return original
        return Config.musicEverywhere
    }

    @JvmStatic
    fun pauseMusic(): Boolean = paused && Config.musicWhilePaused && MainMenuReplacement.enabled()

    @JvmStatic
    fun lobbyStyle(): Boolean = Config.lobbyStyleMenus && Minecraft.getInstance().level == null && lobbyInUse()

    /** Whether [screen] is a vanilla or modded menu that gets moved into a lobby style panel. */
    @JvmStatic
    fun showsPanel(screen: Screen): Boolean {
        if (isOneConfigComposeScreen(screen) || transitional(screen) || screen is TitleScreen || screen is PauseScreen) return false
        // In a world only menus reached from the pause menu count, not inventories and the like
        if (Minecraft.getInstance().level != null) return paused && Config.styleWidgets && !screen.isInGameUi && MainMenuReplacement.enabled()
        return lobbyInUse() && !onboardingPending() && (Config.buttonsEverywhere || Config.styleWidgets)
    }

    /** Whether the lobby's top bar goes above that panel. */
    @JvmStatic
    fun showsBar(screen: Screen): Boolean =
        Config.buttonsEverywhere && Minecraft.getInstance().level == null && showsPanel(screen) &&
            // These wait for an answer, so leaving them through a tab would leave the game hanging
            screen !is ConfirmScreen && screen.shouldCloseOnEsc()
}
