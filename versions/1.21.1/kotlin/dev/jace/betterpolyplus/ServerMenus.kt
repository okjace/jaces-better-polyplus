package dev.jace.betterpolyplus

import com.mojang.blaze3d.font.GlyphInfo
import com.mojang.blaze3d.font.SheetGlyphInfo
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.vertex.VertexConsumer
import dev.jace.betterpolyplus.LobbyWidgets.accent
import dev.jace.betterpolyplus.LobbyWidgets.component
import dev.jace.betterpolyplus.LobbyWidgets.panel
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.font.glyphs.BakedGlyph
import net.minecraft.client.renderer.RenderType
import net.minecraft.network.chat.FontDescription
import net.minecraft.network.chat.Style
import net.minecraft.resources.Identifier
import net.minecraft.util.FormattedCharSequence
import org.joml.Matrix4f
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import dev.jace.betterpolyplus.BetterPolyPlusConfig as Config

/**
 * Servers draw menus of their own by putting vanilla's buttons, slots and windows into fonts and writing them as a container's title.
 *
 * Those pictures are swapped for grey ones that take the theme's colour when drawn. Every glyph keeps its width, as servers place things by it.
 */
object ServerMenus {
    // How bright the main surface of each picture is, leaving room for lighter edges on top
    private const val SURFACE = 0.72f
    private const val WINDOW = 0.5f

    // Letters may spill this far past the width the server set aside before they get squeezed
    private const val SPILL = 6f

    private const val LARGEST = 256

    private var used = false
    private var checked: Screen? = null
    private var drawn = false

    /** Whether the server paints its own window over this [screen], slots included. */
    fun drawsWindow(screen: Screen): Boolean {
        if (screen !== checked) {
            checked = screen
            drawn = false
            val font = Minecraft.getInstance().font
            screen.title.visualOrderText.accept { _, style, codepoint ->
                drawn = style.font != FontDescription.DEFAULT && (font.getFontSet(style.font).getGlyph(codepoint) as? Picture)?.window == true
                !drawn
            }
        }
        return drawn
    }

    /** Loads the fonts again when the setting they were made with changes. */
    fun settingChanged() {
        if (!used) return
        val mc = Minecraft.getInstance()
        mc.execute { mc.reloadResourcePacks() }
    }

    private fun isWindow(path: String) = path.startsWith("textures/gui/container/")

    private fun isSurface(path: String) =
        path.startsWith("textures/gui/sprites/widget/button") || path == "textures/gui/sprites/container/slot.png"

    private fun texturePath(file: Identifier) = file.path.let { if (it.startsWith("textures/")) it else "textures/$it" }

    /** The picture to use for a font made from [file], cut into [columns] letters per row, which is [image] itself for ordinary fonts. */
    @JvmStatic
    fun restyle(file: Identifier, image: NativeImage, columns: Int): NativeImage {
        val path = texturePath(file)
        if (file.namespace != "minecraft" || !(isWindow(path) || isSurface(path))) return image
        used = true
        if (!Config.styleInventories) return image
        val restyled = if (isWindow(path)) window(path) else surface(path, columns)
        if (restyled == null) return image
        image.close()
        return restyled
    }

    // Before 26.2 Minecraft doesn't keep the name of a font's picture, so it is kept here
    private val files = java.util.Collections.synchronizedMap(java.util.WeakHashMap<NativeImage, Identifier>())

    @JvmStatic
    fun remember(file: Identifier, image: NativeImage): NativeImage = image.also { files[it] = file }

    @JvmStatic
    fun fileOf(image: NativeImage): Identifier = files[image] ?: Identifier.withDefaultNamespace("unknown")

    private fun surface(path: String, columns: Int): NativeImage {
        val slot = path.endsWith("slot.png")
        val size = if (slot) 18 else 200
        // The game leaves out letters wider than this
        val detail = CorePack.detail().coerceAtMost(LARGEST * columns / size).coerceAtLeast(1)
        val width = size * detail
        val height = (if (slot) 18 else 20) * detail
        val fill = if (path.endsWith("_disabled.png")) 0.5f else SURFACE
        val image = NativeImage(width, height, false)
        CorePack.draw(width, height, detail, grey(fill, 1f), grey(fill * 1.35f, 1f), image::setPixel)
        return image
    }

    private fun window(path: String): NativeImage? {
        val image = GameStyle.readVanilla(Identifier.withDefaultNamespace(path)) ?: return null
        for (y in 0 until image.height) for (x in 0 until image.width) {
            val color = image.getPixel(x, y)
            if (color ushr 24 == 0) continue
            val level = when (color and 0xFFFFFF) {
                0x8B8B8B -> 0.68f
                0xC6C6C6, 0xFFFFFF, 0x555555, 0x373737, 0 -> WINDOW
                else -> continue
            }
            image.setPixel(x, y, grey(level, (color ushr 24) / 255f))
        }
        return image
    }

    private fun grey(level: Float, alpha: Float): Int {
        val value = (level * 255f).roundToInt()
        return ((alpha * 255f).roundToInt() shl 24) or (value shl 16) or (value shl 8) or value
    }

    /** Wraps the [glyph] of a font made from [file] when it is part of a menu or a copy of vanilla's letters. */
    @JvmStatic
    fun wrap(glyph: BakedGlyph, file: Identifier, ascent: Int): BakedGlyph {
        val path = texturePath(file)
        return when {
            file.namespace == "minecraft" && Config.styleInventories && isWindow(path) -> Picture(glyph, true) { panel }
            file.namespace == "minecraft" && Config.styleInventories && isSurface(path) -> Picture(glyph, false) { if (path.endsWith("_highlighted.png")) accent else component }
            // Vanilla's own letters sit 7 pixels above the baseline
            path.endsWith("/font/ascii.png") -> Letter(glyph, 7f - ascent)
            else -> glyph
        }
    }

    /** Stands in for a glyph, whose own measures it doesn't need as it leaves the drawing to that one. */
    private open class Wrapped(val glyph: BakedGlyph) : BakedGlyph(null, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f) {
        override fun render(italic: Boolean, x: Float, y: Float, pose: Matrix4f, buffer: VertexConsumer, red: Float, green: Float, blue: Float, alpha: Float, light: Int) =
            glyph.render(italic, x, y, pose, buffer, red, green, blue, alpha, light)

        override fun renderEffect(effect: Effect, pose: Matrix4f, buffer: VertexConsumer, light: Int) = glyph.renderEffect(effect, pose, buffer, light)

        override fun renderType(mode: Font.DisplayMode): RenderType = glyph.renderType(mode)
    }

    private class Picture(glyph: BakedGlyph, val window: Boolean, private val base: () -> Int) : Wrapped(glyph) {
        override fun render(italic: Boolean, x: Float, y: Float, pose: Matrix4f, buffer: VertexConsumer, red: Float, green: Float, blue: Float, alpha: Float, light: Int) {
            val color = brighten(base(), if (window) WINDOW else SURFACE, 0xFF)
            super.render(italic, x, y, pose, buffer, (color shr 16 and 0xFF) / 255f, (color shr 8 and 0xFF) / 255f, (color and 0xFF) / 255f, alpha, light)
        }
    }

    /** The glyph to draw the shadow of [glyph] with, which has the shadow's own colour. */
    @JvmStatic
    fun shadowOf(glyph: BakedGlyph): BakedGlyph = if (glyph is Picture) glyph.glyph else glyph

    private fun brighten(color: Int, level: Float, alpha: Int): Int {
        fun channel(shift: Int) = ((color ushr shift and 0xFF) / level).roundToInt().coerceAtMost(255) shl shift
        return (alpha shl 24) or channel(16) or channel(8) or channel(0)
    }

    private class Letter(glyph: BakedGlyph, val drop: Float) : Wrapped(glyph)

    /** A letter of the menu font standing in for one of the server's. */
    private class Replacement(glyph: BakedGlyph, private val dx: Float, private val dy: Float) : Wrapped(glyph) {
        override fun render(italic: Boolean, x: Float, y: Float, pose: Matrix4f, buffer: VertexConsumer, red: Float, green: Float, blue: Float, alpha: Float, light: Int) =
            super.render(italic, x + dx, y + dy, pose, buffer, red, green, blue, alpha, light)
    }

    private class Width(private val advance: Float) : GlyphInfo {
        override fun getAdvance(): Float = advance

        override fun getAdvance(bold: Boolean): Float = advance

        override fun bake(stitcher: java.util.function.Function<SheetGlyphInfo, BakedGlyph>): BakedGlyph = throw UnsupportedOperationException()
    }

    /** This version keeps a glyph's width apart from its picture. */
    class Found(@JvmField val glyph: BakedGlyph, @JvmField val info: GlyphInfo)

    fun interface Glyphs {
        fun find(codepoint: Int, style: Style): Found
    }

    fun interface GlyphSink {
        fun accept(index: Int, style: Style, glyph: BakedGlyph, info: GlyphInfo): Boolean
    }

    private class Char(val index: Int, val style: Style, val codepoint: Int)

    /** Writes [text] with the menu font wherever a server uses its own copy of vanilla's letters, or returns false if it never does. */
    @JvmStatic
    fun write(text: FormattedCharSequence, glyphs: Glyphs, sink: GlyphSink): Boolean {
        if (!Config.fontEverywhere) return false
        val chars = ArrayList<Char>()
        text.accept { index, style, codepoint -> chars.add(Char(index, style, codepoint)) }
        val found = chars.map { glyphs.find(it.codepoint, it.style) }
        if (found.none { it.glyph is Letter }) return false
        val scale = Minecraft.getInstance().window.guiScale.toFloat()
        fun advance(n: Int) = found[n].info.getAdvance(chars[n].style.isBold)
        var i = 0
        var pen = 0f
        // The sides of the button drawn last
        var left = 0f
        var right = 0f
        var drawing = false
        while (i < chars.size) {
            val glyph = found[i].glyph
            if (glyph !is Letter) {
                if (glyph is Picture) {
                    // The advance has one pixel of spacing
                    left = if (drawing) min(left, pen) else pen
                    right = if (drawing) maxOf(right, pen + advance(i) - 1f) else pen + advance(i) - 1f
                    drawing = true
                }
                sink.accept(chars[i].index, chars[i].style, glyph, found[i].info)
                pen += advance(i)
                i++
                continue
            }
            drawing = false
            // A run goes on through spaces, which come from another part of the same font
            var end = i + 1
            while (end < chars.size && chars[end].style.font == chars[i].style.font && (found[end].glyph is Letter || chars[end].codepoint == ' '.code)) end++
            while (found[end - 1].glyph !is Letter) end--
            val run = (i until end).map { glyphs.find(chars[it].codepoint, chars[it].style.withFont(LobbyWidgets.font())) }
            val room = (i until end).sumOf { advance(it).toDouble() }.toFloat()
            var widths = run.mapIndexed { n, letter -> letter.info.getAdvance(chars[i + n].style.isBold) }
            val squeeze = min(1f, (room + SPILL) / widths.sum())
            if (squeeze < 1f) widths = widths.map { it * squeeze }
            // Labels in the middle of a button stay there, while everything else keeps its left edge
            val centered = abs((pen - left) - (right - pen - room)) <= 1.1f
            val start = if (centered) ((room - widths.sum()) / 2f * scale).roundToInt() / scale else 0f
            for ((n, letter) in run.withIndex()) {
                // The last one makes up the rest, so whatever follows stays in place
                val next = if (n == run.lastIndex) room - widths.dropLast(1).sum() else widths[n]
                sink.accept(chars[i + n].index, chars[i + n].style, Replacement(letter.glyph, start, glyph.drop), Width(next))
            }
            pen += room
            i = end
        }
        return true
    }
}
