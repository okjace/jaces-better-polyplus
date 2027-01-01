package dev.jace.betterpolyplus

import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.pipeline.TextureTarget
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferUploader
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.Tesselator
import com.mojang.blaze3d.vertex.VertexFormat
import net.minecraft.client.Minecraft
import net.minecraft.client.Screenshot
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractCommandBlockEditScreen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen
import net.minecraft.client.gui.screens.inventory.BookEditScreen
import net.minecraft.client.gui.screens.inventory.BookViewScreen
import net.minecraft.client.gui.screens.inventory.JigsawBlockEditScreen
import net.minecraft.client.gui.screens.inventory.StructureBlockEditScreen
import net.minecraft.client.renderer.GameRenderer
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.client.sounds.SoundManager
import net.minecraft.resources.ResourceLocation
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL30
import java.nio.ByteBuffer

/** The parts of the game that are named differently from one Minecraft version to the next. */
object Game {
    /** Later versions say how to draw a sprite each time; this one has a single way. */
    object Sprites

    @JvmField
    val SPRITES = Sprites

    @JvmStatic
    fun screen(): Screen? = Minecraft.getInstance().screen

    fun open(screen: Screen?) = Minecraft.getInstance().setScreen(screen)

    fun loading(): Boolean = Minecraft.getInstance().overlay != null

    @JvmStatic
    fun frame(): RenderTarget = Minecraft.getInstance().mainRenderTarget

    /** An empty picture that can take a copy of [frame], or plain RGBA without one. */
    fun picture(width: Int, height: Int, frame: RenderTarget? = null): TextureTarget {
        val picture = TextureTarget(width, height, false, Minecraft.ON_OSX)
        picture.setFilterMode(GL11.GL_LINEAR)
        frame().bindWrite(true)
        return picture
    }

    fun copy(from: RenderTarget, to: RenderTarget) {
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from.frameBufferId)
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frameBufferId)
        GlStateManager._glBlitFrameBuffer(0, 0, from.width, from.height, 0, 0, to.width, to.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST)
        frame().bindWrite(true)
    }

    fun upload(picture: RenderTarget, rgba: ByteBuffer) {
        RenderSystem.bindTexture(picture.colorTextureId)
        RenderSystem.pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0)
        RenderSystem.pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0)
        RenderSystem.pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0)
        RenderSystem.pixelStore(GL11.GL_UNPACK_ALIGNMENT, 4)
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, picture.width, picture.height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, rgba)
    }

    fun draw(graphics: GuiGraphics, picture: RenderTarget, left: Int, top: Int, right: Int, bottom: Int, u0: Float, u1: Float, v0: Float, v1: Float) =
        // Frames keep whatever transparency the world left in them
        painting(graphics, -1, blend = false) {
            RenderSystem.setShaderTexture(0, picture.colorTextureId)
            RenderSystem.setShader { GameRenderer.getPositionTexShader()!! }
            val pose = graphics.pose().last().pose()
            val corners = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX)
            corners.addVertex(pose, left.toFloat(), top.toFloat(), 0f).setUv(u0, v0)
            corners.addVertex(pose, left.toFloat(), bottom.toFloat(), 0f).setUv(u0, v1)
            corners.addVertex(pose, right.toFloat(), bottom.toFloat(), 0f).setUv(u1, v1)
            corners.addVertex(pose, right.toFloat(), top.toFloat(), 0f).setUv(u1, v0)
            BufferUploader.drawWithShader(corners.buildOrThrow())
        }

    fun chime() = Minecraft.getInstance().soundManager.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME, 1f))

    fun screenshot(picture: RenderTarget, use: (NativeImage) -> Unit) = use(picture.let(Screenshot::takeScreenshot))

    /** The tint that everything is drawn with at the moment. */
    @JvmStatic
    fun tint(): Int {
        val (r, g, b, a) = RenderSystem.getShaderColor()
        fun channel(value: Float, shift: Int) = (value * 255f).toInt().coerceIn(0, 255) shl shift
        return channel(a, 24) or channel(r, 16) or channel(g, 8) or channel(b, 0)
    }

    /** Runs [draw] tinted in [color] on top of everything drawn so far, and leaves the game's own drawing settings as they were. */
    inline fun painting(graphics: GuiGraphics, color: Int, blend: Boolean = true, draw: () -> Unit) {
        graphics.bufferSource().endBatch()
        val before = RenderSystem.getShaderColor().clone()
        val blended = GL11.glIsEnabled(GL11.GL_BLEND)
        val deep = GL11.glIsEnabled(GL11.GL_DEPTH_TEST)
        if (blend) RenderSystem.enableBlend() else RenderSystem.disableBlend()
        RenderSystem.defaultBlendFunc()
        RenderSystem.disableDepthTest()
        RenderSystem.setShaderColor((color shr 16 and 0xFF) / 255f, (color shr 8 and 0xFF) / 255f, (color and 0xFF) / 255f, (color ushr 24) / 255f)
        draw()
        RenderSystem.setShaderColor(before[0], before[1], before[2], before[3])
        if (deep) RenderSystem.enableDepthTest()
        if (blended) RenderSystem.enableBlend() else RenderSystem.disableBlend()
    }
}

// What later versions of the game offer themselves, so the shared code reads the same

fun GuiGraphics.blitSprite(@Suppress("UNUSED_PARAMETER") how: Game.Sprites, sprite: ResourceLocation, x: Int, y: Int, width: Int, height: Int, color: Int) =
    Game.painting(this, color) { blitSprite(sprite, x, y, width, height) }

fun GuiGraphics.nextStratum() = flush()

fun PoseStack.pushMatrix() = pushPose()

fun PoseStack.popMatrix() = popPose()

fun PoseStack.scale(x: Float, y: Float) = scale(x, y, 1f)

fun PoseStack.translate(x: Float, y: Float) = translate(x, y, 0f)

// Red and blue are the other way around in this version
private fun swapped(color: Int) = (color and 0xFF00FF00.toInt()) or (color shr 16 and 0xFF) or (color and 0xFF shl 16)

fun NativeImage.getPixel(x: Int, y: Int): Int = swapped(getPixelRGBA(x, y))

fun NativeImage.setPixel(x: Int, y: Int, color: Int) = setPixelRGBA(x, y, swapped(color))

/** Any source but the main one makes the game set the volume of everything that plays. */
fun SoundManager.refreshCategoryVolume(source: SoundSource) = updateSourceVolume(source, Minecraft.getInstance().options.getSoundSourceVolume(source))

val Screen.isInGameUi: Boolean
    get() = this is AbstractContainerScreen<*> || this is AbstractSignEditScreen || this is AbstractCommandBlockEditScreen || this is BookEditScreen ||
        this is BookViewScreen || this is JigsawBlockEditScreen || this is StructureBlockEditScreen
