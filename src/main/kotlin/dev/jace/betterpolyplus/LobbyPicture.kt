@file:OptIn(ExperimentalOneConfigUiApi::class)

package dev.jace.betterpolyplus

import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.pipeline.TextureTarget
import com.mojang.blaze3d.platform.NativeImage
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.client.Screenshot
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.util.Util
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI
import org.polyfrost.polyplus.client.gui.MainMenuReplacement
import org.polyfrost.polyplus.client.gui.PolyPlusLobbyScreen
import org.polyfrost.polyplus.client.lobby.LobbyScene
import dev.jace.betterpolyplus.BetterPolyPlusConfig as Config

/**
 * What the lobby last looked like. The scene can't load while a world is open and takes a moment afterwards, which is
 * longer than most of the screens between two worlds stay up, so those show this instead.
 */
object LobbyPicture {
    private const val INTERVAL = 1000L
    private const val STEADY = 1000L
    private const val BACKDROP = 0xFF11171C.toInt()

    private var target: TextureTarget? = null
    private var takenAt = 0L
    private var steadySince = 0L
    private var lastFrame = 0L

    /** Last session's picture, for servers joined before the lobby was up long enough for a new one. */
    private val file: Path = FabricLoader.getInstance().configDir.resolve("jacesbetterpolyplus/lobby.png")
    private var stored: NativeImage? = null
    private var saved = false

    fun load() {
        Util.ioPool().execute {
            if (!Files.isRegularFile(file)) return@execute
            val image = runCatching { Files.newInputStream(file).use(NativeImage::read) }.getOrNull() ?: return@execute
            Minecraft.getInstance().execute { if (target == null) stored = image else image.close() }
        }
    }

    private fun save(picture: RenderTarget) {
        saved = true
        Screenshot.takeScreenshot(picture) { image ->
            Util.ioPool().execute {
                image.use {
                    runCatching {
                        Files.createDirectories(file.parent)
                        val part = file.resolveSibling("lobby.png.part")
                        it.writeToFile(part)
                        Files.move(part, file, StandardCopyOption.REPLACE_EXISTING)
                    }
                }
            }
        }
    }

    private fun picture(): TextureTarget? {
        val image = stored ?: return target
        stored = null
        image.use {
            if (target != null) return target
            val width = it.width
            val height = it.height
            val pixels = ByteBuffer.allocateDirect(width * height * 4)
            // Frames are stored upside down
            for (y in height - 1 downTo 0) for (x in 0 until width) {
                val pixel = it.getPixel(x, y)
                pixels.put((pixel shr 16).toByte()).put((pixel shr 8).toByte()).put(pixel.toByte()).put(-1)
            }
            val picture = Game.picture(width, height)
            Game.upload(picture, pixels.flip())
            target = picture
        }
        return target
    }

    /** Called with each finished frame of a world or scene, before any interface is drawn on it. */
    @JvmStatic
    fun capture(frame: RenderTarget) {
        val mc = Minecraft.getInstance()
        // The scene stands in for the open world while it is drawn, so the level says nothing here
        if (!Config.backgroundEverywhere || !LobbyScene.showing()) return
        // Only the view the lobby rests on: not its opening, nor the sky the camera flies off into and waits in while joining
        if (Game.screen() !is PolyPlusLobbyScreen || LobbyScene.introProgress() < 1f || LobbyScene.departProgress > 0f || LobbyScene.held()) {
            lastFrame = 0L
            return
        }
        val now = Util.getMillis()
        // Resource reloads interrupt the scene, whose blocks then take a moment to come back
        if (now - lastFrame > 500L) steadySince = now
        lastFrame = now
        if (now - steadySince < STEADY || !mc.levelRenderer.hasRenderedAllSections()) return
        if (target != null && now - takenAt < INTERVAL) return
        var picture = target
        if (picture == null || picture.width != frame.width || picture.height != frame.height) {
            picture?.destroyBuffers()
            picture = Game.picture(frame.width, frame.height, frame)
            target = picture
        }
        Game.copy(frame, picture)
        takenAt = now
        stored?.close()
        stored = null
        if (!saved) save(picture)
    }

    @JvmStatic
    fun available(): Boolean =
        taken() && Config.backgroundEverywhere && MainMenuReplacement.enabled() && !sceneVisible()

    @JvmStatic
    fun taken(): Boolean = target != null || stored != null

    /** The lobby keeps its opening, and OneConfig its own look. */
    fun ownBackdrop(screen: Screen): Boolean = screen is PolyPlusLobbyScreen || OneConfigUI.isOneConfigScreen(screen)

    /** The scene builds up from nothing, which the picture covers. */
    private fun sceneVisible(): Boolean = LobbyScene.showing() && LobbyScene.introProgress() >= 1f

    /** Stands in for the game's own panorama behind [screen]. */
    @JvmStatic
    fun replacePanorama(graphics: GuiGraphicsExtractor, screen: Screen): Boolean {
        if (!Menus.wantsScene(screen) || ownBackdrop(screen)) return false
        if (draw(graphics, screen)) return true
        if (LobbyScene.showing() || !Menus.lobbyInUse()) return false
        val side = LobbyBar.marginOf(screen)
        graphics.fill(-side, -LobbyBar.topOf(screen), screen.width + side, screen.height + side, BACKDROP)
        return true
    }

    /** Fills the window behind [screen], cropping the picture if the window changed shape. */
    @JvmStatic
    fun draw(graphics: GuiGraphicsExtractor, screen: Screen): Boolean {
        if (!available() || ownBackdrop(screen)) return false
        val picture = picture() ?: return false
        // Menus inside the lobby's panel are drawn smaller than the window
        val side = LobbyBar.marginOf(screen)
        val left = -side
        val top = -LobbyBar.topOf(screen)
        val right = screen.width + side
        val bottom = screen.height + side
        val window = (right - left).toFloat() / (bottom - top)
        val shape = picture.width.toFloat() / picture.height
        val cutX = if (window < shape) (1 - window / shape) / 2 else 0f
        val cutY = if (window > shape) (1 - shape / window) / 2 else 0f
        graphics.fill(left, top, right, bottom, 0xFF000000.toInt())
        // Frames are stored upside down
        Game.draw(graphics, picture, left, top, right, bottom, cutX, 1 - cutX, 1 - cutY, cutY)
        // The blur only reaches what lies in the layers below
        graphics.nextStratum()
        return true
    }
}
