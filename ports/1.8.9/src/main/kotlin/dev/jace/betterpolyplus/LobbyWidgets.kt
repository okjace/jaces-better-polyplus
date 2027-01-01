package dev.jace.betterpolyplus

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import net.minecraft.client.Minecraft
import org.polyfrost.polyplus.client.gui.MenuScale
import org.polyfrost.polyplus.client.gui.lobbyshell.LobbyLayout
import org.polyfrost.polyplus.client.gui.usableScale
import kotlin.math.roundToInt

/** Draws vanilla's widgets the way PolyPlus draws its own. */
object LobbyWidgets {
    /** Room between the panel's sides and the menu in it, in GUI pixels. */
    const val PADDING = 6
    const val WHITE = 0xFFFFFFFF.toInt()

    // Follow the OneConfig theme once the bar has been drawn
    // State, so OneConfig HUDs redraw when the theme changes
    var panel by mutableIntStateOf(0xF011171C.toInt())
    var border by mutableIntStateOf(0x1AFFFFFF)
    var component by mutableIntStateOf(0xFF1A2129.toInt())
    var accent by mutableIntStateOf(0xFF2B4BFF.toInt())
    var text by mutableIntStateOf(0xFFD5DBFF.toInt())

    private var sliderX = 0f
    private var slider = false

    /** Vanilla's dark gray and dark blue get lost on a dark background. */
    @JvmStatic
    fun readable(color: Int): Int {
        val lifted = when (color and 0xFFFFFF) {
            0x555555 -> 0x8E939C
            0x0000AA -> 0x5B78FF
            else -> return color
        }
        return (color and (0xFF shl 24)) or lifted
    }

    /** The theme's own text colours in place of the game's white, light grey and yellow. */
    @JvmStatic
    fun textColor(color: Int): Int = when (color and 0xFFFFFF) {
        0xFFFFFF, 0xE0E0E0 -> (color and (0xFF shl 24)) or (text and 0xFFFFFF)
        0xFFFFA0 -> (color and (0xFF shl 24)) or 0xFFFFFF
        else -> color
    }

    /** The card behind one row of a list. */
    @JvmStatic
    fun card(x: Int, y: Int, width: Int, height: Int) =
        Paint.box(x.toFloat(), y + 1f, width.toFloat(), height - 2f, 4f, faded(component, 0.7f), border)

    /** The rounded panel behind a whole menu, [width] by [height] GUI pixels. */
    @JvmStatic
    fun panel(width: Int, height: Int, padding: Int) {
        val mc = Minecraft.getInstance()
        val scale = usableScale(MenuScale.scale(minOf(mc.width / LobbyLayout.DESIGN_WIDTH, mc.height / LobbyLayout.DESIGN_HEIGHT)))
        Paint.box(-padding.toFloat(), 0f, width + padding * 2f, height.toFloat(), LobbyLayout.PanelRadius.value * scale / Paint.scale(), panel, border)
    }

    @JvmStatic
    fun selection(x: Int, y: Int, width: Int, height: Int) =
        Paint.box(x.toFloat(), y + 1f, width.toFloat(), height - 2f, 4f, faded(accent, 0.22f), faded(accent, 0.8f))

    @JvmStatic
    fun scrollbar(x: Int, y: Int, height: Int) = Paint.box(x + 1.5f, y + 1f, 3f, height - 2f, 1.5f, faded(text, 0.4f), 0)

    @JvmStatic
    fun textField(x: Int, y: Int, width: Int, height: Int, focused: Boolean) =
        Paint.box(x.toFloat(), y.toFloat(), width.toFloat(), height.toFloat(), 4f, faded(component, 0.8f), if (focused) accent else border)

    /** Whether buttons and text boxes look like the lobby's, also those in inventories, on the death screen and so on. */
    @JvmStatic
    fun styled(): Boolean = LobbyBar.stylesWidgets() || (BetterPolyPlusConfig.styleInventories && Minecraft.getInstance().world != null)

    /** Called before a button is drawn. Sliders use the picture of a button that is switched off, which this tells apart. */
    @JvmStatic
    fun startButton(active: Boolean) {
        slider = active
    }

    /**
     * Draws the lobby's version of a piece of the game's button picture, starting [u] pixels into it. Buttons are drawn as
     * a left and a right half.
     */
    fun button(x: Float, y: Float, u: Int, row: Int, width: Int, height: Int, z: Float, alpha: Float): Boolean {
        val w = width.toFloat()
        val h = height.toFloat()
        if (width <= 4 && row == 1) {
            // Half of a slider's handle
            if (u == 0) {
                val middle = x + 4f
                if (sliderX <= x) Paint.box(sliderX, y, middle + 2f - sliderX, h, 4f, faded(accent, alpha * 0.6f), 0, z)
                // Slim, as the label is drawn over it
                Paint.box(middle - 0.5f, y + 4f, 1f, h - 8f, 1f, faded(WHITE, alpha), 0, z)
            }
            return true
        }
        val (fill, line) = when (row) {
            0 -> if (slider) component to border else faded(component, 0.45f) to faded(border, 0.5f)
            1 -> component to border
            else -> lighter(component) to faded(text, 0.45f)
        }
        val left = u == 0
        val right = u + width == 200
        if (!left && !right) return false
        if (left) sliderX = x
        val start = if (left) x else x - w
        val full = if (left && right) w else w * 2
        Paint.box(start, y, full, h, 4f, faded(fill, alpha), faded(line, alpha), z, x, x + w)
        return true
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
