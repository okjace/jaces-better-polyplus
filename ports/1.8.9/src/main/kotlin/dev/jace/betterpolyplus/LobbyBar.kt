@file:OptIn(ExperimentalOneConfigUiApi::class, ExperimentalDesignUiApi::class)

package dev.jace.betterpolyplus

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.currentComposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import dev.jace.betterpolyplus.mixin.LobbyChromeAccessor
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.render.platform.GlStateManager
import org.lwjgl.opengl.GL11
import org.polyfrost.compose.minecraft.hud.HudLayer
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.ProvidePopupSounds
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.platform.OneConfigComposeOptions
import org.polyfrost.polyplus.client.gui.MenuScale
import org.polyfrost.polyplus.client.gui.PanelSurface
import org.polyfrost.polyplus.client.gui.PolyPlusLobbyScreen
import org.polyfrost.polyplus.client.gui.lobbyshell.LobbyDarkChrome
import org.polyfrost.polyplus.client.gui.lobbyshell.LobbyLayout
import org.polyfrost.polyplus.client.gui.lobbyshell.LobbyPage
import org.polyfrost.polyplus.client.gui.lobbyshell.LocalRootSize
import org.polyfrost.polyplus.client.gui.usableScale
import kotlin.math.ceil

/** The lobby's own top bar, shown on menus that aren't the lobby. */
object LobbyBar {
    /** Backs the bar's buttons, and is the lobby that opens once one of them needs it. */
    private var lobby by mutableStateOf<PolyPlusLobbyScreen?>(null)
    private var owner by mutableStateOf<Screen?>(null)
    private var barScreen: Screen? = null
    private var failed = false

    // Narrower than this and vanilla menus start to overlap themselves
    private const val MIN_WIDTH = 320

    private val layer = HudLayer("jacesbetterpolyplus_lobby_bar", OneConfigComposeOptions) { Overlay() }.apply { visible = false }

    private var insetScreen: Screen? = null
    private var placed = false

    // Off for menus that only get the panel; the layer still runs for those to keep the theme colours current
    private var bar by mutableStateOf(false)

    /** Whether the open menu's widgets should look like the lobby's. Also true while it is still being laid out. */
    @JvmStatic
    fun stylesWidgets(): Boolean = placed && BetterPolyPlusConfig.styleWidgets && !failed && (Minecraft.getInstance().world == null || Game.screen() != null)

    fun interface Sized {
        fun call(width: Int, height: Int)
    }

    /** Sizes [screen] to fit in a lobby panel under the bar, or to the whole window when it gets no bar. */
    @JvmStatic
    fun place(screen: Screen, size: Sized, width: Int, height: Int) {
        var top = 0
        var margin = 0
        val window = Minecraft.getInstance()
        if (!failed && Menus.showsPanel(screen) && window.width > 0 && window.height > 0) {
            val scale = scale(window.width.toFloat(), window.height.toFloat()) * height / window.height
            margin = ceil(LobbyLayout.Margin.value * scale).toInt()
            top = if (Menus.showsBar(screen)) ceil(LobbyLayout.Top.value * scale).toInt() else margin
            // Tiny windows need all their room
            if ((top + margin) * 3 > height) top = 0
            if (top == 0 || width - (margin + LobbyWidgets.PADDING) * 2 < MIN_WIDTH) margin = 0
        }
        placed = top > 0
        (screen as MenuInset).`betterpolyplus$setInset`(top, margin)
        size.call(width - marginOf(screen) * 2, height - top - margin)
    }

    /** Runs [draw] with everything moved to where [screen] was placed. */
    @JvmStatic
    fun drawInset(screen: Screen, draw: Runnable) {
        if (topOf(screen) == 0) return draw.run()
        GlStateManager.pushMatrix()
        GlStateManager.translatef(marginOf(screen).toFloat(), topOf(screen).toFloat(), 0f)
        insetScreen = screen
        try {
            draw.run()
        } finally {
            insetScreen = null
            GlStateManager.popMatrix()
        }
    }

    /** Runs [draw] with nothing showing above [top] or below [bottom] of the screen that is being drawn. */
    @JvmStatic
    fun cut(top: Int, bottom: Int, draw: Runnable) {
        val scale = Paint.scale()
        val height = Minecraft.getInstance().height
        val y = topOf(insetScreen)
        GL11.glEnable(GL11.GL_SCISSOR_TEST)
        GL11.glScissor(0, height - (bottom + y) * scale, Minecraft.getInstance().width, (bottom - top).coerceAtLeast(0) * scale)
        try {
            draw.run()
        } finally {
            GL11.glDisable(GL11.GL_SCISSOR_TEST)
        }
    }

    @JvmStatic
    fun topOf(screen: Screen?): Int = (screen as? MenuInset)?.`betterpolyplus$top`() ?: 0

    /** Room between the window's side and [screen]'s own. */
    @JvmStatic
    fun marginOf(screen: Screen?): Int = outerMargin(screen) + paddingOf(screen)

    @JvmStatic
    fun paddingOf(screen: Screen?): Int = if (outerMargin(screen) > 0) LobbyWidgets.PADDING else 0

    private fun outerMargin(screen: Screen?): Int = (screen as? MenuInset)?.`betterpolyplus$margin`() ?: 0

    /** Width that isn't the screen's, while it is being drawn. */
    @JvmStatic
    fun takenWidth(): Int = marginOf(insetScreen) * 2

    @JvmStatic
    fun takenHeight(): Int = topOf(insetScreen) + outerMargin(insetScreen)

    @JvmStatic
    fun visible(): Boolean = layer.visible && bar

    /** Draws the bar for the current [screen], or puts it away when that screen has none. */
    @JvmStatic
    fun draw(screen: Screen) {
        // The lobby only runs the layer for the theme's colours, so the HUD has them from the start
        val inLobby = screen is PolyPlusLobbyScreen
        val shown = (topOf(screen) > 0 || inLobby) && !failed
        if (layer.visible != shown) layer.visible = shown
        if (!shown) {
            barScreen = null
            return
        }
        barScreen = screen
        try {
            bar = !inLobby && Menus.showsBar(screen)
            if (!inLobby) prepare(screen)
            layer.draw()
        } catch (error: Exception) {
            failed = true
            layer.visible = false
            BetterPolyPlus.LOGGER.error("Couldn't draw the lobby bar, leaving it out until the next launch", error)
        }
    }

    /** Hides the bar when no menu is drawn at all. */
    fun tick() {
        val screen = Game.screen()
        if (layer.visible && screen !== barScreen) layer.visible = false
        if (screen == null || screen === lobby) {
            owner = null
            lobby = null
        }
        follow()
    }

    private fun prepare(screen: Screen) {
        if (owner !== screen) owner = screen
        if (lobby == null) lobby = PolyPlusLobbyScreen(LobbyPage.Settings)
    }

    /** Opens the lobby once a click in the bar moved it to another page or opened its account panel. */
    private fun follow() {
        val target = lobby ?: return
        val shell = target.lobby
        if (shell.page == LobbyPage.Settings && !shell.accountsOpen) return
        val accounts = shell.accountsOpen
        lobby = null
        owner = null
        Game.open(target)
        if (accounts) shell.openAccounts()
    }

    private fun scale(width: Float, height: Float): Float =
        usableScale(MenuScale.scale(minOf(width / LobbyLayout.DESIGN_WIDTH, height / LobbyLayout.DESIGN_HEIGHT)))

    @Composable
    private fun Overlay() {
        val screen = owner
        val window = Minecraft.getInstance()
        val width = window.width.toFloat()
        val height = window.height.toFloat()
        val scale = scale(width, height)
        val fontScale = LocalDensity.current.fontScale
        val density = remember(scale, fontScale) { Density(scale, usableScale(fontScale)) }
        CompositionLocalProvider(LocalDensity provides density, LocalRootSize provides Size(width, height)) {
            ProvidePopupSounds(false) {
                Box(Modifier.fillMaxSize()) {
                    LobbyDarkChrome {
                        val theme = PolyTheme.current
                        LobbyWidgets.panel = PanelSurface.toArgb()
                        LobbyWidgets.border = theme.borderColor.toArgb()
                        LobbyWidgets.component = theme.componentBackground.toArgb()
                        LobbyWidgets.accent = ((theme.accentBrush as? SolidColor)?.value ?: theme.accentTextColor).toArgb()
                        LobbyWidgets.text = theme.textColor.toArgb()
                        if (bar && screen != null) {
                            // Keeps the bar readable over a bright scene
                            val shade = Brush.verticalGradient(
                                0f to theme.pageBackground.copy(alpha = 0.92f),
                                0.7f to theme.pageBackground.copy(alpha = 0.8f),
                                1f to theme.pageBackground.copy(alpha = 0f),
                            )
                            Box(Modifier.fillMaxWidth().height(LobbyLayout.Top).background(shade))
                            Bar(screen)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Bar(screen: Screen) {
        val host = lobby ?: return
        key(host, screen) { LobbyChromeAccessor.navbar(host.lobby, screen, currentComposer, 0) }
    }

    /** Takes the place of the plain name row PolyPlus shows above its own full page menus. */
    @JvmStatic
    @Composable
    fun ShellBar(modifier: Modifier) {
        val screen = remember { Game.screen() } ?: return
        val host = remember { PolyPlusLobbyScreen(LobbyPage.Settings) }
        Box(modifier.fillMaxWidth()) { LobbyChromeAccessor.navbar(host.lobby, screen, currentComposer, 0) }
        LaunchedEffect(host) {
            val shell = host.lobby
            while (true) {
                withFrameNanos { }
                if (shell.page == LobbyPage.Settings && !shell.accountsOpen) continue
                val accounts = shell.accountsOpen
                val mc = Minecraft.getInstance()
                mc.execute {
                    Game.open(host)
                    if (accounts) shell.openAccounts()
                }
                break
            }
        }
    }
}
