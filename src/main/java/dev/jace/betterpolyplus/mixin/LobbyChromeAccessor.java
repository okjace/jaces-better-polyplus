package dev.jace.betterpolyplus.mixin;

import androidx.compose.runtime.Composer;
import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.polyplus.client.gui.lobbyshell.LobbyShell;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "org.polyfrost.polyplus.client.gui.lobbyshell.LobbyChromeKt", remap = false)
public interface LobbyChromeAccessor {
    @Invoker("Navbar")
    static void navbar(LobbyShell lobby, Screen screen, Composer composer, int changed) {
        throw new AssertionError();
    }
}
