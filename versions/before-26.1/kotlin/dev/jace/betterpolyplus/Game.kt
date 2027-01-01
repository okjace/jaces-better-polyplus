package dev.jace.betterpolyplus

import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.pipeline.TextureTarget
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.textures.FilterMode
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.sounds.SoundEvents
import java.nio.ByteBuffer

/** The parts of the game that are named differently from one Minecraft version to the next. */
object Game {
    @JvmField
    val SPRITES = RenderPipelines.GUI_TEXTURED

    @JvmStatic
    fun screen(): Screen? = Minecraft.getInstance().screen

    fun open(screen: Screen?) = Minecraft.getInstance().setScreen(screen)

    fun loading(): Boolean = Minecraft.getInstance().overlay != null

    @JvmStatic
    fun frame(): RenderTarget = Minecraft.getInstance().mainRenderTarget

    /** An empty picture that can take a copy of [frame], or plain RGBA without one. */
    fun picture(width: Int, height: Int, frame: RenderTarget? = null): TextureTarget =
        TextureTarget("Lobby picture", width, height, false)

    fun copy(from: RenderTarget, to: RenderTarget) = RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(from.colorTexture!!, to.colorTexture!!, 0, 0, 0, 0, 0, to.width, to.height)

    fun upload(picture: RenderTarget, rgba: ByteBuffer) =
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(picture.colorTexture!!, rgba, NativeImage.Format.RGBA, 0, 0, 0, 0, picture.width, picture.height)

    fun draw(graphics: GuiGraphicsExtractor, picture: RenderTarget, left: Int, top: Int, right: Int, bottom: Int, u0: Float, u1: Float, v0: Float, v1: Float) =
        graphics.submitBlit(SPRITES, picture.colorTextureView!!, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR), left, top, right, bottom, u0, u1, v0, v1, -1)

    fun chime() = Minecraft.getInstance().soundManager.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME, 1f))
}
