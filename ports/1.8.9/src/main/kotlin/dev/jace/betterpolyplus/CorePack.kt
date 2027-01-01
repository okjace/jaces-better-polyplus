package dev.jace.betterpolyplus

import dev.jace.betterpolyplus.LobbyWidgets.accent
import dev.jace.betterpolyplus.LobbyWidgets.border
import dev.jace.betterpolyplus.LobbyWidgets.component
import dev.jace.betterpolyplus.LobbyWidgets.faded
import dev.jace.betterpolyplus.LobbyWidgets.text
import net.minecraft.resource.Identifier
import java.awt.AlphaComposite
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import dev.jace.betterpolyplus.BetterPolyPlusConfig as Config

/**
 * Repaints the game's own button, hotbar and HUD pictures as they are loaded, whichever resource pack they come from.
 *
 * Whatever draws them without going through the game's usual widgets then matches too.
 */
object CorePack {
    private const val WIDGETS = "textures/gui/widgets.png"
    private const val ICONS = "textures/gui/icons.png"
    private const val RADIUS = 3f

    @JvmStatic
    fun restyle(texture: Identifier, image: BufferedImage): BufferedImage =
        if (!restyles(texture)) image else if (texture.path == WIDGETS) paint(image) else paintIcons(image)

    /** Whether [texture] has another look than in its file. */
    @JvmStatic
    fun restyles(texture: Identifier): Boolean =
        Config.replaceTextures && texture.namespace == "minecraft" && (texture.path == WIDGETS || (texture.path == ICONS && Config.styleHud))

    /** Buttons share their picture with other things, which stay as the packs below have them. */
    private fun paint(base: BufferedImage): BufferedImage {
        val detail = max(Paint.scale().coerceAtMost(6), base.width / 256)
        val image = enlarge(base, detail)
        val pen = image.createGraphics()
        pen.composite = AlphaComposite.Clear
        pen.fillRect(0, 0, 182 * detail, 106 * detail)
        pen.fillRect(182 * detail, 46 * detail, 18 * detail, 60 * detail)
        pen.dispose()
        fun box(x: Int, y: Int, width: Int, height: Int, fill: Int, line: Int) =
            draw(width * detail, height * detail, detail, fill, line) { px, py, color -> image.setRGB(x * detail + px, y * detail + py, color) }
        for (slot in 0 until 9) box(1 + slot * 20, 1, 20, 20, faded(component, 0.88f), border)
        box(2, 24, 20, 20, faded(accent, 0.35f), accent)
        box(0, 46, 200, 20, faded(component, 0.45f), faded(border, 0.5f))
        box(0, 66, 200, 20, component, border)
        box(0, 86, 200, 20, LobbyWidgets.lighter(component), faded(text, 0.45f))
        return image
    }

    /** The hearts, food and so on, and the experience, boss and jump bars. The crosshair and connection bars stay. */
    private fun paintIcons(base: BufferedImage): BufferedImage {
        val detail = max(Paint.scale().coerceAtMost(6), base.width / 256)
        val image = enlarge(base, detail)
        val pen = image.createGraphics()
        val size = 9 * detail
        for (row in listOf(0, 9, 18, 27, 45)) for (column in 0 until 26) {
            val pictures = GameStyle.icon(column, row)
            if (pictures.isEmpty()) continue
            val x = (16 + column * 9) * detail
            pen.composite = AlphaComposite.Clear
            pen.fillRect(x, row * detail, size, size)
            pen.composite = AlphaComposite.SrcOver
            for ((name, color) in pictures) pen.drawImage(tinted(name, color, minOf(detail, 6)) ?: continue, x, row * detail, size, size, null)
        }
        for (row in 64..89 step 5) {
            pen.composite = AlphaComposite.Clear
            pen.fillRect(0, row * detail, 182 * detail, 5 * detail)
            val edge = detail / 2
            draw(182 * detail, 5 * detail - edge * 2, detail, GameStyle.bar(row), 0) { x, y, color -> image.setRGB(x, row * detail + edge + y, color) }
        }
        pen.dispose()
        return image
    }

    /** One of this mod's white icons in [color]. */
    private fun tinted(name: String, color: Int, scale: Int): BufferedImage? {
        val icon = CorePack::class.java.getResourceAsStream("/assets/jacesbetterpolyplus/textures/gui/sprites/${name}_${scale * 9}.png")?.use(ImageIO::read) ?: return null
        val image = BufferedImage(icon.width, icon.height, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until icon.height) for (x in 0 until icon.width) image.setRGB(x, y, faded(color, (icon.getRGB(x, y) ushr 24) / 255f))
        return image
    }

    private fun enlarge(base: BufferedImage, detail: Int): BufferedImage {
        val image = BufferedImage(256 * detail, 256 * detail, BufferedImage.TYPE_INT_ARGB)
        val pen = image.createGraphics()
        pen.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)
        pen.drawImage(base, 0, 0, image.width, image.height, null)
        pen.dispose()
        return image
    }

    /** A rounded box with a thin [line] along its edge. */
    private fun draw(width: Int, height: Int, detail: Int, fill: Int, line: Int, set: (Int, Int, Int) -> Unit) {
        for (y in 0 until height) for (x in 0 until width) {
            val depth = depth(x + 0.5f, y + 0.5f, width.toFloat(), height.toFloat(), detail)
            val inside = (depth + 0.5f).coerceIn(0f, 1f)
            val edge = (max(1f, detail / 3f) - depth + 0.5f).coerceIn(0f, 1f)
            set(x, y, faded(over(faded(line, edge), fill), inside))
        }
    }

    /** How far a point is from the edge of a rounded box, negative outside. */
    private fun depth(x: Float, y: Float, width: Float, height: Float, detail: Int): Float {
        val radius = min(RADIUS * detail, height / 2)
        val dx = max(max(radius - x, x - (width - radius)), 0f)
        val dy = max(max(radius - y, y - (height - radius)), 0f)
        return if (dx > 0f && dy > 0f) radius - hypot(dx, dy) else min(min(x, width - x), min(y, height - y))
    }

    private fun over(top: Int, bottom: Int): Int {
        val a = (top ushr 24) / 255f
        val b = (bottom ushr 24) / 255f * (1f - a)
        if (a + b <= 0f) return 0
        fun channel(shift: Int) = (((top ushr shift and 0xFF) * a + (bottom ushr shift and 0xFF) * b) / (a + b)).roundToInt() shl shift
        return ((a + b) * 255f).roundToInt() shl 24 or channel(16) or channel(8) or channel(0)
    }
}
