package dev.jace.betterpolyplus

import com.mojang.blaze3d.platform.NativeImage
import dev.jace.betterpolyplus.LobbyWidgets.accent
import dev.jace.betterpolyplus.LobbyWidgets.border
import dev.jace.betterpolyplus.LobbyWidgets.box
import dev.jace.betterpolyplus.LobbyWidgets.component
import dev.jace.betterpolyplus.LobbyWidgets.faded
import dev.jace.betterpolyplus.LobbyWidgets.panel
import dev.jace.betterpolyplus.LobbyWidgets.text
import dev.jace.betterpolyplus.mixin.ContainerScreenAccessor
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.resources.Identifier
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.background
import org.polyfrost.compose.composables.border
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import kotlin.math.min
import dev.jace.betterpolyplus.BetterPolyPlusConfig as Config

/** The Polyfrost look for everything outside of menus: the HUD, inventories, tooltips and toasts. */
object GameStyle {
    private const val HEART = 0xFFFF5468.toInt()
    private const val FOOD = 0xFFE9A65B.toInt()

    // Vanilla's window palette, which makes up the parts of a container's texture that the panel and slots replace
    private const val WINDOW = 0xC6C6C6
    private const val SLOT = 0x8B8B8B
    private const val WHITE = 0xFFFFFF
    private val bevels = setOf(WINDOW, WHITE, 0x555555, 0x373737)

    private class Run(val x: Int, val y: Int, val width: Int, var height: Int, val color: Int)
    private data class Region(val texture: Identifier, val u: Int, val v: Int, val width: Int, val height: Int, val slots: Int)

    private val textures = HashMap<Identifier, NativeImage?>()
    private val markings = HashMap<Region, List<Run>>()
    private var panelDrawn = false
    private var paleToast = false
    private var menuPanelDrawn = false
    private var highlightScreen: Screen? = null
    private var hidesHighlight = false

    /** Called before a screen is drawn. */
    @JvmStatic
    fun startScreen() {
        panelDrawn = false
        paleToast = false
        menuPanelDrawn = false
    }

    /** True the first time it's asked while a screen is drawn. */
    @JvmStatic
    fun takeMenuPanel(): Boolean = !menuPanelDrawn.also { menuPanelDrawn = true }

    @JvmStatic
    fun toastTitle(color: Int): Int = if (Config.styleTooltips) solid(LobbyWidgets.lighter(accent, 0.45f)) else color

    /** Vanilla writes in dark grey on its light windows, which can't be read on a dark one. */
    @JvmStatic
    fun labelColor(color: Int): Int {
        val rgb = color and 0xFFFFFF
        return when {
            panelDrawn && rgb == 0x404040 -> (color and (0xFF shl 24)) or (text and 0xFFFFFF)
            // Written on the white pop-ups for recipes and tutorials
            paleToast && (rgb == 0x500050 || rgb == 0) -> (color and (0xFF shl 24)) or ((if (rgb == 0) text else LobbyWidgets.lighter(accent, 0.45f)) and 0xFFFFFF)
            Config.styleHud && rgb == 0x80FF20 && Game.screen() == null -> text
            else -> color
        }
    }

    /** Draws the Polyfrost version of a whole [sprite], or returns false when it has none. */
    @JvmStatic
    fun sprite(graphics: GuiGraphicsExtractor, sprite: Identifier, x: Int, y: Int, width: Int, height: Int, tint: Int): Boolean {
        if (sprite.namespace != "minecraft") return false
        val path = sprite.path
        val alpha = (tint ushr 24) / 255f
        return when {
            path.startsWith("hud/") || path.startsWith("boss_bar/") -> Config.styleHud && hud(graphics, path, x, y, width, height, alpha)
            path.startsWith("tooltip/") || path.startsWith("toast/") -> Config.styleTooltips && popup(graphics, path, x, y, width, height, alpha)
            path.startsWith("container/") || path.startsWith("recipe_book/") || path.startsWith("advancements/") -> Config.styleInventories && container(graphics, path, x, y, width, height, alpha)
            else -> false
        }
    }

    /** Draws a piece of a sprite from [u] and [v]: the filled part of a bar, or slots another mod cut out of the hotbar. */
    @JvmStatic
    fun partialSprite(graphics: GuiGraphicsExtractor, sprite: Identifier, u: Int, v: Int, x: Int, y: Int, width: Int, height: Int, tint: Int): Boolean {
        val path = sprite.path
        val alpha = (tint ushr 24) / 255f
        if (sprite.namespace == "minecraft" && path.startsWith("advancements/box_") && Config.styleInventories) {
            // One of the two halves of a title bar
            graphics.fill(x, y + 3, x + width, y + height - 3, advancementColor(path))
            return true
        }
        if (sprite.namespace == "minecraft" && Config.styleHud && (path == "hud/hotbar" || path == "hud/hotbar_offhand_left")) {
            slots(graphics, u, x, y - v + if (path == "hud/hotbar") 11f else 12f, width, alpha)
            return true
        }
        if (sprite.namespace != "minecraft" || !Config.styleHud || !(path.startsWith("boss_bar/") || path.startsWith("hud/experience_bar") || path.startsWith("hud/jump_bar"))) return false
        return hud(graphics, path, x, y, width, height, alpha)
    }

    private fun hud(graphics: GuiGraphicsExtractor, path: String, x: Int, y: Int, width: Int, height: Int, alpha: Float): Boolean {
        val left = x.toFloat()
        val top = y.toFloat()
        val w = width.toFloat()
        val h = height.toFloat()
        val glass = faded(solid(panel), 0.72f * alpha)
        val name = path.substringAfterLast('/')
        when {
            path == "hud/hotbar" -> {
                paleToast = false
                slots(graphics, 0, x, top + 11f, width, alpha)
            }
            path == "hud/hotbar_selection" -> box(graphics, left + 2.5f, top + 2.5f, 19f, 19f, 4f, faded(accent, 0.35f * alpha), faded(accent, alpha))
            path == "hud/hotbar_offhand_left" || path == "hud/hotbar_offhand_right" -> {
                val slot = if (name.endsWith("left")) left else left + 7f
                button(graphics, slot + 11f, top + 12f, alpha)
            }
            path.startsWith("hud/effect_background") -> box(graphics, left, top, w, h, 6f, glass, if (name.endsWith("ambient")) faded(accent, alpha) else faded(border, alpha))
            name.startsWith("notched") -> return true
            name.endsWith("bar_background") || (path.startsWith("boss_bar/") && name.endsWith("_background")) ->
                box(graphics, left, top + 0.5f, w, h - 1f, 2f, faded(solid(panel), 0.85f * alpha), 0)
            name == "jump_bar_cooldown" -> box(graphics, left, top + 0.5f, w, h - 1f, 2f, faded(text, 0.25f * alpha), 0)
            name == "experience_bar_progress" || name == "jump_bar_progress" -> box(graphics, left, top + 0.5f, w, h - 1f, 2f, faded(accent, alpha), 0)
            path.startsWith("boss_bar/") && name.endsWith("_progress") -> box(graphics, left, top + 0.5f, w, h - 1f, 2f, faded(bossColor(name), alpha), 0)
            path.startsWith("hud/heart/") -> heart(graphics, name, x, y, alpha)
            path.startsWith("hud/food_") -> {
                val color = if (name.endsWith("_hunger")) 0xFF9DB04E.toInt() else FOOD
                if (name.startsWith("food_empty")) icon(graphics, "food", x, y, faded(solid(panel), 0.8f * alpha))
                else icon(graphics, if (name.startsWith("food_half")) "food_half" else "food", x, y, faded(color, alpha))
            }
            path.startsWith("hud/armor_") -> {
                icon(graphics, "armor", x, y, faded(solid(panel), 0.8f * alpha))
                if (name != "armor_empty") icon(graphics, if (name == "armor_half") "armor_half" else "armor", x, y, faded(0xFFC9D2F0.toInt(), alpha))
            }
            path == "hud/air" -> icon(graphics, "air", x, y, faded(0xFF6CC4FF.toInt(), alpha))
            path == "hud/air_bursting" -> icon(graphics, "air", x, y, faded(0xFF6CC4FF.toInt(), 0.45f * alpha))
            path == "hud/air_empty" -> icon(graphics, "air", x, y, faded(solid(panel), 0.8f * alpha))
            else -> return false
        }
        return true
    }

    /** The slots whose middle lies in a piece of the hotbar that starts [u] pixels into it. */
    private fun slots(graphics: GuiGraphicsExtractor, u: Int, x: Int, middle: Float, width: Int, alpha: Float) {
        for (center in 11..171 step 20) if (center in u until u + width) button(graphics, (x + center - u).toFloat(), middle, alpha)
    }

    /** A slot that looks like one of the menus' buttons. */
    private fun button(graphics: GuiGraphicsExtractor, x: Float, y: Float, alpha: Float) =
        box(graphics, x - 9.5f, y - 9.5f, 19f, 19f, 4f, faded(component, 0.88f * alpha), faded(border, alpha))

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

    private fun advancementColor(path: String) = if (path.endsWith("_obtained")) LobbyWidgets.mix(solid(panel), accent, 0.6f) else solid(component)

    private fun heart(graphics: GuiGraphicsExtractor, name: String, x: Int, y: Int, alpha: Float) {
        val blinking = name.endsWith("_blinking")
        if ("container" in name) {
            icon(graphics, "heart", x, y, if (blinking) faded(LobbyWidgets.WHITE, 0.75f * alpha) else faded(solid(panel), 0.8f * alpha))
            return
        }
        val color = when {
            name.startsWith("poisoned") -> 0xFF9BC53D
            name.startsWith("withered") -> 0xFF5B5470
            name.startsWith("absorbing") -> 0xFFFFC94D
            name.startsWith("frozen") -> 0xFF86D8FF
            name.startsWith("vehicle") -> 0xFFFF9A5C
            else -> HEART.toLong()
        }.toInt()
        icon(graphics, if ("half" in name) "heart_half" else "heart", x, y, faded(if (blinking) LobbyWidgets.lighter(color, 0.45f) else color, alpha))
    }

    private fun bossColor(name: String): Int = when (name.substringBefore('_')) {
        "pink" -> 0xFFFF6FC4
        "blue" -> 0xFF4DA3FF
        "red" -> 0xFFFF5468
        "green" -> 0xFF4CD787
        "yellow" -> 0xFFFFC94D
        "purple" -> 0xFF9B6BFF
        else -> 0xFFE6E9F5
    }.toInt()

    private fun popup(graphics: GuiGraphicsExtractor, path: String, x: Int, y: Int, width: Int, height: Int, alpha: Float): Boolean {
        val left = x.toFloat()
        val top = y.toFloat()
        val w = width.toFloat()
        val h = height.toFloat()
        when (path) {
            // Both sprites reach well past the tooltip itself
            "tooltip/background" -> box(graphics, left + 7f, top + 7f, w - 14f, h - 14f, 5f, faded(solid(panel), 0.95f * alpha), faded(border, alpha))
            "tooltip/frame" -> Unit
            "toast/advancement", "toast/system", "toast/now_playing", "toast/recipe", "toast/tutorial" -> {
                paleToast = path == "toast/recipe" || path == "toast/tutorial"
                box(graphics, left, top, w, h, 6f, faded(solid(panel), 0.95f * alpha), faded(border, alpha))
            }
            else -> return false
        }
        return true
    }

    private fun container(graphics: GuiGraphicsExtractor, path: String, x: Int, y: Int, width: Int, height: Int, alpha: Float): Boolean {
        val left = x.toFloat()
        val top = y.toFloat()
        val w = width.toFloat()
        val h = height.toFloat()
        fun surface(fill: Int, line: Int, radius: Float = 4f) = box(graphics, left, top, w, h, radius, faded(fill, alpha), faded(line, alpha))
        val name = path.substringAfterLast('/')
        val lit = name.endsWith("_highlighted")
        when {
            // Reaches 4 pixels past the slot
            name == "slot_highlight_back" -> Unit
            name == "slot_highlight_front" -> if (!highlightHidden()) box(graphics, left + 3f, top + 3f, w - 6f, h - 6f, 3f, faded(accent, 0.25f * alpha), faded(accent, alpha))
            path == "container/slot" || name.startsWith("slot_craftable") || name.startsWith("slot_many_craftable") -> surface(slotFill(), border, 3f)
            name.startsWith("slot_uncraftable") || name.startsWith("slot_many_uncraftable") -> surface(faded(HEART, 0.15f), faded(HEART, 0.5f), 3f)
            // Drawn one by one with the other slots
            path == "container/horse/chest_slots" -> Unit
            name == "scroller" -> surface(faded(text, 0.55f), 0, 2f)
            name == "scroller_disabled" -> surface(faded(text, 0.15f), 0, 2f)
            path.startsWith("container/creative_inventory/tab_") -> {
                val inset = 1f
                val selected = "_selected_" in name
                box(graphics, left + inset, top + inset, w - inset * 2, h - inset * 2, 5f, faded(if (selected) component else solid(panel), 0.95f * alpha), faded(if (selected) accent else border, alpha))
            }
            path.startsWith("advancements/box_") -> box(graphics, left, top + 3f, w, h - 6f, 3f, advancementColor(path), 0)
            path == "advancements/title_box" -> surface(solid(panel), border)
            "_frame_" in name -> {
                val obtained = name.endsWith("_obtained")
                // Rounder for the harder ones, like vanilla's shapes
                val radius = if (name.startsWith("task")) 4f else if (name.startsWith("goal")) 8f else 11f
                box(graphics, left + 2f, top + 2f, w - 4f, h - 4f, radius, advancementColor(path), if (obtained) accent else faded(text, 0.3f))
            }
            path.startsWith("advancements/tab_") -> surface(if (name.endsWith("_selected")) component else solid(panel), if (name.endsWith("_selected")) accent else border)
            path == "recipe_book/tab" -> surface(solid(panel), border)
            path == "recipe_book/tab_selected" -> surface(component, accent)
            path == "recipe_book/overlay_recipe" -> surface(solid(panel), border, 5f)
            path.startsWith("recipe_book/button") -> {
                surface(if (lit) LobbyWidgets.lighter(component) else component, if (lit) faded(text, 0.45f) else border)
                for (line in 0 until 3) box(graphics, left + w / 2f - 4f, top + h / 2f - 3.5f + line * 3f, 8f, 1f, 0.5f, faded(text, alpha), 0)
            }
            path.startsWith("container/stonecutter/recipe") || path.startsWith("container/loom/pattern") ->
                surface(if (lit) LobbyWidgets.lighter(component) else component, if (name.endsWith("_selected")) accent else border, 3f)
            path.startsWith("container/enchanting_table/enchantment_slot") || path.startsWith("container/beacon/button") -> when {
                name.endsWith("_disabled") -> surface(faded(component, 0.45f), faded(border, 0.5f))
                name.endsWith("_selected") -> surface(faded(accent, 0.4f), accent)
                else -> surface(if (lit) LobbyWidgets.lighter(component) else component, if (lit) faded(text, 0.45f) else border)
            }
            path.startsWith("container/anvil/text_field") -> surface(faded(component, if (name.endsWith("disabled")) 0.4f else 0.8f), border)
            path.startsWith("container/inventory/effect_background") -> surface(solid(panel), if (name.endsWith("ambient")) accent else border)
            else -> return false
        }
        return true
    }

    /** Draws a dark panel with slots in place of a container's background texture, keeping its arrows and other markings. */
    @JvmStatic
    fun texture(graphics: GuiGraphicsExtractor, texture: Identifier, x: Int, y: Int, u: Float, v: Float, width: Int, height: Int): Boolean {
        val path = texture.path
        if (texture.namespace != "minecraft" || !Config.styleInventories) return false
        if (path == "textures/gui/recipe_book.png" || path == "textures/gui/container/gamemode_switcher.png") {
            box(graphics, x.toFloat(), y.toFloat(), width.toFloat(), height.toFloat(), 6f, faded(solid(panel), 0.95f), border)
            return true
        }
        if (path.startsWith("textures/gui/advancements/backgrounds/")) {
            graphics.fill(x, y, x + width, y + height, LobbyWidgets.mix(solid(panel), solid(component), 0.5f))
            return true
        }
        if (path == "textures/gui/advancements/window.png") {
            // A frame around the tree, which is already drawn
            panelDrawn = true
            val fill = faded(solid(panel), 0.97f)
            graphics.fill(x, y, x + width, y + 18, fill)
            graphics.fill(x, y + 18, x + 9, y + height - 9, fill)
            graphics.fill(x + width - 9, y + 18, x + width, y + height - 9, fill)
            graphics.fill(x, y + height - 9, x + width, y + height, fill)
            box(graphics, x.toFloat(), y.toFloat(), width.toFloat(), height.toFloat(), 0f, 0, border)
            return true
        }
        val screen = Game.screen()
        if (!path.startsWith("textures/gui/container/") || screen !is AbstractContainerScreen<*>) return false
        val place = screen as ContainerScreenAccessor
        val originX = place.`betterpolyplus$imageLeft`()
        val originY = place.`betterpolyplus$imageTop`()
        val slots = screen.menu.slots.filter { it.isActive }
        // Some backgrounds come in two parts, but they share one panel
        if (!panelDrawn) {
            panelDrawn = true
            box(graphics, originX.toFloat(), originY.toFloat(), place.`betterpolyplus$imageWidth`().toFloat(), place.`betterpolyplus$imageHeight`().toFloat(), 7f, solid(panel), border)
            if (!ServerMenus.drawsWindow(screen)) for (slot in slots) box(graphics, originX + slot.x - 1f, originY + slot.y - 1f, 18f, 18f, 3f, slotFill(), border)
        }
        if (ServerMenus.drawsWindow(screen)) return true
        val centers = slots.map { originX + it.x + 8 - x to originY + it.y + 8 - y }
        val region = Region(texture, u.toInt(), v.toInt(), width, height, centers.hashCode())
        if (markings.size > 64) markings.clear()
        for (run in markings.getOrPut(region) { findMarkings(region, centers) }) {
            graphics.fill(x + run.x, y + run.y, x + run.x + run.width, y + run.y + run.height, run.color)
        }
        return true
    }

    /** What's left of a vanilla container texture without its window, bevels and slots. */
    private fun findMarkings(region: Region, slots: List<Pair<Int, Int>>): List<Run> {
        val image = textures.getOrPut(region.texture) { load(region.texture) } ?: return emptyList()
        val w = region.width
        val h = region.height
        val pixels = IntArray(w * h) { i ->
            val px = region.u + i % w
            val py = region.v + i / w
            if (px in 0 until image.width && py in 0 until image.height) image.getPixel(px, py) else 0
        }
        // A slot is one patch of a single colour, whatever its size
        val queue = ArrayDeque<Int>()
        for ((sx, sy) in slots) if (sx in 0 until w && sy in 0 until h) queue.add(sy * w + sx)
        while (queue.isNotEmpty()) {
            val i = queue.removeLast()
            if (pixels[i] and 0xFFFFFF != SLOT || pixels[i] ushr 24 == 0) continue
            pixels[i] = 0
            if (i % w > 0) queue.add(i - 1)
            if (i % w < w - 1) queue.add(i + 1)
            if (i >= w) queue.add(i - w)
            if (i < w * (h - 1)) queue.add(i + w)
        }
        // The enchantments and the name box are sprites of their own, with only a placeholder here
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
            val edge = i % w < 4 || i % w >= w - 4 || i / w < 4 || i / w >= h - 4
            pixels[i] = when {
                pixels[i] ushr 24 == 0 || rgb in bevels -> 0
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
                    val run = same?.also { it.height++ } ?: Run(x, y, end - x, 1, color).also(runs::add)
                    row[x] = run
                }
                x = end
            }
            above = row
        }
        return runs
    }

    // Always vanilla's own, as resource packs use other colours
    private fun load(texture: Identifier): NativeImage? = readVanilla(texture)

    internal fun readVanilla(texture: Identifier): NativeImage? = try {
        Minecraft::class.java.getResourceAsStream("/assets/${texture.namespace}/${texture.path}")?.use { NativeImage.read(it) }
    } catch (error: Exception) {
        BetterPolyPlus.LOGGER.warn("Couldn't read {}", texture, error)
        null
    }

    /** Whether a resource pack made the box around the hovered slot invisible, as servers do for menus made of slots. */
    private fun highlightHidden(): Boolean {
        val screen = Game.screen()
        if (screen !== highlightScreen) {
            highlightScreen = screen
            hidesHighlight = try {
                val resource = Minecraft.getInstance().resourceManager.getResource(Identifier.withDefaultNamespace("textures/gui/sprites/container/slot_highlight_front.png"))
                resource.isPresent && resource.get().open().use { stream -> NativeImage.read(stream).use { image -> image.pixels.all { it ushr 24 == 0 } } }
            } catch (error: Exception) {
                false
            }
        }
        return hidesHighlight
    }

    /** Dark lettering written on what used to be a light window. */
    @JvmStatic
    fun styledColor(color: Int): Int {
        if (!panelDrawn) return color
        val dark = (color shr 16 and 0xFF) < 0x60 && (color shr 8 and 0xFF) < 0x60 && (color and 0xFF) < 0x60
        val styled = when {
            dark -> text
            color and 0xFFFFFF == 0x707070 -> LobbyWidgets.mix(solid(panel), solid(text), 0.65f)
            // Vanilla's yellow for a hovered button
            color and 0xFFFFFF == 0xFFFFA0 -> LobbyWidgets.WHITE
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
    fun chatInput(graphics: GuiGraphicsExtractor, left: Int, top: Int, right: Int, bottom: Int) =
        box(graphics, left.toFloat(), top.toFloat(), (right - left).toFloat(), (bottom - top).toFloat(), 4f, faded(solid(panel), 0.85f), border)

    @JvmStatic
    fun scoreboard(graphics: GuiGraphicsExtractor, left: Int, top: Int, right: Int, bottom: Int) =
        box(graphics, left - 2f, top - 2f, right - left + 4f, bottom - top + 4f, 4f, faded(component, 0.88f), border)

    private fun icon(graphics: GuiGraphicsExtractor, name: String, x: Int, y: Int, color: Int) = LobbyWidgets.icon(graphics, name, x, y, color)

    private fun slotFill() = faded(component, 0.8f)

    private fun solid(color: Int) = color or (0xFF shl 24)
}
