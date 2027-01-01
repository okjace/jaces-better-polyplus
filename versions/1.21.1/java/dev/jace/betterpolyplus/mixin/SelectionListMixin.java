package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.LobbyBar;
import dev.jace.betterpolyplus.LobbyWidgets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The selected row is an outline with a black box over it
@Mixin(AbstractSelectionList.class)
public class SelectionListMixin {
    private static final String FILL = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V";

    @WrapOperation(method = "renderSelection", at = @At(value = "INVOKE", target = FILL, ordinal = 0))
    private void betterpolyplus$highlight(GuiGraphics graphics, int left, int top, int right, int bottom, int color, Operation<Void> original) {
        if (LobbyBar.stylesWidgets()) LobbyWidgets.selection(graphics, left, top, right, bottom);
        else original.call(graphics, left, top, right, bottom, color);
    }

    @WrapOperation(method = "renderSelection", at = @At(value = "INVOKE", target = FILL, ordinal = 1))
    private void betterpolyplus$noBlackBox(GuiGraphics graphics, int left, int top, int right, int bottom, int color, Operation<Void> original) {
        if (!LobbyBar.stylesWidgets()) original.call(graphics, left, top, right, bottom, color);
    }

    @Inject(method = "renderItem", at = @At("HEAD"))
    private void betterpolyplus$rowCard(GuiGraphics graphics, int mouseX, int mouseY, float delta, int index, int left, int top, int width, int height, CallbackInfo ci) {
        if (!LobbyBar.stylesWidgets()) return;
        AbstractSelectionList<?> list = (AbstractSelectionList<?>) (Object) this;
        Object entry = list.children().get(index);
        // The selected row draws its own. Rows are measured without the 2 pixels around them here
        if (list.getSelected() != entry) LobbyWidgets.row(graphics, entry, left - 2, top - 2, width, height + 4);
    }
}
