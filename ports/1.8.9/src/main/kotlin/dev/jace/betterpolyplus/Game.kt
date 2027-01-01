package dev.jace.betterpolyplus

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.render.Window
import net.minecraft.client.render.pipeline.RenderTarget
import net.minecraft.client.render.platform.GlStateManager
import net.minecraft.client.sound.instance.SimpleSoundInstance
import net.minecraft.resource.Identifier
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL30
import java.nio.ByteBuffer

/** The parts of the game that are named differently from one Minecraft version to the next. */
object Game {
    @JvmStatic
    fun screen(): Screen? = Minecraft.getInstance().screen

    fun open(screen: Screen?) = Minecraft.getInstance().openScreen(screen)

    fun frame(): RenderTarget = Minecraft.getInstance().renderTarget

    fun window() = Window(Minecraft.getInstance())

    fun chime() = Minecraft.getInstance().soundManager.play(SimpleSoundInstance.of(Identifier("note.pling"), 1f))

    /** Copies one picture over another, resizing it smoothly when their sizes differ. */
    fun copy(from: RenderTarget, to: RenderTarget) {
        val same = from.width == to.width && from.height == to.height
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from.frameBufferId)
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frameBufferId)
        GL30.glBlitFramebuffer(0, 0, from.width, from.height, 0, 0, to.width, to.height, GL11.GL_COLOR_BUFFER_BIT, if (same) GL11.GL_NEAREST else GL11.GL_LINEAR)
        frame().bindWrite(false)
    }

    /** An empty picture. */
    fun picture(width: Int, height: Int): RenderTarget {
        val bound = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D)
        val picture = RenderTarget(width, height, false)
        picture.setFilterMode(GL11.GL_LINEAR)
        frame().bindWrite(false)
        GlStateManager.bindTexture(bound)
        return picture
    }

    fun upload(picture: RenderTarget, rgba: ByteBuffer) {
        val bound = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D)
        GlStateManager.bindTexture(picture.colorTextureId)
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0)
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0)
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0)
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4)
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, picture.width, picture.height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, rgba)
        GlStateManager.bindTexture(bound)
    }

    /** The pixels of [picture], top row first, without transparency. */
    fun read(picture: RenderTarget): java.awt.image.BufferedImage {
        val width = picture.width
        val height = picture.height
        val pixels = org.lwjgl.BufferUtils.createByteBuffer(width * height * 4)
        picture.bindWrite(false)
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 4)
        GL11.glReadPixels(0, 0, width, height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels)
        frame().bindWrite(false)
        val image = java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_RGB)
        for (y in 0 until height) for (x in 0 until width) {
            val i = ((height - 1 - y) * width + x) * 4
            image.setRGB(x, y, (pixels[i].toInt() and 0xFF shl 16) or (pixels[i + 1].toInt() and 0xFF shl 8) or (pixels[i + 2].toInt() and 0xFF))
        }
        return image
    }

    private var steps = emptyList<RenderTarget>()

    /** Blurs everything drawn so far, by making the picture smaller and smaller and then larger again. */
    fun blur() {
        val frame = frame()
        if (steps.isEmpty() || steps[0].width != frame.width / 2 || steps[0].height != frame.height / 2) {
            steps.forEach { it.destroyBuffers() }
            steps = (1..4).map { picture((frame.width shr it).coerceAtLeast(1), (frame.height shr it).coerceAtLeast(1)) }
        }
        val all = listOf(frame) + steps
        for (i in 1..steps.size) copy(all[i - 1], all[i])
        for (i in steps.size downTo 1) copy(all[i], all[i - 1])
    }
}

// What later versions of the game offer themselves, so the shared code reads the same
fun Minecraft.execute(task: () -> Unit) {
    executeTask(Runnable(task))
}
