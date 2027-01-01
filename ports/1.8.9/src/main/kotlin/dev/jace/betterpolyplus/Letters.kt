package dev.jace.betterpolyplus

import net.minecraft.client.Minecraft
import net.minecraft.client.render.TextRenderer
import net.minecraft.client.render.platform.GlStateManager
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL12
import java.awt.Font
import java.awt.RenderingHints
import java.awt.font.FontRenderContext
import java.awt.geom.Point2D
import java.awt.image.BufferedImage
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** The Polyfrost font in place of the game's own letters, which can only be pictures in this version. */
object Letters {
    private const val SIZE = 9f
    private const val BASELINE = 7.5f
    private const val LAST = 0x24F
    private const val SHEET = 1024

    /** One letter: its place in the picture in texels, where it sits from the pen in window pixels, and how far it moves the pen. */
    private class Letter(val u: Int, val v: Int, val width: Int, val height: Int, val left: Int, val top: Int, val advance: Float)

    /** Letters drawn at the size they have on screen, so they stay sharp. */
    private class Sheet(font: Font, val scale: Int) {
        val letters = arrayOfNulls<Letter>(LAST + 1)
        val texture: Int

        init {
            val image = BufferedImage(SHEET, SHEET, BufferedImage.TYPE_INT_ARGB)
            val pen = image.createGraphics()
            pen.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
            pen.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON)
            val sized = font.deriveFont(SIZE * scale)
            pen.font = sized
            val context = FontRenderContext(null, RenderingHints.VALUE_TEXT_ANTIALIAS_ON, RenderingHints.VALUE_FRACTIONALMETRICS_ON)
            var x = 1
            var y = 1
            var row = 0
            for (code in 32..LAST) {
                val char = code.toChar()
                if (Character.isISOControl(char) || !sized.canDisplay(char)) continue
                val vector = sized.createGlyphVector(context, charArrayOf(char))
                val advance = vector.getGlyphMetrics(0).advanceX / scale
                val bounds = vector.getPixelBounds(context, 0f, 0f)
                if (x + bounds.width + 3 > SHEET) {
                    x = 1
                    y += row + 2
                    row = 0
                }
                if (y + bounds.height + 3 > SHEET) break
                // A pixel around each, for smooth edges when it is drawn at another size
                if (!bounds.isEmpty) {
                    val at = Point2D.Float((x + 1 - bounds.x).toFloat(), (y + 1 - bounds.y).toFloat())
                    pen.drawGlyphVector(vector, at.x, at.y)
                }
                letters[code] = Letter(x, y, if (bounds.isEmpty) 0 else bounds.width + 2, bounds.height + 2, bounds.x - 1, bounds.y - 1, advance)
                x += bounds.width + 4
                row = maxOf(row, bounds.height + 2)
            }
            pen.dispose()

            val pixels = BufferUtils.createByteBuffer(SHEET * SHEET * 4)
            // White throughout, so nothing dark bleeds into the edges
            for (argb in image.getRGB(0, 0, SHEET, SHEET, null, 0, SHEET)) pixels.put(-1).put(-1).put(-1).put((argb ushr 24).toByte())
            pixels.flip()
            val bound = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D)
            texture = GlStateManager.genTextures()
            GlStateManager.bindTexture(texture)
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR)
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR)
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE)
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE)
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 0)
            GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0)
            GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0)
            GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0)
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4)
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, SHEET, SHEET, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels)
            GlStateManager.bindTexture(bound)
        }
    }

    private fun read(name: String): Font? = try {
        Letters::class.java.getResourceAsStream("/assets/jacesbetterpolyplus/font/$name.ttf")!!.use { Font.createFont(Font.TRUETYPE_FONT, it) }
    } catch (error: Exception) {
        BetterPolyPlus.LOGGER.error("Couldn't load the font, keeping the game's", error)
        null
    }

    private val menuFont by lazy { read("poppins-medium") }

    // Heavier, for text over the world
    private val gameFont by lazy { read("poppins-semibold") }

    private val sheets = HashMap<Int, Sheet?>()
    private var width = 0
    private var height = 0
    private var option = -1
    private var scale = 1

    private fun sheet(): Sheet? {
        val mc = Minecraft.getInstance()
        // Asked for every letter, so the scale is only worked out again when it can have changed
        if (mc.width != width || mc.height != height || mc.options.guiScale != option) {
            width = mc.width
            height = mc.height
            option = mc.options.guiScale
            scale = Paint.scale().coerceAtMost(8)
        }
        val menu = LobbyBar.stylesWidgets()
        return sheets.getOrPut(scale * 2 + if (menu) 1 else 0) { (if (menu) menuFont else gameFont)?.let { Sheet(it, scale) } }
    }

    /** Whether the text being drawn right now uses these letters. */
    @JvmField
    var drawing = false

    @JvmStatic
    fun replaces(renderer: TextRenderer): Boolean {
        val mc = Minecraft.getInstance()
        return renderer === mc.textRenderer && !renderer.unicode && (BetterPolyPlusConfig.fontEverywhere || LobbyBar.stylesWidgets())
    }

    private fun letter(char: Char): Letter? = if (char.code <= LAST) sheet()?.letters?.get(char.code) else null

    /** How far [char] moves the pen, or a negative number when the font doesn't have it. */
    @JvmStatic
    fun advance(char: Char): Float = letter(char)?.advance ?: -1f

    /** Vanilla moves shadows and the second copy of bold letters by a whole GUI pixel, which smears letters this fine. */
    @JvmStatic
    fun offset(): Float = ((scale + 2) / 3).toFloat() / scale

    @JvmStatic
    fun draw(char: Char, penX: Float, penY: Float, italic: Boolean): Float {
        val sheet = sheet() ?: return -1f
        val letter = letter(char) ?: return -1f
        if (letter.width == 0) return letter.advance
        val size = sheet.scale.toFloat()
        // On whole window pixels, or the letters blur
        val x = ((penX * size).roundToInt() + letter.left) / size
        val y = (((penY + BASELINE) * size).roundToInt() + letter.top) / size
        val w = letter.width / size
        val h = letter.height / size
        val lean = if (italic) 1f else 0f
        val u0 = letter.u / SHEET.toFloat()
        val v0 = letter.v / SHEET.toFloat()
        val u1 = (letter.u + letter.width) / SHEET.toFloat()
        val v1 = (letter.v + letter.height) / SHEET.toFloat()
        GlStateManager.bindTexture(sheet.texture)
        GL11.glBegin(GL11.GL_TRIANGLE_STRIP)
        GL11.glTexCoord2f(u0, v0)
        GL11.glVertex3f(x + lean, y, 0f)
        GL11.glTexCoord2f(u0, v1)
        GL11.glVertex3f(x - lean, y + h, 0f)
        GL11.glTexCoord2f(u1, v0)
        GL11.glVertex3f(x + w + lean, y, 0f)
        GL11.glTexCoord2f(u1, v1)
        GL11.glVertex3f(x + w - lean, y + h, 0f)
        GL11.glEnd()
        return letter.advance
    }

    private inline fun walk(renderer: TextRenderer, text: String, step: (Int, Float) -> Boolean) {
        var bold = false
        var i = 0
        while (i < text.length) {
            val char = text[i]
            if (char == '§' && i + 1 < text.length) {
                when (text[i + 1]) {
                    'l', 'L' -> bold = true
                    'r', 'R', in '0'..'9', in 'a'..'f', in 'A'..'F' -> bold = false
                }
                if (!step(i, 0f) || !step(i + 1, 0f)) return
                i += 2
                continue
            }
            val own = advance(char)
            val width = if (own >= 0f) own else renderer.getWidth(char).coerceAtLeast(0).toFloat()
            if (!step(i, if (bold && width > 0f) width + (if (own >= 0f) offset() else 1f) else width)) return
            i++
        }
    }

    @JvmStatic
    fun width(renderer: TextRenderer, text: String): Int {
        var total = 0f
        walk(renderer, text) { _, width ->
            total += width
            true
        }
        // Rounding errors must not add a pixel
        return ceil(total - 0.01f).toInt()
    }

    /** As much of the start of [text], or of its end, as fits in [width]. */
    @JvmStatic
    fun trim(renderer: TextRenderer, text: String, width: Int, fromEnd: Boolean): String {
        val widths = FloatArray(text.length)
        walk(renderer, text) { i, letter ->
            widths[i] = letter
            true
        }
        var total = 0f
        if (!fromEnd) {
            for (i in text.indices) {
                total += widths[i]
                if (total > width + 0.01f) return text.substring(0, i)
            }
            return text
        }
        for (i in text.indices.reversed()) {
            total += widths[i]
            if (total > width + 0.01f) return text.substring(i + 1)
        }
        return text
    }

    /** Where to break [text] so its first line fits in [width], the same way the game does. */
    @JvmStatic
    fun breakAt(renderer: TextRenderer, text: String, width: Int): Int {
        var total = 0f
        var space = -1
        var end = text.length
        walk(renderer, text) { i, letter ->
            val char = text[i]
            if (char == '\n') {
                end = i
                space = -1
                return@walk false
            }
            if (char == ' ') space = i
            total += letter
            if (floor(total) > width) {
                end = if (space in 0 until i) space else i.coerceAtLeast(1)
                return@walk false
            }
            true
        }
        return end
    }

    /** Text without blending has no transparency, whatever its colour says. */
    @JvmStatic
    fun startBlending(): Boolean {
        val blending = GL11.glIsEnabled(GL11.GL_BLEND)
        if (!blending) {
            GlStateManager.enableBlend()
            GlStateManager.blendFuncSeparate(770, 771, 1, 0)
        }
        return blending
    }
}
