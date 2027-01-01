package dev.jace.betterpolyplus

import dev.jace.betterpolyplus.LobbyWidgets.accent
import dev.jace.betterpolyplus.LobbyWidgets.border
import dev.jace.betterpolyplus.LobbyWidgets.component
import dev.jace.betterpolyplus.LobbyWidgets.faded
import dev.jace.betterpolyplus.LobbyWidgets.panel
import dev.jace.betterpolyplus.LobbyWidgets.text
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screen.game.inventory.InventoryMenuScreen
import net.minecraft.resource.Identifier
import org.lwjgl.opengl.GL11
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.background
import org.polyfrost.compose.composables.border
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import kotlin.math.min
import dev.jace.betterpolyplus.BetterPolyPlusConfig as Config

/**
 * The Polyfrost look for everything outside of menus: the HUD, inventories, tooltips and toasts.
 *
 * This version of the game cuts all of them out of a few large pictures, so what is drawn is told by the place it was cut from.
 */
object GameStyle {
    private const val HEART = 0xFFFF5468.toInt()
    private const val FOOD = 0xFFE9A65B.toInt()
    private const val ARMOR = 0xFFC9D2F0.toInt()
    private const val AIR = 0xFF6CC4FF.toInt()

    // Vanilla's window palette, which makes up the parts of a container's texture that the panel and slots replace
    private const val WINDOW = 0xC6C6C6
    private const val SLOT = 0x8B8B8B
    private val bevels = setOf(WINDOW, 0xFFFFFF, 0x555555, 0x373737)

    private class Run(val x: Int, val y: Int, val width: Int, var height: Int, val color: Int)
    private data class Region(val texture: Identifier, val u: Int, val v: Int, val width: Int, val height: Int, val slots: Int)

    private val textures = HashMap<Identifier, BufferedImage?>()
    private val markings = HashMap<Region, List<Run>>()
    private var panelDrawn = false
    private var menuPanelDrawn = false

    private var bound: Identifier? = null
    private var boundId = 0

    /** Called before a screen is drawn. */
    @JvmStatic
    fun startScreen() {
        panelDrawn = false
        menuPanelDrawn = false
    }

    /** True the first time it's asked while a screen is drawn. */
    @JvmStatic
    fun takeMenuPanel(): Boolean = !menuPanelDrawn.also { menuPanelDrawn = true }

    /** Called when the game picks the picture it draws from next. */
    @JvmStatic
    fun picked(texture: Identifier, id: Int) {
        // This mod's own drawing puts the game's picture back afterwards
        if (texture.namespace == "jacesbetterpolyplus") return
        // Only the ones that have another look here, as this is asked for every single thing drawn
        bound = texture.takeIf { it.namespace == "minecraft" && it.path.startsWith("textures/gui/") }
        boundId = id
    }

    /** Draws the Polyfrost version of a piece of the current picture, or returns false when it has none. */
    @JvmStatic
    fun draw(x: Float, y: Float, u: Int, v: Int, width: Int, height: Int, z: Float): Boolean {
        val texture = bound ?: return false
        if (GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D) != boundId) return false
        return when (val path = texture.path.removePrefix("textures/gui/")) {
            "widgets.png" -> when {
                v < 46 -> Config.styleHud && hotbar(x, y, u, v, width, z)
                v < 106 && (v - 46) % 20 == 0 && height <= 20 -> LobbyWidgets.styled() && LobbyWidgets.button(x, y, u, (v - 46) / 20, width, height, z, Paint.alpha())
                else -> false
            }
            "icons.png" -> Config.styleHud && icons(x, y, u, v, width, height, z)
            "achievement/achievement_background.png" -> achievement(x, y, u, v, width, height, z)
            else -> path.startsWith("container/") && Config.styleInventories && container(texture, path, x, y, u, v, width, height, z)
        }
    }

    // ---- HUD

    private fun hotbar(x: Float, y: Float, u: Int, v: Int, width: Int, z: Float): Boolean {
        val alpha = Paint.alpha()
        if (v < 22) {
            // Other mods cut single slots out of it
            for (center in 11..171 step 20) if (center in u until u + width) slot(x + center - u, y - v + 11f, z, alpha)
            return true
        }
        if (u != 0 || width != 24) return false
        Paint.box(x + 2.5f, y + 2.5f - (v - 22), 19f, 19f, 4f, faded(accent, 0.35f * alpha), faded(accent, alpha), z)
        return true
    }

    /** A hotbar slot that looks like one of the menus' buttons. */
    private fun slot(x: Float, y: Float, z: Float, alpha: Float) =
        Paint.box(x - 9.5f, y - 9.5f, 19f, 19f, 4f, faded(component, 0.88f * alpha), faded(border, alpha), z)

    private fun icons(x: Float, y: Float, u: Int, v: Int, width: Int, height: Int, z: Float): Boolean {
        val alpha = Paint.alpha()
        if (v in 64..93 && u == 0 && height == 5) {
            val color = bar(v)
            if (color == 0) return false
            Paint.box(x, y + 0.5f, width.toFloat(), height - 1f, 2f, faded(color, alpha), 0, z)
            return true
        }
        if (width != 9 || height != 9 || u < 16 || (u - 16) % 9 != 0) return false
        val pictures = icon((u - 16) / 9, v)
        for ((name, color) in pictures) Paint.icon(name, x, y, faded(color, alpha), z)
        return pictures.isNotEmpty()
    }

    /** The colour of the bar [row] pixels into the game's icons, or 0. */
    internal fun bar(row: Int): Int = when (row) {
        64, 74, 84 -> faded(solid(panel), 0.85f)
        69, 89 -> accent
        79 -> 0xFFFF6FC4.toInt()
        else -> 0
    }

    /** The pictures and colours that make up one of the game's small icons, counted from the first heart. */
    internal fun icon(column: Int, row: Int): List<Pair<String, Int>> {
        val empty = faded(solid(panel), 0.8f)
        return when (row) {
            0, 45 -> when {
                column < 4 -> listOf("heart" to if (column % 2 == 1) faded(LobbyWidgets.WHITE, 0.75f) else empty)
                column < 20 -> {
                    val base = when {
                        column >= 16 -> 0xFFFFC94D.toInt()
                        column >= 12 -> 0xFF5B5470.toInt()
                        column >= 8 -> 0xFF9BC53D.toInt()
                        else -> HEART
                    }
                    listOf((if (column % 2 == 1) "heart_half" else "heart") to if (column % 4 >= 2 && column < 16) LobbyWidgets.lighter(base, 0.45f) else base)
                }
                else -> emptyList()
            }
            9 -> when (column) {
                0 -> listOf("armor" to empty)
                1 -> listOf("armor" to empty, "armor_half" to ARMOR)
                2 -> listOf("armor" to empty, "armor" to ARMOR)
                // The animal being ridden
                4, 5 -> listOf("heart" to empty)
                8 -> listOf("heart" to 0xFFFF9A5C.toInt())
                9 -> listOf("heart_half" to 0xFFFF9A5C.toInt())
                else -> emptyList()
            }
            18 -> when (column) {
                0 -> listOf("air" to AIR)
                1 -> listOf("air" to faded(AIR, 0.45f))
                else -> emptyList()
            }
            27 -> when (column) {
                0, 1, 2, 3, 13, 14 -> listOf("food" to empty)
                4, 6 -> listOf("food" to FOOD)
                5, 7 -> listOf("food_half" to FOOD)
                8, 10 -> listOf("food" to 0xFF9DB04E.toInt())
                9, 11 -> listOf("food_half" to 0xFF9DB04E.toInt())
                else -> emptyList()
            }
            else -> emptyList()
        }
    }

    /** The background of a OneConfig [hud], or null when it was given a colour of its own. */
    @OptIn(ExperimentalOneConfigUiApi::class)
    @JvmStatic
    fun hudBackground(hud: Hud, modifier: PolyModifier): PolyModifier? {
        Config.observe()
        if (!Config.styleHud || !hud.showBackground || !hud.hasBackground() || hud.bgMerged || hud.bgChroma || !untouched(hud.bgColor)) return null
        val filled = modifier.background(PolyColor(faded(component, 0.88f)), hud.bgRadius)
        return if (hud.borderEnabled) filled.border(hud.borderPolyColor, hud.borderSize, hud.bgRadius) else filled.border(PolyColor(border), 1f, hud.bgRadius)
    }

    /** The colour for HUDs that OneConfig fused into one shape. */
    @JvmStatic
    fun mergedBackground(color: Int): Int = if (Config.styleHud && untouched(color)) faded(component, 0.88f) else color

    // OneConfig's default is a see-through black
    private fun untouched(color: Int) = color and 0xFFFFFF == 0 && color ushr 24 != 0

    // ---- Achievements and tooltips

    private fun achievement(x: Float, y: Float, u: Int, v: Int, width: Int, height: Int, z: Float): Boolean {
        val alpha = Paint.alpha()
        val w = width.toFloat()
        val h = height.toFloat()
        if (u == 96 && v == 202) {
            if (!Config.styleTooltips) return false
            Paint.box(x, y, w, h, 6f, faded(solid(panel), 0.95f * alpha), faded(border, alpha), z)
            return true
        }
        if (!Config.styleInventories) return false
        if (u == 0 && v == 0 && width == 256) {
            // A frame around the tree, which is already drawn
            panelDrawn = true
            val fill = solid(panel)
            Paint.fills(z) {
                it(x, y, x + w, y + 17, fill)
                it(x, y + 17, x + 16, y + h - 30, fill)
                it(x + w - 16, y + 17, x + w, y + h - 30, fill)
                it(x, y + h - 30, x + w, y + h, fill)
            }
            Paint.box(x, y, w, h, 2f, 0, border, z)
            return true
        }
        if (v == 202 && width == 26) {
            // The game darkens the ones that can't be earned yet
            Paint.box(x + 2f, y + 2f, w - 4f, h - 4f, if (u == 26) 8f else 4f, solid(component), faded(text, 0.3f + 0.4f * brightness()), z)
            return true
        }
        return false
    }

    private fun brightness(): Float = org.lwjgl.BufferUtils.createFloatBuffer(16).let {
        GL11.glGetFloat(GL11.GL_CURRENT_COLOR, it)
        it[0]
    }

    @JvmStatic
    fun tooltip(left: Int, top: Int, right: Int, bottom: Int, z: Float) =
        Paint.box(left - 1f, top - 1f, right - left + 2f, bottom - top + 2f, 5f, faded(solid(panel), 0.95f), border, z)

    // ---- Inventories

    @JvmStatic
    fun slotHighlight(x: Int, y: Int, z: Float) = Paint.box(x - 1f, y - 1f, 18f, 18f, 3f, faded(accent, 0.25f), accent, z)

    private fun container(texture: Identifier, path: String, x: Float, y: Float, u: Int, v: Int, width: Int, height: Int, z: Float): Boolean {
        val screen = Game.screen() as? InventoryMenuScreen ?: return false
        val alpha = Paint.alpha()
        fun surface(fill: Int, line: Int, radius: Float = 4f): Boolean {
            Paint.box(x, y, width.toFloat(), height.toFloat(), radius, faded(fill, alpha), faded(line, alpha), z)
            return true
        }
        return when (val name = path.removePrefix("container/")) {
            "creative_inventory/tabs.png" -> when {
                u >= 232 -> surface(faded(text, if (u == 232) 0.55f else 0.15f), 0, 2f)
                width == 28 -> {
                    val picked = v == 32 || v == 96
                    Paint.box(x + 1f, y + 1f, width - 2f, height - 2f, 5f, faded(if (picked) component else solid(panel), 0.95f * alpha), if (picked) accent else border, z)
                    true
                }
                else -> false
            }
            "enchanting_table.png" if u == 0 && v >= 166 && width == 108 -> when (v) {
                185 -> surface(faded(component, 0.45f), faded(border, 0.5f))
                204 -> surface(LobbyWidgets.lighter(component), faded(text, 0.45f))
                else -> surface(component, border)
            }
            "beacon.png" if v == 219 && width == 22 -> when (u) {
                22 -> surface(faded(accent, 0.4f), accent)
                44 -> surface(faded(component, 0.45f), faded(border, 0.5f))
                66 -> surface(LobbyWidgets.lighter(component), faded(text, 0.45f))
                else -> surface(component, border)
            }
            "anvil.png" if u == 0 && v >= 166 && width == 110 -> surface(faded(component, if (v == 166) 0.8f else 0.4f), border)
            "inventory.png" if u == 0 && v == 166 && width == 140 -> surface(solid(panel), border)
            // Its slots are drawn with all the others
            "horse.png" if v >= 166 -> true
            // The game draws the first column of the arrow even when nothing is cooking
            "furnace.png" if u == 176 && v == 14 && width == 1 -> true
            else -> u == 0 && width >= 170 && (v == 0 || name == "generic_54.png") && background(screen, texture, x.toInt(), y.toInt(), v, width, height, z)
        }
    }

    /** Draws a dark panel with slots in place of a container's background, keeping its arrows and other markings. */
    private fun background(screen: InventoryMenuScreen, texture: Identifier, x: Int, y: Int, v: Int, width: Int, height: Int, z: Float): Boolean {
        val slots = screen.menu.slots.filter { it.isActive && it.x > -200 && it.y > -200 }
        // Chests come in two parts, but they share one panel
        if (!panelDrawn) {
            panelDrawn = true
            Paint.settings {
                Paint.box(screen.x.toFloat(), screen.y.toFloat(), screen.backgroundWidth.toFloat(), screen.backgroundHeight.toFloat(), 7f, solid(panel), border, z)
                for (slot in slots) Paint.box(screen.x + slot.x - 1f, screen.y + slot.y - 1f, 18f, 18f, 3f, faded(component, 0.8f), border, z)
            }
        }
        val centers = slots.map { screen.x + it.x + 8 - x to screen.y + it.y + 8 - y }
        val region = Region(texture, 0, v, width, height, centers.hashCode())
        if (markings.size > 64) markings.clear()
        val runs = markings.getOrPut(region) { findMarkings(region, centers) }
        if (runs.isNotEmpty()) Paint.fills(z) { fill ->
            for (run in runs) fill((x + run.x).toFloat(), (y + run.y).toFloat(), (x + run.x + run.width).toFloat(), (y + run.y + run.height).toFloat(), run.color)
        }
        return true
    }

    /** What's left of a vanilla container texture without its window, bevels and slots. */
    private fun findMarkings(region: Region, slots: List<Pair<Int, Int>>): List<Run> {
        val image = textures.getOrPut(region.texture) { readVanilla(region.texture) } ?: return emptyList()
        val w = region.width
        val h = region.height
        val pixels = IntArray(w * h) { i ->
            val px = region.u + i % w
            val py = region.v + i / w
            if (px in 0 until image.width && py in 0 until image.height) image.getRGB(px, py) else 0
        }
        // A slot is one patch of a single colour, whatever its size
        val queue = ArrayDeque<Int>()
        for ((sx, sy) in slots) for (y in sy - 8 until sy + 8) for (x in sx - 8 until sx + 8) {
            // From all over, as some have a picture in the middle
            if (x in 0 until w && y in 0 until h) queue.add(y * w + x)
        }
        while (queue.isNotEmpty()) {
            val i = queue.removeLast()
            if (pixels[i] and 0xFFFFFF != SLOT || pixels[i] ushr 24 == 0) continue
            pixels[i] = 0
            if (i % w > 0) queue.add(i - 1)
            if (i % w < w - 1) queue.add(i + 1)
            if (i >= w) queue.add(i - w)
            if (i < w * (h - 1)) queue.add(i + w)
        }
        // The enchantments and the name box are drawn separately, with only a placeholder here
        val (rows, columns) = when (region.texture.path.substringAfterLast('/')) {
            "enchanting_table.png" -> 14 until 72 to (59 until 169)
            "anvil.png" -> 19 until 37 to (58 until 170)
            else -> IntRange.EMPTY to IntRange.EMPTY
        }
        for (y in rows) for (x in columns) if (x < w && y < h) pixels[y * w + x] = 0
        // Slots leave single pixels behind where their bevels meet
        fun slotAt(i: Int) = i in pixels.indices && pixels[i] and 0xFFFFFF == SLOT
        val specks = pixels.indices.filter { slotAt(it) && !slotAt(it - 1) && !slotAt(it + 1) && !slotAt(it - w) && !slotAt(it + w) }
        for (i in specks) pixels[i] = 0
        for (i in pixels.indices) {
            val rgb = pixels[i] and 0xFFFFFF
            val border = i % w < 3 || i % w >= w - 3 || i / w < 3 || i / w >= h - 3
            val edge = i % w < 4 || i % w >= w - 4 || i / w < 4 || i / w >= h - 4
            pixels[i] = when {
                pixels[i] ushr 24 == 0 || border || rgb in bevels -> 0
                rgb == SLOT -> faded(text, 0.28f)
                rgb == 0 -> if (edge) 0 else 0x59000000
                else -> pixels[i]
            }
        }
        val runs = ArrayList<Run>()
        var above = HashMap<Int, Run>()
        for (y in 0 until h) {
            val row = HashMap<Int, Run>()
            var x = 0
            while (x < w) {
                val color = pixels[y * w + x]
                var end = x + 1
                while (end < w && pixels[y * w + end] == color) end++
                if (color != 0) {
                    val same = above[x]?.takeIf { it.width == end - x && it.color == color }
                    row[x] = same?.also { it.height++ } ?: Run(x, y, end - x, 1, color).also(runs::add)
                }
                x = end
            }
            above = row
        }
        return runs
    }

    // Always vanilla's own, as resource packs use other colours
    internal fun readVanilla(texture: Identifier): BufferedImage? = try {
        Minecraft::class.java.getResourceAsStream("/assets/${texture.namespace}/${texture.path}")?.use(ImageIO::read)
    } catch (error: Exception) {
        BetterPolyPlus.LOGGER.warn("Couldn't read {}", texture, error)
        null
    }

    // ---- Text and chat

    /** Dark lettering written on what used to be a light window, and the experience level. */
    @JvmStatic
    fun styledColor(color: Int): Int {
        val rgb = color and 0xFFFFFF
        if (rgb == 0x80FF20 && Config.styleHud && Game.screen() == null) return (color and (0xFF shl 24)) or (text and 0xFFFFFF)
        if (!panelDrawn) return color
        val dark = (color shr 16 and 0xFF) < 0x60 && (color shr 8 and 0xFF) < 0x60 && (color and 0xFF) < 0x60
        val styled = when {
            dark -> text
            rgb == 0x707070 -> LobbyWidgets.mix(solid(panel), solid(text), 0.65f)
            rgb == 0xFFFFA0 -> LobbyWidgets.WHITE
            else -> return color
        }
        return (color and (0xFF shl 24)) or (styled and 0xFFFFFF)
    }

    /** Vanilla's black chat and tab list background, in the theme's colour. */
    @JvmStatic
    fun chatBackground(color: Int): Int =
        // More solid than vanilla's, as text gets hard to read with the world showing through
        if (Config.styleChat && color and 0xFFFFFF == 0) faded(solid(panel), min(0.9f, (color ushr 24) / 255f * 1.6f)) else color

    @JvmStatic
    fun chatInput(left: Int, top: Int, right: Int, bottom: Int) =
        Paint.box(left.toFloat(), top.toFloat(), (right - left).toFloat(), (bottom - top).toFloat(), 4f, faded(solid(panel), 0.85f), border)

    @JvmStatic
    fun scoreboard(left: Int, top: Int, right: Int, bottom: Int) =
        Paint.box(left - 2f, top - 2f, right - left + 4f, bottom - top + 4f, 4f, faded(component, 0.88f), border)

    private fun solid(color: Int) = color or (0xFF shl 24)
}
