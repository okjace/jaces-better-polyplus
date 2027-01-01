@file:OptIn(ExperimentalOneConfigUiApi::class)

package dev.jace.betterpolyplus

import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.render.pipeline.RenderTarget
import org.lwjgl.BufferUtils
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI
import org.polyfrost.polyplus.client.gui.MainMenuReplacement
import org.polyfrost.polyplus.client.gui.PolyPlusLobbyScreen
import org.polyfrost.polyplus.client.lobby.LobbyScene
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import javax.imageio.ImageIO
import dev.jace.betterpolyplus.BetterPolyPlusConfig as Config

/**
 * What the lobby last looked like. The scene can't load while a world is open and takes a moment afterwards, which is
 * longer than most of the screens between two worlds stay up, so those show this instead.
 */
object LobbyPicture {
    private const val INTERVAL = 1000L
    private const val STEADY = 2000L
    private const val BACKDROP = 0xFF11171C.toInt()

    private var target: RenderTarget? = null
    private var takenAt = 0L
    private var steadySince = 0L
    private var lastFrame = 0L

    /** Last session's picture, for servers joined before the lobby was up long enough for a new one. */
    private val file: Path = FabricLoader.getInstance().configDir.resolve("jacesbetterpolyplus/lobby.png")
    private var stored: BufferedImage? = null
    private var saved = false

    fun load() {
        Thread.ofVirtual().start {
            if (!Files.isRegularFile(file)) return@start
            val image = runCatching { Files.newInputStream(file).use(ImageIO::read) }.getOrNull() ?: return@start
            Minecraft.getInstance().execute { if (target == null) stored = image }
        }
    }

    private fun save(picture: RenderTarget) {
        saved = true
        val image = Game.read(picture)
        Thread.ofVirtual().start {
            runCatching {
                Files.createDirectories(file.parent)
                val part = file.resolveSibling("lobby.png.part")
                Files.newOutputStream(part).use { ImageIO.write(image, "png", it) }
                Files.move(part, file, StandardCopyOption.REPLACE_EXISTING)
            }
        }
    }

    private fun picture(): RenderTarget? {
        val image = stored ?: return target
        stored = null
        if (target != null) return target
        val width = image.width
        val height = image.height
        val pixels = BufferUtils.createByteBuffer(width * height * 4)
        // Frames are stored upside down
        for (y in height - 1 downTo 0) for (x in 0 until width) {
            val pixel = image.getRGB(x, y)
            pixels.put((pixel shr 16).toByte()).put((pixel shr 8).toByte()).put(pixel.toByte()).put(-1)
        }
        pixels.flip()
        val picture = Game.picture(width, height)
        Game.upload(picture, pixels)
        target = picture
        return picture
    }

    /** Called with each finished frame of a world or scene, before any interface is drawn on it. */
    @JvmStatic
    fun capture() {
        // The scene stands in for the open world while it is drawn, so the world says nothing here
        if (!Config.backgroundEverywhere || !LobbyScene.showing()) return
        // Only the view the lobby rests on: not its opening, nor the sky the camera flies off into and waits in while joining
        if (Game.screen() !is PolyPlusLobbyScreen || LobbyScene.introProgress() < 1f || LobbyScene.departProgress > 0f || LobbyScene.held()) {
            lastFrame = 0L
            return
        }
        val now = Minecraft.getTime()
        // Resource reloads interrupt the scene, whose blocks then take a moment to come back
        if (now - lastFrame > 500L) steadySince = now
        lastFrame = now
        if (now - steadySince < STEADY || (target != null && now - takenAt < INTERVAL)) return
        val frame = Game.frame()
        var picture = target
        if (picture == null || picture.width != frame.width || picture.height != frame.height) {
            picture?.destroyBuffers()
            picture = Game.picture(frame.width, frame.height)
            target = picture
        }
        Game.copy(frame, picture)
        takenAt = now
        stored = null
        if (!saved) save(picture)
    }

    @JvmStatic
    fun available(): Boolean = taken() && Config.backgroundEverywhere && MainMenuReplacement.enabled() && !sceneVisible()

    @JvmStatic
    fun taken(): Boolean = target != null || stored != null

    /** The lobby keeps its opening, and OneConfig its own look. */
    fun ownBackdrop(screen: Screen): Boolean = screen is PolyPlusLobbyScreen || OneConfigUI.isOneConfigScreen(screen)

    /** The scene builds up from nothing, which the picture covers. */
    private fun sceneVisible(): Boolean = LobbyScene.showing() && LobbyScene.introProgress() >= 1f

    /** Puts the lobby behind [screen] in place of the game's dirt, or returns false when it shouldn't be there. */
    @JvmStatic
    fun background(screen: Screen): Boolean {
        val outside = Minecraft.getInstance().world == null
        if (ownBackdrop(screen) || !(if (outside) Menus.wantsScene(screen) || Menus.transitional(screen) else Menus.transitional(screen))) return false
        val side = LobbyBar.marginOf(screen)
        val left = -side
        val top = -LobbyBar.topOf(screen)
        val right = screen.width + side
        val bottom = screen.height + side
        if (!draw(left, top, right, bottom)) {
            if (!LobbyScene.showing()) {
                if (!Menus.wantsScene(screen) || !Menus.lobbyInUse()) return false
                Paint.fill(left, top, right, bottom, BACKDROP)
                return true
            }
        }
        if (Config.blurBackground) Game.blur()
        return true
    }

    /** Fills the window while a world is being loaded, when there is no screen. */
    @JvmStatic
    fun fill() {
        val window = Game.window()
        if (draw(0, 0, window.width, window.height) && Config.blurBackground) Game.blur()
    }

    /** Fills the window, cropping the picture if the window changed shape. */
    private fun draw(left: Int, top: Int, right: Int, bottom: Int): Boolean {
        if (!available()) return false
        val picture = picture() ?: return false
        val window = (right - left).toFloat() / (bottom - top)
        val shape = picture.width.toFloat() / picture.height
        val cutX = if (window < shape) (1 - window / shape) / 2 else 0f
        val cutY = if (window > shape) (1 - shape / window) / 2 else 0f
        // Frames are stored upside down
        Paint.texture(picture.colorTextureId, left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat(), cutX, 1 - cutY, 1 - cutX, cutY)
        return true
    }
}
