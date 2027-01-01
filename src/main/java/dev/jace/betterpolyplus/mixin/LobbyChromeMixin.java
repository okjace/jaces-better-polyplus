package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.jace.betterpolyplus.BetterPolyPlusConfig;
import dev.jace.betterpolyplus.LobbyButtons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Each target is a composable, skipped before it opens its group
@Mixin(targets = "org.polyfrost.polyplus.client.gui.lobbyshell.LobbyChromeKt", remap = false)
public class LobbyChromeMixin {
    @Inject(method = "name=/^NavIconButton-/", at = @At("HEAD"), cancellable = true)
    private static void betterpolyplus$icon(CallbackInfo ci, @Local(argsOnly = true, ordinal = 1) String label) {
        if (LobbyButtons.hidesIcon(label)) ci.cancel();
    }

    @Inject(method = "NotificationsButton", at = @At("HEAD"), cancellable = true)
    private static void betterpolyplus$notifications(CallbackInfo ci) {
        if (LobbyButtons.hides(BetterPolyPlusConfig.getShowNotifications())) ci.cancel();
    }

    @Inject(method = "ModMenuSlot", at = @At("HEAD"), cancellable = true)
    private static void betterpolyplus$modMenu(CallbackInfo ci) {
        if (LobbyButtons.hides(BetterPolyPlusConfig.getShowModMenu())) ci.cancel();
    }

    @Inject(method = "MenuIntegrationSlots", at = @At("HEAD"), cancellable = true)
    private static void betterpolyplus$integrations(CallbackInfo ci) {
        if (LobbyButtons.hides(BetterPolyPlusConfig.getShowModIntegrations())) ci.cancel();
    }

    @Inject(method = "MoreButton", at = @At("HEAD"), cancellable = true)
    private static void betterpolyplus$more(CallbackInfo ci) {
        if (LobbyButtons.hides(BetterPolyPlusConfig.getShowMore())) ci.cancel();
    }

    @Inject(method = "ProfileChip", at = @At("HEAD"), cancellable = true)
    private static void betterpolyplus$account(CallbackInfo ci) {
        if (LobbyButtons.hides(BetterPolyPlusConfig.getShowAccount())) ci.cancel();
    }

    @Inject(method = "QuitButton", at = @At("HEAD"), cancellable = true)
    private static void betterpolyplus$quit(CallbackInfo ci) {
        if (LobbyButtons.hides(BetterPolyPlusConfig.getShowQuit())) ci.cancel();
    }

    @Inject(method = "ServiceStatusButton", at = @At("HEAD"), cancellable = true)
    private static void betterpolyplus$status(CallbackInfo ci) {
        if (LobbyButtons.hides(BetterPolyPlusConfig.getShowServiceStatus())) ci.cancel();
    }
}
