package dev.jace.betterpolyplus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import dev.jace.betterpolyplus.mixin.compat.JoinInvoker
import dev.jace.betterpolyplus.mixin.compat.ServerChannelsAccessor
import kotlinx.coroutines.launch
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.client.server.IntegratedServer
import net.minecraft.world.level.storage.LevelResource
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.Divider
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.ToggleRow
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.polyplus.client.PolyPlusClient
import org.polyfrost.polyplus.client.network.http.responses.SessionInvite
import org.polyfrost.polyplus.client.network.p2p.P2PSessionManager
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Extras for the worlds PolyPlus hosts: an address to join by, Bedrock players through Geyser, and who may use WorldEdit. */
@OptIn(ExperimentalDesignUiApi::class)
object HostedWorld {
    /**
     * PolyPlus worlds have no IP, only the host's id and the name of the session, which are all its own join code needs.
     * An address is those two with this behind them.
     */
    private const val SUFFIX = ".polyplus"
    private val ADDRESS = Regex("([0-9a-f]{16,64})\\.([0-9a-z-]{8,64})\\.polyplus", RegexOption.IGNORE_CASE)

    private class Player(val id: UUID, val name: String) {
        override fun equals(other: Any?) = other is Player && other.id == id && other.name == name
        override fun hashCode() = id.hashCode()
    }

    private val mc get() = Minecraft.getInstance()

    private var world: IntegratedServer? = null
    private var published by mutableStateOf(false)
    private var guests by mutableStateOf(emptyList<Player>())
    private var ticks = 0

    // Read on the server's thread
    private val builders = ConcurrentHashMap.newKeySet<UUID>()

    @Volatile
    private var everyoneBuilds = false

    /** The player hosting, while the world is open. */
    @Volatile
    private var host: UUID? = null
    private var builderRevision by mutableStateOf(0)

    fun tick() {
        Bedrock.quiet = false
        val server = mc.singleplayerServer
        if (server !== world) {
            world = server
            loadBuilders(server)
        }
        val open = server != null && server.isPublished
        if (open != published) published = open
        val hosting = if (open) mc.player?.uuid else null
        if (hosting != host) {
            host = hosting
            // WorldEdit's commands may have just become available to the host
            server?.execute { sendCommands(server) }
        }
        if (server == null || !open || ticks++ % 20 != 0) return

        val now = server.playerList.players.toList().filter { it.uuid != host }.map { Player(it.uuid, it.scoreboardName) }
        if (now != guests) guests = now
        if (Bedrock.running) openLocalPort(server)
    }

    // ---- Address

    private fun addressOf(session: String?): String? {
        val host = P2PSessionManager.activeBridge?.localUser?.raw ?: return null
        return session?.let { "$host.$it$SUFFIX" }?.takeIf(ADDRESS::matches)
    }

    /** Whether [address] is a PolyPlus one, in which case PolyPlus is now joining it. */
    @JvmStatic
    fun join(address: String): Boolean {
        val (host, session) = ADDRESS.matchEntire(address.trim().substringBefore(':'))?.destructured ?: return false
        if (session == P2PSessionManager.currentSessionId) {
            say("That's the world you're hosting.")
            return true
        }
        // What PolyPlus gets when an invite is accepted, minus the invite
        val invite = SessionInvite(0, session, "", host, null, "", "accepted", null, null)
        PolyPlusClient.SCOPE.launch {
            (P2PSessionManager as Any as JoinInvoker).`betterpolyplus$join`(invite)
        }
        say("Joining through PolyPlus. This can take a few seconds.")
        return true
    }

    // ---- Bedrock

    /** A world hosted for friends listens to PolyPlus only, so Geyser needs a way in: a port just for this computer. */
    private fun openLocalPort(server: IntegratedServer) {
        val listener = server.connection
        val channels = (listener as ServerChannelsAccessor).`betterpolyplus$channels`()
        val open = synchronized(channels) {
            channels.any { (it.channel().localAddress() as? InetSocketAddress)?.port == server.port }
        }
        if (open) return
        try {
            listener.startTcpServerListener(InetAddress.getLoopbackAddress(), server.port)
        } catch (e: Exception) {
            BetterPolyPlus.LOGGER.error("Couldn't open a local port for Geyser", e)
            Bedrock.stop()
            say("Bedrock players can't join: the world's port is taken.")
        }
    }

    /** This computer's address on its network. Nothing is sent. */
    private val networkAddress: String? by lazy {
        runCatching {
            DatagramSocket().use {
                it.connect(InetAddress.getByAddress(byteArrayOf(10, -1, -1, -1)), 9)
                it.localAddress.hostAddress.takeUnless { address -> address == "0.0.0.0" }
            }
        }.getOrNull()
    }

    private fun allowBedrock(on: Boolean) {
        BetterPolyPlusConfig.allowBedrock = on
        BetterPolyPlusConfig.save()
        BetterPolyPlusConfig.changed()
        bedrockChanged()
    }

    fun bedrockChanged() = mc.execute {
        val server = mc.singleplayerServer
        if (!BetterPolyPlusConfig.allowBedrock) Bedrock.stop()
        else if (server != null && server.isPublished) Bedrock.start(server)
    }

    // ---- WorldEdit

    /** Whether [player] may use WorldEdit, or null to leave that to WorldEdit, as in a world that isn't open. */
    @JvmStatic
    fun mayBuild(player: UUID): Boolean? {
        val host = host ?: return null
        return everyoneBuilds || player == host || player in builders
    }

    /** Which commands a player sees depends on what they may use. */
    private fun sendCommands(server: IntegratedServer) = server.playerList.players.toList().forEach(server.commands::sendCommands)

    private fun buildersFile(server: IntegratedServer) = server.getWorldPath(LevelResource.ROOT).resolve("jacesbetterpolyplus.json")

    private fun loadBuilders(server: IntegratedServer?) {
        builders.clear()
        everyoneBuilds = false
        guests = emptyList()
        if (server != null) try {
            val file = buildersFile(server)
            if (Files.exists(file)) {
                val saved = JsonParser.parseString(Files.readString(file)).asJsonObject
                everyoneBuilds = saved["worldEditForEveryone"]?.asBoolean ?: false
                saved["worldEdit"]?.asJsonArray?.forEach { builders += UUID.fromString(it.asString) }
            }
        } catch (e: Exception) {
            BetterPolyPlus.LOGGER.warn("Couldn't read who may use WorldEdit in this world", e)
        }
        builderRevision++
    }

    private fun changeBuilders(change: () -> Unit) {
        val server = mc.singleplayerServer ?: return
        change()
        builderRevision++
        val saved = JsonObject().apply {
            addProperty("worldEditForEveryone", everyoneBuilds)
            add("worldEdit", JsonArray().apply { builders.forEach { add(it.toString()) } })
        }
        server.execute {
            try {
                Files.writeString(buildersFile(server), saved.toString())
            } catch (e: Exception) {
                BetterPolyPlus.LOGGER.warn("Couldn't save who may use WorldEdit in this world", e)
            }
            sendCommands(server)
        }
    }

    // ---- In PolyPlus's menus

    /** The Bedrock switch in PolyPlus's "host a world" form. */
    @JvmField
    val bedrockSetup: @Composable () -> Unit = {
        BetterPolyPlusConfig.observe()
        if (Bedrock.installed) ToggleRow("Allow Bedrock", BetterPolyPlusConfig.allowBedrock, ::allowBedrock, Modifier.width(220.dp))
        else GetButton(ModStore.BEDROCK)
    }

    /** Below the title of PolyPlus's World panel, while the world is open. */
    @JvmStatic
    @Composable
    fun Panel() {
        BetterPolyPlusConfig.observe()
        if (!published) return
        val session by P2PSessionManager.currentSessionIdFlow.collectAsState()
        val address = addressOf(session)
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), Arrangement.spacedBy(10.dp)) {
            if (address != null) Line("PolyPlus address", "Friends with this mod can join with it from Direct Connect") {
                TextButton("Copy", { copy(address) })
            }

            val port = Bedrock.port
            Line(
                "Bedrock players",
                when {
                    !Bedrock.installed -> "Needs the Geyser and Floodgate mods"
                    !BetterPolyPlusConfig.allowBedrock -> "Off"
                    !Bedrock.running -> "Geyser couldn't start. Check your internet and try again"
                    else -> "On your network: ${networkAddress ?: "this computer's IP"}, port $port"
                },
            ) {
                if (Bedrock.installed) TextButton(if (Bedrock.running) "Turn off" else "Turn on", { allowBedrock(!Bedrock.running) })
                else GetButton(ModStore.BEDROCK)
            }

            builderRevision
            val worldEdit = FabricLoader.getInstance().isModLoaded("worldedit")
            Line(
                "WorldEdit",
                when {
                    !worldEdit -> "Not installed"
                    everyoneBuilds -> "Everyone in this world can use it"
                    else -> "You and the players you pick can use it"
                },
            ) {
                if (worldEdit) TextButton(if (everyoneBuilds) "Only picked" else "Allow everyone", { changeBuilders { everyoneBuilds = !everyoneBuilds } })
                else GetButton(ModStore.WORLDEDIT)
            }
            if (worldEdit && !everyoneBuilds) for (guest in guests.take(8)) {
                ToggleRow(guest.name, guest.id in builders, { on -> changeBuilders { if (on) builders += guest.id else builders -= guest.id } })
            }
        }
        Divider()
    }

    @Composable
    private fun Line(title: String, detail: String, action: @Composable () -> Unit) {
        val theme = PolyTheme.current
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = theme.typography.body)
                Text(detail, color = theme.mutedText, style = theme.typography.small)
            }
            action()
        }
    }

    @Composable
    private fun GetButton(pack: ModStore.Pack) {
        val state = pack.state
        TextButton(state.label, { ModStore.get(pack) }, enabled = state.clickable)
    }

    private fun copy(text: String) {
        mc.keyboardHandler.setClipboard(text)
        say("Address copied. Anyone who has it can join until you stop hosting.")
    }

    fun say(text: String) = mc.execute { Notifications.send("Hosted world", text) }
}
