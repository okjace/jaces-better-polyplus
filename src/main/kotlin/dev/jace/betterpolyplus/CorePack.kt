package dev.jace.betterpolyplus

import dev.jace.betterpolyplus.LobbyWidgets.accent
import dev.jace.betterpolyplus.LobbyWidgets.border
import dev.jace.betterpolyplus.LobbyWidgets.component
import dev.jace.betterpolyplus.LobbyWidgets.faded
import dev.jace.betterpolyplus.LobbyWidgets.text
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.PackLocationInfo
import net.minecraft.server.packs.PackResources
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.metadata.MetadataSectionType
import net.minecraft.server.packs.repository.PackSource
import net.minecraft.server.packs.resources.IoSupplier
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Optional
import javax.imageio.ImageIO
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import dev.jace.betterpolyplus.BetterPolyPlusConfig as Config

/**
 * Replaces vanilla's own button, slider, text box and slot textures like a resource pack would, on top of every other pack.
 *
 * Whatever draws them without going through the game's usual widgets then matches too.
 */
class CorePack : PackResources {
    private class Look(val width: Int, val height: Int, val fill: () -> Int, val line: () -> Int)

    private val info = PackLocationInfo("jacesbetterpolyplus/core", Component.literal("Jace's Better PolyPlus"), PackSource.BUILT_IN, Optional.empty())
    private val images = HashMap<String, ByteArray>()

    override fun getResource(type: PackType, id: Identifier): IoSupplier<InputStream>? {
        if (type != PackType.CLIENT_RESOURCES || id.namespace != "minecraft") return null
        val path = id.path.removeSuffix(".mcmeta")
        val look = looks[path] ?: return null
        // Vanilla's own description of how each one stretches still fits
        if (path != id.path) return if (vanilla(id.path) == null) null else IoSupplier { vanilla(id.path)!! }
        return IoSupplier { synchronized(images) { images.getOrPut(path) { paint(look) } }.inputStream() }
    }

    override fun listResources(type: PackType, namespace: String, path: String, output: PackResources.ResourceOutput) {
        if (type != PackType.CLIENT_RESOURCES || namespace != "minecraft") return
        for (texture in looks.keys) {
            if (!texture.startsWith("$path/")) continue
            for (file in listOf(texture, "$texture.mcmeta")) {
                val id = Identifier.withDefaultNamespace(file)
                getResource(type, id)?.let { output.accept(id, it) }
            }
        }
    }

    override fun getNamespaces(type: PackType): Set<String> = if (type == PackType.CLIENT_RESOURCES) setOf("minecraft") else emptySet()

    override fun getRootResource(vararg path: String): IoSupplier<InputStream>? = null

    override fun <T : Any> getMetadataSection(type: MetadataSectionType<T>): T? = null

    override fun location(): PackLocationInfo = info

    override fun close() = Unit

    companion object {
        private const val WIDGETS = "textures/gui/sprites/widget"
        private const val RADIUS = 3f

        private val looks: Map<String, Look> = buildMap {
            fun hovered() = LobbyWidgets.lighter(component)
            put("$WIDGETS/button.png", Look(200, 20, { component }, { border }))
            put("$WIDGETS/button_highlighted.png", Look(200, 20, ::hovered) { faded(text, 0.45f) })
            put("$WIDGETS/button_disabled.png", Look(200, 20, { faded(component, 0.45f) }, { faded(border, 0.5f) }))
            put("$WIDGETS/text_field.png", Look(200, 20, { faded(component, 0.8f) }, { border }))
            put("$WIDGETS/text_field_highlighted.png", Look(200, 20, { faded(component, 0.8f) }, { accent }))
            put("$WIDGETS/slider.png", Look(200, 20, { component }, { border }))
            put("$WIDGETS/slider_highlighted.png", Look(200, 20, ::hovered) { faded(text, 0.45f) })
            put("$WIDGETS/slider_handle.png", Look(8, 20, { accent }, { border }))
            put("$WIDGETS/slider_handle_highlighted.png", Look(8, 20, { LobbyWidgets.lighter(accent) }, { faded(text, 0.45f) }))
            put("textures/gui/sprites/container/slot.png", Look(18, 18, { faded(component, 0.8f) }, { border }))
        }

        /** Puts this pack above all others, so also above the ones servers send. */
        @JvmStatic
        fun addTo(packs: List<PackResources>): List<PackResources> = if (Config.replaceTextures) packs + CorePack() else packs

        /** One texel per window pixel. */
        fun detail(): Int = Minecraft.getInstance().window.guiScale.coerceIn(1, 6)

        private fun vanilla(path: String): InputStream? = Minecraft::class.java.getResourceAsStream("/assets/minecraft/$path")

        private fun paint(look: Look): ByteArray {
            val detail = detail()
            val image = BufferedImage(look.width * detail, look.height * detail, BufferedImage.TYPE_INT_ARGB)
            draw(image.width, image.height, detail, look.fill(), look.line(), image::setRGB)
            return ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()
        }

        /** A rounded box with a thin [line] along its edge. */
        internal fun draw(width: Int, height: Int, detail: Int, fill: Int, line: Int, set: (Int, Int, Int) -> Unit) {
            for (y in 0 until height) for (x in 0 until width) {
                val depth = depth(x + 0.5f, y + 0.5f, width.toFloat(), height.toFloat(), detail)
                val inside = (depth + 0.5f).coerceIn(0f, 1f)
                val edge = (max(1f, detail / 3f) - depth + 0.5f).coerceIn(0f, 1f)
                val color = over(faded(line, edge), fill)
                set(x, y, faded(color, inside))
            }
        }

        /** How far a point is from the edge of a rounded box, negative outside. */
        fun depth(x: Float, y: Float, width: Float, height: Float, detail: Int): Float {
            val radius = RADIUS * detail
            val dx = max(max(radius - x, x - (width - radius)), 0f)
            val dy = max(max(radius - y, y - (height - radius)), 0f)
            return if (dx > 0f && dy > 0f) radius - hypot(dx, dy) else min(min(x, width - x), min(y, height - y))
        }

        fun over(top: Int, bottom: Int): Int {
            val a = (top ushr 24) / 255f
            val b = (bottom ushr 24) / 255f * (1f - a)
            if (a + b <= 0f) return 0
            fun channel(shift: Int) = (((top ushr shift and 0xFF) * a + (bottom ushr shift and 0xFF) * b) / (a + b)).roundToInt() shl shift
            return ((a + b) * 255f).roundToInt() shl 24 or channel(16) or channel(8) or channel(0)
        }
    }
}
