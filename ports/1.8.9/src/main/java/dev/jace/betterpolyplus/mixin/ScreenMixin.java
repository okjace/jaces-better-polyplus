package dev.jace.betterpolyplus.mixin;

import dev.jace.betterpolyplus.BetterPolyPlusConfig;
import dev.jace.betterpolyplus.Game;
import dev.jace.betterpolyplus.GameStyle;
import dev.jace.betterpolyplus.LobbyBar;
import dev.jace.betterpolyplus.LobbyPicture;
import dev.jace.betterpolyplus.LobbyWidgets;
import dev.jace.betterpolyplus.MenuInset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Runs before PolyPlus's own hooks into the same methods
@Mixin(value = Screen.class, priority = 500)
public abstract class ScreenMixin implements MenuInset {
    @Shadow
    public int width;

    @Shadow
    public int height;

    @Unique
    private int betterpolyplus$top;

    @Unique
    private int betterpolyplus$margin;

    @Override
    public int betterpolyplus$top() {
        return betterpolyplus$top;
    }

    @Override
    public int betterpolyplus$margin() {
        return betterpolyplus$margin;
    }

    @Override
    public void betterpolyplus$setInset(int top, int margin) {
        betterpolyplus$top = top;
        betterpolyplus$margin = margin;
    }

    @Unique
    private void betterpolyplus$panel(boolean blur) {
        if (betterpolyplus$top == 0 || !GameStyle.takeMenuPanel()) return;
        if (blur) Game.INSTANCE.blur();
        LobbyWidgets.panel(width, height, LobbyBar.paddingOf((Screen) (Object) this));
    }

    // The lobby in place of the game's dirt
    @Inject(method = "drawBackgroundTexture", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$lobby(int offset, CallbackInfo ci) {
        if (!LobbyPicture.background((Screen) (Object) this)) return;
        betterpolyplus$panel(false);
        ci.cancel();
    }

    // Menus in a world darken it instead, which the panel makes up for. Other mods replace the first of these
    @Inject(method = {"renderBackground()V", "renderBackground(I)V"}, at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$inWorld(CallbackInfo ci) {
        if (betterpolyplus$top == 0 || Minecraft.getInstance().world == null) return;
        betterpolyplus$panel(BetterPolyPlusConfig.getBlurBackground());
        ci.cancel();
    }

    // Screens see the pointer relative to where they were moved to
    @ModifyVariable(method = "handleMouse", at = @At("STORE"), ordinal = 0)
    private int betterpolyplus$pointerX(int x) {
        int margin = LobbyBar.marginOf((Screen) (Object) this);
        return margin == 0 ? x : Mouse.getEventX() * (width + margin * 2) / Minecraft.getInstance().width - margin;
    }

    @ModifyVariable(method = "handleMouse", at = @At("STORE"), ordinal = 1)
    private int betterpolyplus$pointerY(int y) {
        if (betterpolyplus$top == 0) return y;
        int full = height + betterpolyplus$top + betterpolyplus$margin;
        return full - Mouse.getEventY() * full / Minecraft.getInstance().height - 1 - betterpolyplus$top;
    }
}
