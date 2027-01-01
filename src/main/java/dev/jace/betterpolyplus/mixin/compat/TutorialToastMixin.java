package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.GameStyle;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

// The title's color is part of its text, so GuiGraphicsMixin can't change it
@Mixin(TutorialToast.class)
public class TutorialToastMixin {
    @ModifyConstant(method = "<init>(Lnet/minecraft/client/gui/Font;Lnet/minecraft/client/gui/components/toasts/TutorialToast$Icons;Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;ZI)V", constant = @Constant(intValue = 0xFF500050))
    private int betterpolyplus$title(int color) {
        return GameStyle.toastTitle(color);
    }
}
