package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.jace.betterpolyplus.LobbyWidgets;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;

// Tooltips are the one kind of interface text that doesn't go through GuiGraphics
@Mixin(ClientTextTooltip.class)
public class TooltipTextMixin {
    @WrapMethod(method = "renderText")
    private void betterpolyplus$guiText(Font font, int x, int y, Matrix4f pose, MultiBufferSource.BufferSource buffers, Operation<Void> original) {
        LobbyWidgets.setPreparingGuiText(true);
        try {
            original.call(font, x, y, pose, buffers);
        } finally {
            LobbyWidgets.setPreparingGuiText(false);
        }
    }
}
