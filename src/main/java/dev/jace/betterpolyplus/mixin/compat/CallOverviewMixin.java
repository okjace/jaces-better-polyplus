package dev.jace.betterpolyplus.mixin.compat;

import androidx.compose.runtime.Composer;
import com.llamalad7.mixinextras.sugar.Local;
import dev.jace.betterpolyplus.Calls;
import org.polyfrost.polyplus.client.gui.lobbysocial.SocialPerson;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "org.polyfrost.polyplus.client.gui.gamesocial.OverviewPaneKt", remap = false)
public class CallOverviewMixin {
    @Inject(method = "FriendCell", at = @At(value = "INVOKE", target = "name=/^IconButton-/", ordinal = 0))
    private static void betterpolyplus$call(CallbackInfo ci, @Local(argsOnly = true) SocialPerson person, @Local(argsOnly = true) Composer composer) {
        Calls.FriendButton(person.getId(), person.getName(), !person.getOnline() && person.getPresenceKnown(), 0L, composer, 0);
    }
}
