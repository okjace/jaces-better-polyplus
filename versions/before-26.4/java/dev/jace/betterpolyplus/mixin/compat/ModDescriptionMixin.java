package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.LobbyBar;
import dev.jace.betterpolyplus.LobbyWidgets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A list with one row per line of text, so it gets a single card
@Pseudo
@Mixin(targets = "com.terraformersmc.modmenu.gui.widget.DescriptionListWidget")
public class ModDescriptionMixin {
    @Inject(method = "extractListItems", at = @At("HEAD"))
    private void betterpolyplus$card(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!LobbyBar.stylesWidgets()) return;
        AbstractWidget list = (AbstractWidget) (Object) this;
        LobbyWidgets.card(graphics, list.getX(), list.getY(), list.getWidth(), list.getHeight());
    }
}
