package dev.jace.betterpolyplus

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.events.ContainerEventHandler
import net.minecraft.client.gui.layouts.LayoutElement
import net.minecraft.network.chat.FontDescription
import net.minecraft.network.chat.Style
import net.minecraft.resources.Identifier
import org.polyfrost.polyplus.client.gui.MenuScale
import org.polyfrost.polyplus.client.gui.lobbyshell.LobbyLayout
import org.polyfrost.polyplus.client.gui.usableScale
import kotlin.math.roundToInt

/**
 * Draws vanilla's widgets the way PolyPlus draws its own.
 *
 * Shapes are white nine-slice sprites, tinted here and drawn at one texel per window pixel so they stay smooth at any GUI scale.
 */
object LobbyWidgets {
    /** Room between the panel's sides and the menu in it, in GUI pixels. */
    const val PADDING = 6

    // One per GUI scale, each rasterised at that size so its letters stay sharp
    private val fonts = List<FontDescription>(8) { FontDescription.Resource(id("menu_${it + 1}")) }

    // Heavier, for text over the world
    private val gameFonts = List<FontDescription>(8) { FontDescription.Resource(id("game_${it + 1}")) }

    const val WHITE = 0xFFFFFFFF.toInt()
    private val RADII = intArrayOf(2, 3, 4, 5, 6, 8, 10, 12, 16, 20, 24, 32, 40)
    private val CHECKS = intArrayOf(6, 8, 12, 16, 20, 24, 32, 40, 48)
    private val fills = RADII.associateWith { id("fill_$it") }
    private val lines = RADII.associateWith { id("line_$it") }
    private val checks = CHECKS.associateWith { id("check_$it") }

    // Follow the OneConfig theme once the bar has been drawn
    // State, so OneConfig HUDs redraw when the theme changes
    var panel by mutableIntStateOf(0xF011171C.toInt())
    var border by mutableIntStateOf(0x1AFFFFFF)
    var component by mutableIntStateOf(0xFF1A2129.toInt())
    var accent by mutableIntStateOf(0xFF2B4BFF.toInt())
    var text by mutableIntStateOf(0xFFD5DBFF.toInt())

    private val icons = HashMap<String, List<Identifier>>()
    private var sliderX = 0

    private fun id(path: String): Identifier = Identifier.fromNamespaceAndPath("jacesbetterpolyplus", path)

    @JvmStatic
    fun font(): FontDescription = (if (LobbyBar.stylesWidgets()) fonts else gameFonts)[Minecraft.getInstance().window.guiScale.coerceIn(1, fonts.size) - 1]

    private fun replacesFont(style: Style) =
        style.font == FontDescription.DEFAULT && (BetterPolyPlusConfig.fontEverywhere || LobbyBar.stylesWidgets())

    /**
     * True while the game prepares its own interface text. PolyCompose, which draws OneConfig's HUDs, prepares
     * text too, but only takes letters whose shadow is exactly one GUI pixel away.
     */
    @JvmStatic
    var preparingGuiText = false

    /** Vanilla moves shadows and the second copy of bold letters by a whole GUI pixel, which smears letters this fine. */
    @JvmStatic
    fun shadowOffset(style: Style, offset: Float): Float = if (preparingGuiText) boldOffset(style, offset) else offset

    @JvmStatic
    fun boldOffset(style: Style, offset: Float): Float {
        if (!replacesFont(style)) return offset
        val scale = Minecraft.getInstance().window.guiScale.coerceAtLeast(1)
        return ((scale + 2) / 3).toFloat() / scale
    }

    /** Vanilla's dark gray and dark blue get lost on a dark background. */
    @JvmStatic
    fun readable(color: Int): Int {
        if (!BetterPolyPlusConfig.fontEverywhere) return color
        val lifted = when (color and 0xFFFFFF) {
            0x555555 -> 0x8E939C
            0x0000AA -> 0x5B78FF
            else -> return color
        }
        return (color and (0xFF shl 24)) or lifted
    }

    /** Close to black instead of a darker shade of the text, so the edges of the letters stand out. */
    @JvmStatic
    fun shadowColor(style: Style, color: Int): Int =
        if (!preparingGuiText || color ushr 24 == 0 || style.shadowColor != null || !replacesFont(style)) color else faded(0xFF000000.toInt(), 0.8f * (color ushr 24) / 255f)

    /** The theme's own text colour in place of plain white. */
    @JvmStatic
    fun textColor(color: Int): Int = if (color and 0xFFFFFF == 0xFFFFFF) (color and (0xFF shl 24)) or (text and 0xFFFFFF) else color

    /** The card behind one row of a list. Rows made of wide buttons already are cards, and rows without any widget are headings. */
    @JvmStatic
    fun row(graphics: GuiGraphicsExtractor, entry: LayoutElement) = row(graphics, entry, entry.x, entry.y, entry.width, entry.height)

    @JvmStatic
    fun row(graphics: GuiGraphicsExtractor, entry: Any, x: Int, y: Int, width: Int, height: Int) {
        if (entry is ContainerEventHandler) {
            val widgets = entry.children().filterIsInstance<AbstractWidget>()
            if (widgets.isEmpty() || widgets.any { it.width * 5 >= width * 2 }) return
            // Their labels start right at the row's edge
            card(graphics, x - 4, y, width + 8, height)
            return
        }
        card(graphics, x, y, width, height)
    }

    @JvmStatic
    fun card(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int, height: Int) =
        box(graphics, x.toFloat(), y + 1f, width.toFloat(), height - 2f, 4f, faded(component, 0.7f), border)

    /** The rounded panel behind a whole menu, [width] by [height] GUI pixels. */
    @JvmStatic
    fun panel(graphics: GuiGraphicsExtractor, width: Int, height: Int, padding: Int) {
        val window = Minecraft.getInstance().window
        val scale = usableScale(MenuScale.scale(minOf(window.width / LobbyLayout.DESIGN_WIDTH, window.height / LobbyLayout.DESIGN_HEIGHT)))
        val radius = LobbyLayout.PanelRadius.value * scale / window.guiScale
        box(graphics, -padding.toFloat(), 0f, width + padding * 2f, height.toFloat(), radius, panel, border)
    }

    @JvmStatic
    fun selection(graphics: GuiGraphicsExtractor, left: Int, top: Int, right: Int, bottom: Int) =
        box(graphics, left.toFloat(), top + 1f, (right - left).toFloat(), bottom - top - 2f, 4f, faded(accent, 0.22f), faded(accent, 0.8f))

    /** Draws the lobby's version of a vanilla widget [sprite], or returns false when it has none. */
    @JvmStatic
    fun sprite(graphics: GuiGraphicsExtractor, sprite: Identifier, x: Int, y: Int, width: Int, height: Int, tint: Int): Boolean {
        if (sprite.namespace != "minecraft" || !sprite.path.startsWith("widget/") || !(LobbyBar.stylesWidgets() || inGame())) return false
        val alpha = (tint ushr 24) / 255f
        val left = x.toFloat()
        val top = y.toFloat()
        val w = width.toFloat()
        val h = height.toFloat()
        fun surface(fill: Int, line: Int, radius: Float = 4f) = box(graphics, left, top, w, h, radius, faded(fill, alpha), faded(line, alpha))
        when (sprite.path.removePrefix("widget/")) {
            "button", "realms_button" -> surface(component, border)
            "button_highlighted", "realms_button_highlighted" -> surface(lighter(component), faded(text, 0.45f))
            "button_disabled", "realms_button_disabled" -> surface(faded(component, 0.45f), faded(border, 0.5f))
            "text_field" -> surface(faded(component, 0.8f), border)
            "text_field_highlighted" -> surface(faded(component, 0.8f), accent)
            "slider", "slider_highlighted" -> {
                sliderX = x
                surface(component, if (sprite.path.endsWith("highlighted")) faded(text, 0.45f) else border)
            }
            "slider_handle", "slider_handle_highlighted" -> {
                val middle = left + w / 2f
                if (sliderX <= x) box(graphics, sliderX.toFloat(), top, middle + 2f - sliderX, h, 4f, faded(accent, alpha * 0.6f), 0)
                // Slim, as the label is drawn over it
                box(graphics, middle + 0.5f, top + 4f, 1f, h - 8f, 1f, faded(WHITE, alpha), 0)
            }
            "checkbox" -> surface(component, border, 3f)
            "checkbox_highlighted" -> surface(lighter(component), faded(text, 0.45f), 3f)
            "checkbox_selected", "checkbox_selected_highlighted" -> {
                surface(accent, if (sprite.path.endsWith("highlighted")) faded(WHITE, 0.7f) else 0, 3f)
                check(graphics, left, top, w, h, faded(WHITE, alpha))
            }
            "scroller" -> box(graphics, left + 1.5f, top + 1f, w - 3f, h - 2f, 1.5f, faded(text, 0.4f * alpha), 0)
            "scroller_background" -> Unit
            "tab", "tab_highlighted" -> if (sprite.path.endsWith("highlighted")) surface(faded(text, 0.08f), 0)
            "tab_selected", "tab_selected_highlighted" -> box(graphics, left + w / 2f - 12f, top + h - 2f, 24f, 1.5f, 1f, faded(accent, alpha), 0)
            else -> return false
        }
        return true
    }

    /** Leaves out the tint and lines vanilla puts behind and around lists, as the rows are cards here. */
    @JvmStatic
    fun hidesTexture(texture: Identifier): Boolean {
        if (texture.namespace != "minecraft" || !LobbyBar.stylesWidgets()) return false
        return when (texture.path.removePrefix("textures/gui/").removePrefix("inworld_")) {
            "menu_list_background.png", "header_separator.png", "footer_separator.png" -> true
            else -> false
        }
    }

    internal fun box(graphics: GuiGraphicsExtractor, x: Float, y: Float, width: Float, height: Float, radius: Float, fill: Int, line: Int) =
        inPixels(graphics) { gui ->
            val left = (x * gui).roundToInt()
            val top = (y * gui).roundToInt()
            val w = ((x + width) * gui).roundToInt() - left
            val h = ((y + height) * gui).roundToInt() - top
            val limit = minOf(w, h) / 2
            if (limit < 1) return@inPixels
            val wanted = (radius * gui).coerceAtMost(limit.toFloat())
            val r = RADII.last { it <= wanted || it == RADII.first() }
            if (fill ushr 24 != 0) graphics.blitSprite(Game.SPRITES, fills.getValue(r), left, top, w, h, fill)
            if (line ushr 24 != 0) graphics.blitSprite(Game.SPRITES, lines.getValue(r), left, top, w, h, line)
        }

    private fun check(graphics: GuiGraphicsExtractor, x: Float, y: Float, width: Float, height: Float, color: Int) = inPixels(graphics) { gui ->
        val wanted = minOf(width, height) * gui * 0.65f
        val size = CHECKS.last { it <= wanted || it == CHECKS.first() }
        val left = ((x + width / 2f) * gui - size / 2f).roundToInt()
        val top = ((y + height / 2f) * gui - size / 2f).roundToInt()
        graphics.blitSprite(Game.SPRITES, checks.getValue(size), left, top, size, size, color)
    }

    // Buttons in inventories, on the death screen and so on
    private fun inGame() = BetterPolyPlusConfig.styleInventories && Minecraft.getInstance().level != null

    /** A 9 by 9 HUD icon. */
    internal fun icon(graphics: GuiGraphicsExtractor, name: String, x: Int, y: Int, color: Int) = inPixels(graphics) { gui ->
        val size = 9 * gui.roundToInt()
        val sprite = icons.getOrPut(name) { List(6) { id("${name}_${(it + 1) * 9}") } }[gui.roundToInt().coerceIn(1, 6) - 1]
        graphics.blitSprite(Game.SPRITES, sprite, (x * gui).roundToInt(), (y * gui).roundToInt(), size, size, color)
    }

    private inline fun inPixels(graphics: GuiGraphicsExtractor, draw: (Float) -> Unit) {
        val gui = Minecraft.getInstance().window.guiScale.toFloat()
        graphics.pose().pushMatrix()
        graphics.pose().scale(1f / gui, 1f / gui)
        draw(gui)
        graphics.pose().popMatrix()
    }

    internal fun mix(from: Int, to: Int, amount: Float): Int {
        fun channel(shift: Int) = ((from ushr shift and 0xFF) * (1f - amount) + (to ushr shift and 0xFF) * amount).roundToInt() shl shift
        return channel(24) or channel(16) or channel(8) or channel(0)
    }

    internal fun lighter(color: Int, amount: Float = 0.1f): Int {
        fun channel(shift: Int) = (color ushr shift and 0xFF).let { it + ((255 - it) * amount).roundToInt() } shl shift
        return (color and (0xFF shl 24)) or channel(16) or channel(8) or channel(0)
    }

    internal fun faded(color: Int, amount: Float): Int = ((color ushr 24) * amount).roundToInt().coerceIn(0, 255) shl 24 or (color and 0xFFFFFF)
}
