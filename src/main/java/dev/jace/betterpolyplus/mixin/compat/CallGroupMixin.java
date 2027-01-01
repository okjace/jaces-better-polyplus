package dev.jace.betterpolyplus.mixin.compat;

import androidx.compose.runtime.Composer;
import com.llamalad7.mixinextras.sugar.Local;
import dev.jace.betterpolyplus.Calls;
import org.polyfrost.polyplus.client.gui.lobbysocial.SocialPerson;
import org.polyfrost.polyplus.client.gui.lobbysocial.SocialThread;
import org.polyfrost.polyplus.client.network.http.responses.GroupSummary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A Call button next to a group chat's options
@Mixin(targets = "org.polyfrost.polyplus.client.gui.lobbysocial.SocialConversationPaneKt", remap = false)
public class CallGroupMixin {
    @Inject(method = "GroupMenu", at = @At(value = "INVOKE", target = "name=/^AnchoredPopupButton-/"))
    private static void betterpolyplus$call(CallbackInfo ci, @Local(argsOnly = true) GroupSummary group, @Local(argsOnly = true) Composer composer) {
        Calls.GroupButton(group, composer, 0);
    }

    // And at the top of a chat with one friend, before whatever else is there
    @Inject(method = "ConversationHeader", at = @At(value = "INVOKE", target = "Lkotlin/jvm/functions/Function3;invoke(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static void betterpolyplus$callFriend(CallbackInfo ci, @Local(argsOnly = true) SocialThread thread, @Local(argsOnly = true) Composer composer) {
        SocialPerson friend = thread.getGroup() || thread.getSpecial() || thread.getPeople().isEmpty() ? null : thread.getPeople().getFirst();
        if (friend == null) Calls.FriendButton(null, "", false, 0L, composer, 0);
        else Calls.FriendButton(friend.getId(), friend.getName(), !friend.getOnline() && friend.getPresenceKnown(), 0L, composer, 0);
    }
}
