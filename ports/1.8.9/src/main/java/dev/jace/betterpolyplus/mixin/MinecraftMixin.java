package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.BetterPolyPlus;
import dev.jace.betterpolyplus.LobbyBar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void betterpolyplus$tick(CallbackInfo ci) {
        BetterPolyPlus.tick();
    }

    @WrapOperation(method = "openScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/Screen;init(Lnet/minecraft/client/Minecraft;II)V"))
    private void betterpolyplus$makeRoomFirst(Screen screen, Minecraft minecraft, int width, int height, Operation<Void> original) {
        LobbyBar.place(screen, (w, h) -> original.call(screen, minecraft, w, h), width, height);
    }

    @WrapOperation(method = "resize", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/Screen;resize(Lnet/minecraft/client/Minecraft;II)V"))
    private void betterpolyplus$makeRoom(Screen screen, Minecraft minecraft, int width, int height, Operation<Void> original) {
        LobbyBar.place(screen, (w, h) -> original.call(screen, minecraft, w, h), width, height);
    }

    // The game slows all menus down to 30 frames, which the lobby doesn't
    @ModifyReturnValue(method = "getMaxFramerate", at = @At("RETURN"))
    private int betterpolyplus$smoothMenus(int limit) {
        Minecraft minecraft = (Minecraft) (Object) this;
        return minecraft.world == null && LobbyBar.stylesWidgets() ? minecraft.options.fpsLimit : limit;
    }
}
