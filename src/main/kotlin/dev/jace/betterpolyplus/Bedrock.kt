package dev.jace.betterpolyplus

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.server.IntegratedServer
import net.minecraft.server.MinecraftServer

/** Geyser, which lets Bedrock players into Java worlds. It isn't there at compile time, hence the reflection. */
object Bedrock {
    val installed = FabricLoader.getInstance().let { it.isModLoaded("geyser-fabric") && it.isModLoaded("floodgate") }

    /** Kept up to date by GeyserMixin, as Geyser also starts and stops by itself along with the world. */
    var running by mutableStateOf(false)
        private set

    var port = 19132
        private set

    /** Geyser says in the chat that it started, even when it didn't. */
    @JvmField
    var quiet = false

    /** After Geyser tried to start, which it gives up on without internet. */
    @JvmStatic
    fun started() {
        try {
            val geyser = Class.forName("org.geysermc.geyser.GeyserImpl").getMethod("getInstance").invoke(null)
            running = geyser.javaClass.getMethod("isEnabled").invoke(geyser) as Boolean
            val listener = geyser.javaClass.getMethod("bedrockListener").invoke(geyser)
            port = Class.forName("org.geysermc.geyser.api.network.BedrockListener").getMethod("port").invoke(listener) as Int
        } catch (e: ReflectiveOperationException) {
            BetterPolyPlus.LOGGER.warn("Couldn't tell whether Geyser started", e)
            running = true
        }
        quiet = !running
    }

    @JvmStatic
    fun stopped() {
        running = false
    }

    private val bootstrap get() = Class.forName("org.geysermc.geyser.platform.mod.GeyserModBootstrap").getMethod("getInstance").invoke(null)

    fun start(server: IntegratedServer) = quietly {
        if (!installed || running) return@quietly
        val geyser = bootstrap
        geyser.javaClass.getMethod("setServer", MinecraftServer::class.java).invoke(geyser, server)
        geyser.javaClass.getMethod("onGeyserEnable").invoke(geyser)
    }

    fun stop() = quietly {
        if (!installed || !running) return@quietly
        val geyser = bootstrap
        geyser.javaClass.getMethod("onGeyserDisable").invoke(geyser)
    }

    private fun quietly(action: () -> Unit) {
        try {
            action()
        } catch (e: Exception) {
            BetterPolyPlus.LOGGER.error("Geyser didn't respond as expected", e)
            HostedWorld.say("Geyser had a problem, so Bedrock players may not be able to join.")
        }
    }
}
