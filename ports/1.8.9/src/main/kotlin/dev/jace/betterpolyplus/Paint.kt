package dev.jace.betterpolyplus

import net.minecraft.client.Minecraft
import net.minecraft.client.render.Window
import net.minecraft.client.render.platform.GlStateManager
import net.minecraft.client.render.vertex.DefaultVertexFormat
import net.minecraft.client.render.vertex.Tesselator
import net.minecraft.resource.Identifier
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11
import kotlin.math.roundToInt

/** Draws shapes made of white pictures, tinted and at one texel per window pixel, and leaves the game's drawing settings alone. */
object Paint {
    private val RADII = intArrayOf(2, 3, 4, 5, 6, 8, 10, 12, 16, 20, 24, 32, 40)
    private val fills = RADII.associateWith { id("fill_$it") }
    private val lines = RADII.associateWith { id("line_$it") }
    private val icons = HashMap<String, List<Identifier>>()
    private val color = BufferUtils.createFloatBuffer(16)
    private var depth = 0

    private fun id(name: String) = Identifier("jacesbetterpolyplus", "textures/gui/sprites/$name.png")

    /** The GUI scale. */
    fun scale(): Int = Window(Minecraft.getInstance()).scale.coerceAtLeast(1)

    /** The transparency everything is drawn with at the moment. */
    fun alpha(): Float {
        color.clear()
        GL11.glGetFloat(GL11.GL_CURRENT_COLOR, color)
        return color[3]
    }

    /** Runs [draw] with the settings flat shapes need, then puts the game's own back. */
    fun <T> settings(draw: () -> T): T {
        if (depth > 0) return draw()
        color.clear()
        GL11.glGetFloat(GL11.GL_CURRENT_COLOR, color)
        val r = color[0]
        val g = color[1]
        val b = color[2]
        val a = color[3]
        val texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D)
        val textured = GL11.glIsEnabled(GL11.GL_TEXTURE_2D)
        val blend = GL11.glIsEnabled(GL11.GL_BLEND)
        val cutout = GL11.glIsEnabled(GL11.GL_ALPHA_TEST)
        val lit = GL11.glIsEnabled(GL11.GL_LIGHTING)
        GlStateManager.enableTexture()
        GlStateManager.enableBlend()
        GlStateManager.blendFuncSeparate(770, 771, 1, 0)
        GlStateManager.disableAlphaTest()
        GlStateManager.disableLighting()
        depth++
        try {
            return draw()
        } finally {
            depth--
            if (lit) GlStateManager.enableLighting()
            if (cutout) GlStateManager.enableAlphaTest()
            if (!blend) GlStateManager.disableBlend()
            if (!textured) GlStateManager.disableTexture()
            GlStateManager.bindTexture(texture)
            GlStateManager.color4f(r, g, b, a)
        }
    }

    private fun tint(color: Int) =
        GlStateManager.color4f((color shr 16 and 0xFF) / 255f, (color shr 8 and 0xFF) / 255f, (color and 0xFF) / 255f, (color ushr 24) / 255f)

    /**
     * A rounded box. [from] and [until] limit how much of it is drawn, sideways, for boxes the game draws in pieces.
     */
    fun box(x: Float, y: Float, width: Float, height: Float, radius: Float, fill: Int, line: Int, z: Float = 0f, from: Float = x, until: Float = x + width) {
        val gui = scale().toFloat()
        val left = (x * gui).roundToInt()
        val top = (y * gui).roundToInt()
        val right = ((x + width) * gui).roundToInt()
        val bottom = ((y + height) * gui).roundToInt()
        val limit = minOf(right - left, bottom - top) / 2
        if (limit < 1) return
        val wanted = (radius * gui).coerceAtMost(limit.toFloat())
        val r = RADII.last { it <= wanted || it == RADII.first() }.coerceAtMost(limit)
        val size = RADII.last { it <= wanted || it == RADII.first() }
        settings {
            if (fill ushr 24 != 0) slices(fills.getValue(size), size, left, top, right, bottom, r, fill, z, gui, from * gui, until * gui)
            if (line ushr 24 != 0) slices(lines.getValue(size), size, left, top, right, bottom, r, line, z, gui, from * gui, until * gui)
        }
    }

    private fun slices(picture: Identifier, size: Int, left: Int, top: Int, right: Int, bottom: Int, corner: Int, color: Int, z: Float, gui: Float, from: Float, until: Float) {
        Minecraft.getInstance().textureManager.bind(picture)
        tint(color)
        val whole = size * 2 + 2f
        val xs = floatArrayOf(left.toFloat(), (left + corner).toFloat(), (right - corner).toFloat(), right.toFloat())
        val ys = floatArrayOf(top.toFloat(), (top + corner).toFloat(), (bottom - corner).toFloat(), bottom.toFloat())
        val cuts = floatArrayOf(0f, size / whole, (size + 2) / whole, 1f)
        val tesselator = Tesselator.getInstance()
        val buffer = tesselator.buffer
        buffer.begin(7, DefaultVertexFormat.POSITION_TEX)
        for (row in 0..2) for (column in 0..2) {
            var x0 = xs[column]
            var x1 = xs[column + 1]
            var u0 = cuts[column]
            var u1 = cuts[column + 1]
            if (x1 <= x0 || x1 <= from || x0 >= until || ys[row + 1] <= ys[row]) continue
            val step = (u1 - u0) / (x1 - x0)
            if (x0 < from) {
                u0 += (from - x0) * step
                x0 = from
            }
            if (x1 > until) {
                u1 -= (x1 - until) * step
                x1 = until
            }
            quad(x0 / gui, ys[row] / gui, x1 / gui, ys[row + 1] / gui, z, u0, cuts[row], u1, cuts[row + 1])
        }
        tesselator.end()
    }

    private fun quad(left: Float, top: Float, right: Float, bottom: Float, z: Float, u0: Float, v0: Float, u1: Float, v1: Float) {
        val buffer = Tesselator.getInstance().buffer
        val depth = z.toDouble()
        buffer.vertex(left.toDouble(), bottom.toDouble(), depth).texture(u0.toDouble(), v1.toDouble()).nextVertex()
        buffer.vertex(right.toDouble(), bottom.toDouble(), depth).texture(u1.toDouble(), v1.toDouble()).nextVertex()
        buffer.vertex(right.toDouble(), top.toDouble(), depth).texture(u1.toDouble(), v0.toDouble()).nextVertex()
        buffer.vertex(left.toDouble(), top.toDouble(), depth).texture(u0.toDouble(), v0.toDouble()).nextVertex()
    }

    /** A 9 by 9 HUD icon. */
    fun icon(name: String, x: Float, y: Float, color: Int, z: Float) {
        val gui = scale()
        val picture = icons.getOrPut(name) { List(6) { id("${name}_${(it + 1) * 9}") } }[gui.coerceIn(1, 6) - 1]
        settings {
            Minecraft.getInstance().textureManager.bind(picture)
            tint(color)
            val left = (x * gui).roundToInt() / gui.toFloat()
            val top = (y * gui).roundToInt() / gui.toFloat()
            val tesselator = Tesselator.getInstance()
            tesselator.buffer.begin(7, DefaultVertexFormat.POSITION_TEX)
            quad(left, top, left + 9f, top + 9f, z, 0f, 0f, 1f, 1f)
            tesselator.end()
        }
    }

    /** Part of a texture that is already loaded, over everything behind it. */
    fun texture(texture: Int, left: Float, top: Float, right: Float, bottom: Float, u0: Float, v0: Float, u1: Float, v1: Float) = settings {
        GlStateManager.disableBlend()
        GlStateManager.bindTexture(texture)
        GlStateManager.color4f(1f, 1f, 1f, 1f)
        val tesselator = Tesselator.getInstance()
        tesselator.buffer.begin(7, DefaultVertexFormat.POSITION_TEX)
        quad(left, top, right, bottom, 0f, u0, v0, u1, v1)
        tesselator.end()
        GlStateManager.enableBlend()
    }

    /** Plain rectangles of one colour each. */
    fun fills(z: Float, draw: ((Float, Float, Float, Float, Int) -> Unit) -> Unit) = settings {
        GlStateManager.disableTexture()
        val tesselator = Tesselator.getInstance()
        val buffer = tesselator.buffer
        buffer.begin(7, DefaultVertexFormat.POSITION_COLOR)
        val depth = z.toDouble()
        draw { left, top, right, bottom, color ->
            val r = color shr 16 and 0xFF
            val g = color shr 8 and 0xFF
            val b = color and 0xFF
            val a = color ushr 24
            buffer.vertex(left.toDouble(), bottom.toDouble(), depth).color(r, g, b, a).nextVertex()
            buffer.vertex(right.toDouble(), bottom.toDouble(), depth).color(r, g, b, a).nextVertex()
            buffer.vertex(right.toDouble(), top.toDouble(), depth).color(r, g, b, a).nextVertex()
            buffer.vertex(left.toDouble(), top.toDouble(), depth).color(r, g, b, a).nextVertex()
        }
        tesselator.end()
        GlStateManager.enableTexture()
    }

    fun fill(left: Int, top: Int, right: Int, bottom: Int, color: Int) =
        fills(0f) { it(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat(), color) }
}
