package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.LobbyWidgets;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

// A light box with a black one over it
@Mixin(TextFieldWidget.class)
public class TextFieldMixin {
    private static final String FILL = "Lnet/minecraft/client/gui/widget/TextFieldWidget;fill(IIIII)V";

    @Shadow
    private boolean focused;

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = FILL, ordinal = 0))
    private void betterpolyplus$box(int left, int top, int right, int bottom, int color, Operation<Void> original) {
        if (LobbyWidgets.styled()) LobbyWidgets.textField(left, top, right - left, bottom - top, focused);
        else original.call(left, top, right, bottom, color);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = FILL, ordinal = 1))
    private void betterpolyplus$noBlackBox(int left, int top, int right, int bottom, int color, Operation<Void> original) {
        if (!LobbyWidgets.styled()) original.call(left, top, right, bottom, color);
    }
}
