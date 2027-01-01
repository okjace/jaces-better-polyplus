package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.jace.betterpolyplus.LobbyWidgets;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GuiTextRenderState.class)
public class GuiTextMixin {
    @WrapMethod(method = "ensurePrepared")
    private Font.PreparedText betterpolyplus$guiText(Operation<Font.PreparedText> original) {
        LobbyWidgets.setPreparingGuiText(true);
        try {
            return original.call();
        } finally {
            LobbyWidgets.setPreparingGuiText(false);
        }
    }
}
