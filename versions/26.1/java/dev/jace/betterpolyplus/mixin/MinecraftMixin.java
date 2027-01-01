package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.LobbyBar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @WrapOperation(method = "setScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;init(II)V"))
    private void betterpolyplus$makeRoomFirst(Screen screen, int width, int height, Operation<Void> original) {
        LobbyBar.place(screen, (w, h) -> original.call(screen, w, h), width, height);
    }

    @WrapOperation(method = "resizeGui", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;resize(II)V"))
    private void betterpolyplus$makeRoom(Screen screen, int width, int height, Operation<Void> original) {
        LobbyBar.place(screen, (w, h) -> original.call(screen, w, h), width, height);
    }
}
