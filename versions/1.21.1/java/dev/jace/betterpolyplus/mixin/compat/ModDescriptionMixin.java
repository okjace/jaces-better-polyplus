package dev.jace.betterpolyplus.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.MeshData;
import dev.jace.betterpolyplus.LobbyBar;
import dev.jace.betterpolyplus.LobbyWidgets;
import net.minecraft.client.gui.GuiGraphics;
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
    @Inject(method = "renderListItems", at = @At("HEAD"))
    private void betterpolyplus$card(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!LobbyBar.stylesWidgets()) return;
        AbstractWidget list = (AbstractWidget) (Object) this;
        LobbyWidgets.card(graphics, list.getX(), list.getY(), list.getWidth(), list.getHeight());
    }

    // Black shades along the top and bottom, made for a dark list
    @WrapOperation(method = "renderListItems", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/MeshData;)V"))
    private void betterpolyplus$noShades(MeshData shades, Operation<Void> original) {
        if (LobbyBar.stylesWidgets()) shades.close();
        else original.call(shades);
    }
}
